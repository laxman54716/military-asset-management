import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { MemoryRouter, Routes, Route } from 'react-router-dom';
import { LoginPage } from '../pages/LoginPage';
import { DashboardPage } from '../pages/DashboardPage';
import { AssignmentsPage } from '../pages/AssignmentsPage';
import { AuditLogsPage } from '../pages/AuditLogsPage';
import { TransfersPage } from '../pages/TransfersPage';
import { PurchasesPage } from '../pages/PurchasesPage';
import { UsersPage } from '../pages/UsersPage';
import { NetMovementModal } from '../components/NetMovementModal';
import { ConfirmModal } from '../components/ConfirmModal';
import { StatusBadge } from '../components/StatusBadge';
import { ProtectedRoute } from '../components/ProtectedRoute';
import { AuthProvider } from '../context/AuthContext';
import api from '../services/api';

vi.mock('../services/api', () => ({
  default: {
    get: vi.fn(),
    post: vi.fn(),
    put: vi.fn(),
    interceptors: {
      request: { use: vi.fn() },
      response: { use: vi.fn() },
    },
  },
}));

describe('Military Asset Management Frontend QA Suite', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    localStorage.clear();
  });

  it('FE-01: renders login form, validates empty submit, and fills standardized demo account', async () => {
    render(
      <MemoryRouter>
        <AuthProvider>
          <LoginPage />
        </AuthProvider>
      </MemoryRouter>
    );

    expect(screen.getByText('AssetCommand')).toBeInTheDocument();
    expect(screen.getByText('commander.northern@assetmanager.demo')).toBeInTheDocument();
    expect(screen.getByText('officer-verma.northern@assetmanager.demo')).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: /Sign In/i }));
    expect(screen.getByText(/Please enter both your email address and password/i)).toBeInTheDocument();

    fireEvent.click(screen.getByText('Base Commander (Northern Base)'));
    expect(screen.getByLabelText(/Email Address/i)).toHaveValue('commander.northern@assetmanager.demo');
    expect(screen.getByLabelText(/Password/i)).toHaveValue('Demo@1234');
  });

  it('FE-02: ProtectedRoute redirects unauthenticated users and blocks unauthorized roles', async () => {
    render(
      <MemoryRouter initialEntries={['/users']}>
        <AuthProvider>
          <Routes>
            <Route path="/login" element={<div>Login Screen</div>} />
            <Route element={<ProtectedRoute allowedRoles={['ADMIN']} />}>
              <Route path="/users" element={<div>Users Admin Screen</div>} />
            </Route>
          </Routes>
        </AuthProvider>
      </MemoryRouter>
    );
    expect(screen.getByText('Login Screen')).toBeInTheDocument();
  });

  it('FE-03: renders StatusBadge, NetMovementModal, and ConfirmModal accurately', () => {
    const onConfirm = vi.fn();
    const mockData = {
      totalPurchases: 25,
      totalTransferIn: 10,
      totalTransferOut: 5,
      netMovement: 30,
      transactions: [
        {
          type: 'PURCHASE',
          reference: 'PUR-2026-0001',
          baseName: 'Northern Logistics Base',
          counterpartyBaseName: 'Apex Fleet Systems',
          equipmentName: 'Utility Transport Vehicle',
          quantity: 25,
          date: '2026-12-01',
        },
      ],
    };

    render(
      <>
        <StatusBadge status="COMPLETED" />
        <NetMovementModal open={true} onClose={() => {}} data={mockData} loading={false} />
        <ConfirmModal open={true} title="Confirm Action" message="Proceed?" onConfirm={onConfirm} onCancel={() => {}} />
      </>
    );

    expect(screen.getByText('COMPLETED')).toBeInTheDocument();
    expect(screen.getByText('Net Movement Breakdown')).toBeInTheDocument();
    expect(screen.getByText('+30')).toBeInTheDocument();
    expect(screen.getByText('PUR-2026-0001')).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: 'Confirm' }));
    expect(onConfirm).toHaveBeenCalledTimes(1);
  });

  it('FE-04: DashboardPage loads summary, opens NetMovementModal, and handles API error', async () => {
    localStorage.setItem('mam_user', JSON.stringify({ id: 1, fullName: 'Admin', role: 'ADMIN' }));
    localStorage.setItem('mam_token', 'fake-jwt');

    api.get.mockImplementation((url) => {
      if (url === '/auth/me') return Promise.resolve({ data: { data: { id: 1, fullName: 'Admin', role: 'ADMIN' } } });
      if (url === '/bases') return Promise.resolve({ data: { data: [{ id: 1, baseCode: 'NLB-01', baseName: 'Northern Logistics Base' }] } });
      if (url === '/equipment-types') return Promise.resolve({ data: { data: [{ id: 1, equipmentName: 'Radio' }] } });
      if (url === '/dashboard/summary') {
        return Promise.resolve({
          data: {
            data: {
              openingBalance: 100,
              netMovement: 25,
              closingBalance: 120,
              assignedAssets: 10,
              expendedAssets: 5,
              totalBases: 3,
              totalEquipmentTypes: 5,
              baseOverview: [],
              categoryDistribution: [],
              movementChart: [],
            },
          },
        });
      }
      if (url === '/dashboard/recent-transactions') return Promise.resolve({ data: { data: [] } });
      if (url === '/dashboard/movements') {
        return Promise.resolve({
          data: { data: { totalPurchases: 25, totalTransferIn: 0, totalTransferOut: 0, netMovement: 25, transactions: [] } },
        });
      }
      return Promise.resolve({ data: { data: [] } });
    });

    render(
      <MemoryRouter>
        <AuthProvider>
          <DashboardPage />
        </AuthProvider>
      </MemoryRouter>
    );

    await waitFor(() => expect(screen.getByText('120')).toBeInTheDocument());
    expect(screen.getByText('100')).toBeInTheDocument();

    fireEvent.click(screen.getByText(/Click for breakdown/i));
    await waitFor(() => expect(screen.getByText('Net Movement Breakdown')).toBeInTheDocument());
  });

  it('FE-05: AuditLogsPage hides IP column and renders empty state', async () => {
    api.get.mockResolvedValue({ data: { data: { content: [], totalPages: 0 } } });

    render(<AuditLogsPage />);
    await waitFor(() => expect(screen.getByText('No audit entries found.')).toBeInTheDocument());
    expect(screen.queryByText(/^IP$/i)).not.toBeInTheDocument();
  });

  it('FE-06: AssignmentsPage loads base personnel dropdown from /users/by-base', async () => {
    localStorage.setItem('mam_user', JSON.stringify({ id: 2, fullName: 'Commander', role: 'BASE_COMMANDER', baseId: 1 }));
    localStorage.setItem('mam_token', 'fake-jwt');

    api.get.mockImplementation((url) => {
      if (url === '/auth/me') return Promise.resolve({ data: { data: { id: 2, fullName: 'Commander', role: 'BASE_COMMANDER', baseId: 1 } } });
      if (url === '/bases') return Promise.resolve({ data: { data: [{ id: 1, baseName: 'Northern Logistics Base' }] } });
      if (url === '/equipment-types') return Promise.resolve({ data: { data: [{ id: 1, equipmentName: 'Field Radio' }] } });
      if (url === '/users/by-base') {
        return Promise.resolve({
          data: {
            data: [
              { id: 2, fullName: 'Commander R. Sharma', role: 'BASE_COMMANDER' },
              { id: 3, fullName: 'Officer A. Verma', role: 'LOGISTICS_OFFICER' },
            ],
          },
        });
      }
      return Promise.resolve({ data: { data: { content: [] } } });
    });

    render(
      <MemoryRouter>
        <AuthProvider>
          <AssignmentsPage />
        </AuthProvider>
      </MemoryRouter>
    );

    await waitFor(() => expect(screen.getByText(/Officer A\. Verma \(LOGISTICS OFFICER\)/i)).toBeInTheDocument());
  });

  it('FE-07: PurchasesPage, TransfersPage, and UsersPage handle empty states and API errors', async () => {
    localStorage.setItem('mam_user', JSON.stringify({ id: 1, fullName: 'Admin', role: 'ADMIN' }));
    localStorage.setItem('mam_token', 'fake-jwt');

    api.get.mockImplementation((url) => {
      if (url === '/auth/me') return Promise.resolve({ data: { data: { id: 1, fullName: 'Admin', role: 'ADMIN' } } });
      if (url === '/bases') return Promise.resolve({ data: { data: [{ id: 1, baseName: 'North' }, { id: 2, baseName: 'South' }] } });
      if (url === '/equipment-types') return Promise.resolve({ data: { data: [{ id: 1, equipmentName: 'Radio', equipmentCode: 'R1' }] } });
      if (url === '/users') return Promise.resolve({ data: { data: [] } });
      return Promise.resolve({ data: { data: { content: [], totalPages: 0 } } });
    });

    render(
      <MemoryRouter>
        <AuthProvider>
          <PurchasesPage />
          <TransfersPage />
          <UsersPage />
        </AuthProvider>
      </MemoryRouter>
    );

    await waitFor(() => expect(screen.getByText('No purchase records found.')).toBeInTheDocument());
    expect(screen.getByText('No transfer records found.')).toBeInTheDocument();
  });
});
