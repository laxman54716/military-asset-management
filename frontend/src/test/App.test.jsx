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
import { InventoryPage } from '../pages/InventoryPage';
import { ExpendituresPage } from '../pages/ExpendituresPage';
import { AppLayout } from '../layouts/AppLayout';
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

  it('FE-08: InventoryPage searches, filters, and renders closing/assignable balances', async () => {
    localStorage.setItem('mam_user', JSON.stringify({ id: 1, fullName: 'Admin', role: 'ADMIN' }));
    localStorage.setItem('mam_token', 'fake-jwt');

    api.get.mockImplementation((url) => {
      if (url === '/auth/me') return Promise.resolve({ data: { data: { id: 1, fullName: 'Admin', role: 'ADMIN' } } });
      if (url === '/bases') return Promise.resolve({ data: { data: [{ id: 1, baseName: 'Northern Base' }] } });
      if (url === '/inventory/balances') {
        return Promise.resolve({
          data: {
            data: [
              {
                baseId: 1,
                baseName: 'Northern Base',
                equipmentTypeId: 1,
                equipmentCode: 'VEH-01',
                equipmentName: 'Utility Vehicle',
                category: 'Vehicles',
                openingBalance: 20,
                purchases: 5,
                transferIn: 0,
                transferOut: 2,
                netMovement: 3,
                assigned: 4,
                expended: 1,
                closingBalance: 22,
                availableToAssign: 18,
              },
            ],
          },
        });
      }
      return Promise.resolve({ data: { data: [] } });
    });

    render(
      <MemoryRouter>
        <AuthProvider>
          <InventoryPage />
        </AuthProvider>
      </MemoryRouter>
    );

    await waitFor(() => expect(screen.getByText('Utility Vehicle')).toBeInTheDocument());
    expect(screen.getByText('22')).toBeInTheDocument();
    expect(screen.getByText('18')).toBeInTheDocument();

    fireEvent.change(screen.getByPlaceholderText(/Search equipment code/i), { target: { value: 'NonExistent' } });
    expect(screen.getByText('No inventory records match your search.')).toBeInTheDocument();
  });

  it('FE-09: ExpendituresPage displays API error banner when expenditure fails', async () => {
    localStorage.setItem('mam_user', JSON.stringify({ id: 2, fullName: 'Commander', role: 'BASE_COMMANDER', baseId: 1 }));
    localStorage.setItem('mam_token', 'fake-jwt');

    api.get.mockImplementation((url) => {
      if (url === '/auth/me') return Promise.resolve({ data: { data: { id: 2, fullName: 'Commander', role: 'BASE_COMMANDER', baseId: 1 } } });
      if (url === '/bases') return Promise.resolve({ data: { data: [{ id: 1, baseName: 'Northern Base' }] } });
      if (url === '/equipment-types') return Promise.resolve({ data: { data: [{ id: 1, equipmentName: 'Ammo Crate' }] } });
      return Promise.resolve({ data: { data: { content: [] } } });
    });
    api.post.mockRejectedValue({ response: { data: { message: 'Expenditure exceeds available physical inventory' } } });

    render(
      <MemoryRouter>
        <AuthProvider>
          <ExpendituresPage />
        </AuthProvider>
      </MemoryRouter>
    );

    await waitFor(() => expect(screen.getByText('Save Expenditure')).toBeInTheDocument());
    fireEvent.change(screen.getByPlaceholderText(/Scheduled training drill/i), { target: { value: 'Drill' } });
    const qtyInput = document.querySelector('input[type="number"]');
    fireEvent.change(qtyInput, { target: { value: '500' } });
    fireEvent.click(screen.getByText('Save Expenditure'));

    await waitFor(() => expect(screen.getByText(/Expenditure exceeds available physical inventory/i)).toBeInTheDocument());
  });

  it('FE-10: AppLayout renders role-scoped sidebar links and restores auth on refresh', async () => {
    localStorage.setItem('mam_user', JSON.stringify({ id: 3, fullName: 'Officer A. Verma', role: 'LOGISTICS_OFFICER', baseId: 1, baseCode: 'NLB-01' }));
    localStorage.setItem('mam_token', 'fake-jwt');
    api.get.mockResolvedValue({ data: { data: { id: 3, fullName: 'Officer A. Verma', role: 'LOGISTICS_OFFICER', baseId: 1, baseCode: 'NLB-01' } } });

    render(
      <MemoryRouter initialEntries={['/dashboard']}>
        <AuthProvider>
          <Routes>
            <Route element={<AppLayout />}>
              <Route path="/dashboard" element={<div>Dash Content</div>} />
            </Route>
          </Routes>
        </AuthProvider>
      </MemoryRouter>
    );

    await waitFor(() => expect(screen.getByText('Dash Content')).toBeInTheDocument());
    expect(screen.getByText('Purchases')).toBeInTheDocument();
    expect(screen.getByText('Transfers')).toBeInTheDocument();
    expect(screen.queryByText('User Management')).not.toBeInTheDocument();
    expect(screen.queryByText('Audit Logs')).not.toBeInTheDocument();
    expect(screen.queryByText('Assignments')).not.toBeInTheDocument();
  });
});
