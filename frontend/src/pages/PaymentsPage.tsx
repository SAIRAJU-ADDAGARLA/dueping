import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { CreditCard, Search } from 'lucide-react';
import { toast } from 'sonner';
import { paymentApi } from '../services/api';
import { useAuth } from '../context/AuthContext';
import { Button } from '../components/ui/Button';
import { Card, PageHeader, PaymentStatusBadge } from '../components/ui/Surface';
import { Modal } from '../components/ui/Modal';
import { Textarea } from '../components/ui/Field';
import { EmptyState, ErrorState, LoadingState, Pagination } from '../components/ui/States';
import type { Payment, PaymentMethod } from '../types/api';
import { formatCurrency, formatDate, formatPaymentMethod, getApiErrorMessage } from '../utils/format';

export function PaymentsPage() {
  const { user } = useAuth();
  const symbol = user?.currencySymbol || '₹';
  const queryClient = useQueryClient();

  const [search, setSearch] = useState('');
  const [method, setMethod] = useState<PaymentMethod | ''>('');
  const [startDate, setStartDate] = useState('');
  const [endDate, setEndDate] = useState('');
  const [page, setPage] = useState(0);
  const [voidTarget, setVoidTarget] = useState<Payment | null>(null);
  const [voidReason, setVoidReason] = useState('');

  const query = useQuery({
    queryKey: ['payments', { search, method, startDate, endDate, page }],
    queryFn: () =>
      paymentApi.list({
        search,
        method,
        startDate: startDate || undefined,
        endDate: endDate || undefined,
        page,
        size: 15,
      }),
  });

  const voidMutation = useMutation({
    mutationFn: ({ id, reason }: { id: number; reason: string }) => paymentApi.voidPayment(id, reason),
    onSuccess: () => {
      toast.success('Payment voided and invoice balance updated');
      setVoidTarget(null);
      setVoidReason('');
      queryClient.invalidateQueries({ queryKey: ['payments'] });
      queryClient.invalidateQueries({ queryKey: ['dashboard-summary'] });
      queryClient.invalidateQueries({ queryKey: ['dashboard-revenue'] });
    },
    onError: (err) => toast.error(getApiErrorMessage(err)),
  });

  return (
    <div>
      <PageHeader
        title="Payments"
        subtitle="Track all received payments, filter by date or method, and manage reversals"
        actions={
          <Link
            to="/app/invoices"
            className="inline-flex items-center gap-1.5 rounded-lg border border-slate-300 bg-white px-3.5 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50 dark:border-slate-700 dark:bg-navy-900 dark:text-slate-200"
          >
            Record payment from invoice →
          </Link>
        }
      />

      <Card className="overflow-hidden">
        <div className="flex flex-col gap-3 border-b border-slate-200 p-4 dark:border-slate-800 lg:flex-row lg:items-center lg:justify-between">
          <div className="relative w-full max-w-sm">
            <Search className="pointer-events-none absolute top-2.5 left-3 h-4 w-4 text-slate-400" />
            <input
              type="text"
              value={search}
              onChange={(e) => {
                setSearch(e.target.value);
                setPage(0);
              }}
              placeholder="Search invoice #, customer, or reference..."
              className="block w-full rounded-lg border border-slate-300 bg-white py-2 pr-3 pl-9 text-sm text-slate-900 placeholder:text-slate-400 focus:border-blue-500 focus:outline-none dark:border-slate-700 dark:bg-navy-900 dark:text-slate-100"
            />
          </div>
          <div className="flex flex-wrap items-center gap-2">
            <select
              value={method}
              onChange={(e) => {
                setMethod(e.target.value as PaymentMethod | '');
                setPage(0);
              }}
              aria-label="Filter by payment method"
              className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm dark:border-slate-700 dark:bg-navy-900 dark:text-slate-100"
            >
              <option value="">All methods</option>
              <option value="UPI">UPI</option>
              <option value="CASH">Cash</option>
              <option value="BANK_TRANSFER">Bank Transfer</option>
              <option value="CARD">Card</option>
              <option value="OTHER">Other</option>
            </select>
            <input
              type="date"
              value={startDate}
              onChange={(e) => {
                setStartDate(e.target.value);
                setPage(0);
              }}
              aria-label="Start date"
              className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm dark:border-slate-700 dark:bg-navy-900 dark:text-slate-100"
            />
            <input
              type="date"
              value={endDate}
              onChange={(e) => {
                setEndDate(e.target.value);
                setPage(0);
              }}
              aria-label="End date"
              className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm dark:border-slate-700 dark:bg-navy-900 dark:text-slate-100"
            />
          </div>
        </div>

        {query.isLoading ? (
          <LoadingState label="Loading payments..." />
        ) : query.isError ? (
          <div className="p-6">
            <ErrorState message={getApiErrorMessage(query.error)} onRetry={() => query.refetch()} />
          </div>
        ) : (query.data?.content || []).length === 0 ? (
          <EmptyState
            icon={<CreditCard className="h-6 w-6" />}
            title="No payments recorded yet"
            description="Open any pending invoice and click Record Payment to log cash, UPI, bank transfer, or card receipts."
          />
        ) : (
          <>
            <div className="overflow-x-auto">
              <table className="w-full text-left text-sm">
                <thead className="bg-slate-50 text-xs font-medium uppercase text-slate-500 dark:bg-slate-800/60 dark:text-slate-400">
                  <tr>
                    <th className="px-5 py-3">Date</th>
                    <th className="px-5 py-3">Invoice</th>
                    <th className="px-5 py-3">Customer</th>
                    <th className="px-5 py-3">Method</th>
                    <th className="px-5 py-3">Reference</th>
                    <th className="px-5 py-3 text-right">Amount</th>
                    <th className="px-5 py-3">Status</th>
                    <th className="px-5 py-3 text-right">Action</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                  {(query.data?.content || []).map((p) => (
                    <tr key={p.id} className="hover:bg-slate-50/70 dark:hover:bg-slate-800/30">
                      <td className="px-5 py-3.5 text-slate-600 dark:text-slate-300">{formatDate(p.paymentDate)}</td>
                      <td className="px-5 py-3.5 font-medium">
                        <Link to={`/app/invoices/${p.invoiceId}`} className="text-blue-600 hover:underline">
                          {p.invoiceNumber}
                        </Link>
                      </td>
                      <td className="px-5 py-3.5 text-slate-900 dark:text-white">{p.customerName}</td>
                      <td className="px-5 py-3.5 text-slate-600 dark:text-slate-300">
                        {formatPaymentMethod(p.method)}
                      </td>
                      <td className="px-5 py-3.5 text-slate-500">{p.transactionReference || '—'}</td>
                      <td className="tabular-nums px-5 py-3.5 text-right font-semibold text-slate-900 dark:text-white">
                        {formatCurrency(p.amount, symbol)}
                      </td>
                      <td className="px-5 py-3.5">
                        <PaymentStatusBadge status={p.status} />
                      </td>
                      <td className="px-5 py-3.5 text-right">
                        {p.status === 'COMPLETED' ? (
                          <Button
                            size="sm"
                            variant="ghost"
                            className="text-red-600 hover:bg-red-50"
                            onClick={() => setVoidTarget(p)}
                          >
                            Void
                          </Button>
                        ) : (
                          <span className="text-xs text-slate-400" title={p.voidReason || ''}>
                            Reversed
                          </span>
                        )}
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

      <Modal
        open={Boolean(voidTarget)}
        onClose={() => {
          setVoidTarget(null);
          setVoidReason('');
        }}
        title="Void payment?"
        description={`Reverse ${formatCurrency(voidTarget?.amount ?? 0, symbol)} on ${voidTarget?.invoiceNumber}?`}
        maxWidth="sm"
      >
        <div className="space-y-4">
          <Textarea
            label="Reason for voiding *"
            rows={3}
            placeholder="e.g. Incorrect entry"
            value={voidReason}
            onChange={(e) => setVoidReason(e.target.value)}
          />
          <div className="flex justify-end gap-2">
            <Button variant="outline" onClick={() => setVoidTarget(null)}>
              Cancel
            </Button>
            <Button
              variant="danger"
              disabled={!voidReason.trim()}
              isLoading={voidMutation.isPending}
              onClick={() => voidTarget && voidMutation.mutate({ id: voidTarget.id, reason: voidReason.trim() })}
            >
              Void payment
            </Button>
          </div>
        </div>
      </Modal>
    </div>
  );
}
