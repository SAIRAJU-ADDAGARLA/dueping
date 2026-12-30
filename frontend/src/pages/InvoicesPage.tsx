import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { Download, Eye, FileText, Plus, Search } from 'lucide-react';
import { toast } from 'sonner';
import { invoiceApi } from '../services/api';
import { useAuth } from '../context/AuthContext';
import { Card, InvoiceStatusBadge, PageHeader } from '../components/ui/Surface';
import { EmptyState, ErrorState, LoadingState, Pagination } from '../components/ui/States';
import type { InvoiceStatus } from '../types/api';
import { formatCurrency, formatDate, getApiErrorMessage, triggerBlobDownload } from '../utils/format';

const statuses: { value: InvoiceStatus | ''; label: string }[] = [
  { value: '', label: 'All statuses' },
  { value: 'UNPAID', label: 'Pending' },
  { value: 'PARTIALLY_PAID', label: 'Partially Paid' },
  { value: 'PAID', label: 'Paid' },
  { value: 'OVERDUE', label: 'Overdue' },
  { value: 'DRAFT', label: 'Draft' },
  { value: 'CANCELLED', label: 'Cancelled' },
];

export function InvoicesPage() {
  const { user } = useAuth();
  const symbol = user?.currencySymbol || '₹';
  const [search, setSearch] = useState('');
  const [status, setStatus] = useState<InvoiceStatus | ''>('');
  const [page, setPage] = useState(0);

  const query = useQuery({
    queryKey: ['invoices', { search, status, page }],
    queryFn: () => invoiceApi.list({ search, status, page, size: 15 }),
  });

  const handleDownloadPdf = async (id: number, invoiceNumber: string) => {
    try {
      const blob = await invoiceApi.downloadPdf(id);
      triggerBlobDownload(blob, `${invoiceNumber}.pdf`);
    } catch (err) {
      toast.error(getApiErrorMessage(err, 'Failed to download PDF'));
    }
  };

  return (
    <div>
      <PageHeader
        title="Invoices"
        subtitle="Create, send, download PDFs, and track pending customer invoices"
        actions={
          <Link
            to="/app/invoices/create"
            className="inline-flex items-center gap-1.5 rounded-lg bg-blue-600 px-3.5 py-2 text-sm font-medium text-white shadow-subtle hover:bg-blue-700"
          >
            <Plus className="h-4 w-4" />
            Create Invoice
          </Link>
        }
      />

      <Card className="overflow-hidden">
        <div className="flex flex-col gap-3 border-b border-slate-200 p-4 dark:border-slate-800 sm:flex-row sm:items-center sm:justify-between">
          <div className="relative w-full max-w-sm">
            <Search className="pointer-events-none absolute top-2.5 left-3 h-4 w-4 text-slate-400" />
            <input
              type="text"
              value={search}
              onChange={(e) => {
                setSearch(e.target.value);
                setPage(0);
              }}
              placeholder="Search by invoice number or customer..."
              className="block w-full rounded-lg border border-slate-300 bg-white py-2 pr-3 pl-9 text-sm text-slate-900 placeholder:text-slate-400 focus:border-blue-500 focus:outline-none focus:ring-2 focus:ring-blue-500/20 dark:border-slate-700 dark:bg-navy-900 dark:text-slate-100"
            />
          </div>
          <select
            value={status}
            onChange={(e) => {
              setStatus(e.target.value as InvoiceStatus | '');
              setPage(0);
            }}
            aria-label="Filter by invoice status"
            className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 focus:border-blue-500 focus:outline-none dark:border-slate-700 dark:bg-navy-900 dark:text-slate-100"
          >
            {statuses.map((s) => (
              <option key={s.label} value={s.value}>
                {s.label}
              </option>
            ))}
          </select>
        </div>

        {query.isLoading ? (
          <LoadingState label="Loading invoices..." />
        ) : query.isError ? (
          <div className="p-6">
            <ErrorState message={getApiErrorMessage(query.error)} onRetry={() => query.refetch()} />
          </div>
        ) : (query.data?.content || []).length === 0 ? (
          <EmptyState
            icon={<FileText className="h-6 w-6" />}
            title="No invoices found"
            description="Create your first invoice to generate PDFs and start tracking payments."
            action={
              <Link
                to="/app/invoices/create"
                className="inline-flex items-center gap-1.5 rounded-lg bg-blue-600 px-4 py-2 text-sm font-medium text-white hover:bg-blue-700"
              >
                <Plus className="h-4 w-4" />
                Create Invoice
              </Link>
            }
          />
        ) : (
          <>
            <div className="overflow-x-auto">
              <table className="w-full text-left text-sm">
                <thead className="bg-slate-50 text-xs font-medium uppercase text-slate-500 dark:bg-slate-800/60 dark:text-slate-400">
                  <tr>
                    <th className="px-5 py-3">Invoice #</th>
                    <th className="px-5 py-3">Customer</th>
                    <th className="px-5 py-3">Date</th>
                    <th className="px-5 py-3">Due Date</th>
                    <th className="px-5 py-3 text-right">Total</th>
                    <th className="px-5 py-3 text-right">Balance</th>
                    <th className="px-5 py-3">Status</th>
                    <th className="px-5 py-3 text-right">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                  {(query.data?.content || []).map((inv) => (
                    <tr key={inv.id} className="hover:bg-slate-50/70 dark:hover:bg-slate-800/30">
                      <td className="px-5 py-3.5 font-medium">
                        <Link to={`/app/invoices/${inv.id}`} className="text-blue-600 hover:underline">
                          {inv.invoiceNumber}
                        </Link>
                      </td>
                      <td className="px-5 py-3.5">
                        <p className="font-medium text-slate-900 dark:text-white">{inv.customerName}</p>
                        {inv.customerCompany && (
                          <p className="text-xs text-slate-500">{inv.customerCompany}</p>
                        )}
                      </td>
                      <td className="px-5 py-3.5 text-slate-600 dark:text-slate-300">{formatDate(inv.invoiceDate)}</td>
                      <td className="px-5 py-3.5">
                        <span className="text-slate-600 dark:text-slate-300">{formatDate(inv.dueDate)}</span>
                        {inv.daysOverdue > 0 && (
                          <p className="text-xs font-medium text-red-600 dark:text-red-400">
                            {inv.daysOverdue}d overdue
                          </p>
                        )}
                      </td>
                      <td className="tabular-nums px-5 py-3.5 text-right font-medium text-slate-900 dark:text-white">
                        {formatCurrency(inv.totalAmount, symbol)}
                      </td>
                      <td className="tabular-nums px-5 py-3.5 text-right font-semibold text-slate-700 dark:text-slate-200">
                        {formatCurrency(inv.outstandingAmount, symbol)}
                      </td>
                      <td className="px-5 py-3.5">
                        <InvoiceStatusBadge status={inv.status} />
                      </td>
                      <td className="px-5 py-3.5 text-right">
                        <div className="inline-flex items-center gap-1">
                          <Link
                            to={`/app/invoices/${inv.id}`}
                            className="rounded-lg p-1.5 text-slate-500 hover:bg-slate-100 hover:text-slate-900 dark:hover:bg-slate-800 dark:hover:text-white"
                            title="View invoice"
                          >
                            <Eye className="h-4 w-4" />
                          </Link>
                          <button
                            type="button"
                            onClick={() => handleDownloadPdf(inv.id, inv.invoiceNumber)}
                            className="rounded-lg p-1.5 text-slate-500 hover:bg-slate-100 hover:text-blue-600 dark:hover:bg-slate-800"
                            title="Download PDF"
                          >
                            <Download className="h-4 w-4" />
                          </button>
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <Pagination
              page={query.data!.page}
              totalPages={query.data!.totalPages}
              totalElements={query.data!.totalElements}
              onPageChange={setPage}
            />
          </>
        )}
      </Card>
    </div>
  );
}
