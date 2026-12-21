import { describe, it, expect } from 'vitest';
import { render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { LoginPage } from '../pages/LoginPage';
import { NetMovementModal } from '../components/NetMovementModal';
import { StatusBadge } from '../components/StatusBadge';
import { AuthProvider } from '../context/AuthContext';

describe('Military Asset Management Frontend UI', () => {
  it('renders login form and demo account buttons', () => {
    render(
      <MemoryRouter>
        <AuthProvider>
          <LoginPage />
        </AuthProvider>
      </MemoryRouter>
    );
    expect(screen.getByText('AssetCommand')).toBeInTheDocument();
    expect(screen.getByLabelText(/Email Address/i)).toBeInTheDocument();
    expect(screen.getByLabelText(/Password/i)).toBeInTheDocument();
    expect(screen.getByText('Administrator (All Bases)')).toBeInTheDocument();
  });

  it('renders StatusBadge with expected status text', () => {
    render(<StatusBadge status="COMPLETED" />);
    expect(screen.getByText('COMPLETED')).toBeInTheDocument();
  });

  it('renders NetMovementModal breakdown when open', () => {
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

    render(<NetMovementModal open={true} onClose={() => {}} data={mockData} loading={false} />);
    expect(screen.getByText('Net Movement Breakdown')).toBeInTheDocument();
    expect(screen.getByText('+30')).toBeInTheDocument();
    expect(screen.getByText('PUR-2026-0001')).toBeInTheDocument();
  });
});
