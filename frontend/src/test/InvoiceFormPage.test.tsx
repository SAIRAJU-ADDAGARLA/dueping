import { describe, expect, it, vi } from 'vitest';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { InvoiceFormPage } from '../pages/InvoiceFormPage';
import { customerApi, invoiceApi } from '../services/api';

vi.mock('../context/AuthContext', () => ({
  useAuth: () => ({
    user: { id: 1, currencySymbol: '₹', businessName: 'Demo Biz' },
  }),
}));

vi.mock('../services/api', () => ({
  customerApi: { list: vi.fn() },
  invoiceApi: { create: vi.fn(), get: vi.fn(), update: vi.fn() },
}));

describe('InvoiceFormPage', () => {
  it('renders invoice form with customers and updates preview total', async () => {
    vi.mocked(customerApi.list).mockResolvedValueOnce({
      content: [
        {
          id: 10,
          fullName: 'Amit Verma',
          phone: '9876543210',
          email: null,
          companyName: 'Verma Traders',
          billingAddress: null,
          notes: null,
          archived: false,
          totalInvoices: 0,
          totalBilled: 0,
          totalPaid: 0,
          outstandingBalance: 0,
          createdAt: '',
          updatedAt: '',
        },
      ],
      page: 0,
      size: 100,
      totalElements: 1,
      totalPages: 1,
      first: true,
      last: true,
    });
    vi.mocked(invoiceApi.create).mockResolvedValueOnce({ id: 55 } as never);

    const user = userEvent.setup();
    const qc = new QueryClient({ defaultOptions: { queries: { retry: false } } });

    render(
      <QueryClientProvider client={qc}>
        <MemoryRouter>
          <InvoiceFormPage />
        </MemoryRouter>
      </QueryClientProvider>
    );

    await waitFor(() => {
      expect(screen.getByText(/create invoice/i)).toBeInTheDocument();
    });

    await user.selectOptions(screen.getByLabelText(/customer/i), '10');
    await user.type(screen.getByPlaceholderText(/ac gas refill/i), 'AC Service');
    const unitPriceInput = screen.getByLabelText(/unit price/i);
    await user.clear(unitPriceInput);
    await user.type(unitPriceInput, '2500');

    await waitFor(() => {
      expect(screen.getAllByText('₹2,500.00').length).toBeGreaterThanOrEqual(1);
    });
  });
});
