import { describe, expect, it, vi } from 'vitest';
import { render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { DashboardPage } from '../pages/DashboardPage';
import { dashboardApi } from '../services/api';

vi.mock('../context/AuthContext', () => ({
  useAuth: () => ({
    user: {
      id: 1,
      fullName: 'Rajesh Sharma',
      businessName: 'Sharma Cooling',
      currencySymbol: '₹',
      planCode: 'FREE',
      planName: 'Free',
    },
  }),
}));

vi.mock('../services/api', () => ({
  dashboardApi: {
    summary: vi.fn(),
    revenue: vi.fn(),
    recentInvoices: vi.fn(),
    pendingPayments: vi.fn(),
  },
}));

describe('DashboardPage', () => {
  it('renders loading then displays error state when summary API fails', async () => {
    vi.mocked(dashboardApi.summary).mockRejectedValueOnce(new Error('Network down'));
    vi.mocked(dashboardApi.revenue).mockResolvedValueOnce({
      range: '6m',
      startDate: '2026-07-01',
      endDate: '2026-12-30',
      totalRevenue: 0,
      series: [],
    });
    vi.mocked(dashboardApi.recentInvoices).mockResolvedValueOnce([]);
    vi.mocked(dashboardApi.pendingPayments).mockResolvedValueOnce([]);

    const qc = new QueryClient({ defaultOptions: { queries: { retry: false } } });
    render(
      <QueryClientProvider client={qc}>
        <MemoryRouter>
          <DashboardPage />
        </MemoryRouter>
      </QueryClientProvider>
    );

    expect(screen.getByText(/loading your dashboard/i)).toBeInTheDocument();

    await waitFor(() => {
      expect(screen.getByText(/network down/i)).toBeInTheDocument();
      expect(screen.getByRole('button', { name: /try again/i })).toBeInTheDocument();
    });
  });

  it('displays live summary cards from API data', async () => {
    vi.mocked(dashboardApi.summary).mockResolvedValueOnce({
      totalRevenue: 25000,
      totalPendingPayments: 5000,
      totalPaidInvoices: 4,
      totalOverdueInvoices: 1,
      totalCustomers: 6,
      totalInvoices: 5,
      invoicesThisMonth: 5,
      monthlyInvoiceLimit: 10,
      planCode: 'FREE',
      recentActivities: [],
    });
    vi.mocked(dashboardApi.revenue).mockResolvedValueOnce({
      range: '6m',
      startDate: '2026-07-01',
      endDate: '2026-12-30',
      totalRevenue: 25000,
      series: [],
    });
    vi.mocked(dashboardApi.recentInvoices).mockResolvedValueOnce([]);
    vi.mocked(dashboardApi.pendingPayments).mockResolvedValueOnce([]);

    const qc = new QueryClient({ defaultOptions: { queries: { retry: false } } });
    render(
      <QueryClientProvider client={qc}>
        <MemoryRouter>
          <DashboardPage />
        </MemoryRouter>
      </QueryClientProvider>
    );

    await waitFor(() => {
      expect(screen.getByText('Total Revenue')).toBeInTheDocument();
      expect(screen.getAllByText('₹25,000.00').length).toBeGreaterThanOrEqual(1);
      expect(screen.getByText('₹5,000.00')).toBeInTheDocument();
    });
  });
});
