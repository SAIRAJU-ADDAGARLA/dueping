import React, { useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { ArrowLeft, Edit2, Mail, MapPin, Phone, Plus } from 'lucide-react';
import { toast } from 'sonner';
import { customerApi } from '../services/api';
import { useAuth } from '../context/AuthContext';
import { Button } from '../components/ui/Button';
import { Card, InvoiceStatusBadge, PageHeader, PaymentStatusBadge } from '../components/ui/Surface';
import { EmptyState, ErrorState, LoadingState } from '../components/ui/States';
import { CustomerFormModal } from '../components/CustomerFormModal';
import type { CustomerRequest } from '../types/api';
import { formatCurrency, formatDate, formatPaymentMethod, getApiErrorMessage } from '../utils/format';

export function CustomerDetailPage() {
  const { id } = useParams();
  const customerId = Number(id);
  const { user } = useAuth();
  const symbol = user?.currencySymbol || '₹';
  const queryClient = useQueryClient();
  const [editOpen, setEditOpen] = useState(false);

  const detailQuery = useQuery({
    queryKey: ['customer', customerId],
    queryFn: () => customerApi.get(customerId),
    enabled: Number.isFinite(customerId),
  });

  const updateMutation = useMutation({
    mutationFn: (payload: CustomerRequest) => customerApi.update(customerId, payload),
    onSuccess: () => {
      toast.success('Customer updated');
      setEditOpen(false);
      queryClient.invalidateQueries({ queryKey: ['customer', customerId] });
      queryClient.invalidateQueries({ queryKey: ['customers'] });
    },
    onError: (err) => toast.error(getApiErrorMessage(err)),
  });

  if (detailQuery.isLoading) return <LoadingState label="Loading customer..." />;
  if (detailQuery.isError) {
    return <ErrorState message={getApiErrorMessage(detailQuery.error)} onRetry={() => detailQuery.refetch()} />;
  }

  const { customer, invoices, payments } = detailQuery.data!;

  return (
    <div>
      <Link
        to="/app/customers"
        className="mb-3 inline-flex items-center gap-1.5 text-sm text-slate-500 hover:text-slate-900 dark:text-slate-400 dark:hover:text-white"
      >
        <ArrowLeft className="h-4 w-4" />
        Back to Customers
      </Link>

      <PageHeader
        title={customer.fullName}
        subtitle={customer.companyName || `Customer since ${formatDate(customer.createdAt)}`}
        actions={
          <>
            <Button variant="outline" leftIcon={<Edit2 className="h-4 w-4" />} onClick={() => setEditOpen(true)}>
              Edit
            </Button>
            <Link
              to={`/app/invoices/create?customerId=${customer.id}`}
              className="inline-flex items-center gap-1.5 rounded-lg bg-blue-600 px-3.5 py-2 text-sm font-medium text-white hover:bg-blue-700"
            >
              <Plus className="h-4 w-4" />
              Create Invoice
            </Link>
          </>
        }
      />

      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        {[
          { label: 'Total Invoices', value: String(customer.totalInvoices) },
          { label: 'Total Billed', value: formatCurrency(customer.totalBilled, symbol) },
          { label: 'Total Paid', value: formatCurrency(customer.totalPaid, symbol), color: 'text-emerald-600 dark:text-emerald-400' },
          {
            label: 'Outstanding Balance',
            value: formatCurrency(customer.outstandingBalance, symbol),
            color: customer.outstandingBalance > 0 ? 'text-orange-600 dark:text-orange-400' : 'text-emerald-600 dark:text-emerald-400',
          },
        ].map((stat) => (
          <Card key={stat.label} className="p-5">
            <p className="text-xs font-medium uppercase tracking-wide text-slate-500 dark:text-slate-400">
              {stat.label}
            </p>
            <p className={`tabular-nums mt-2 text-2xl font-bold ${stat.color || 'text-slate-900 dark:text-white'}`}>
              {stat.value}
            </p>
          </Card>
        ))}
      </div>

      <Card className="mt-6 p-5">
        <h2 className="text-base font-semibold text-slate-900 dark:text-white">Contact Information</h2>
        <div className="mt-4 grid gap-4 text-sm sm:grid-cols-3">
          <div className="flex items-start gap-2.5 text-slate-600 dark:text-slate-300">
            <Phone className="mt-0.5 h-4 w-4 shrink-0 text-slate-400" />
            <span>{customer.phone}</span>
          </div>
          <div className="flex items-start gap-2.5 text-slate-600 dark:text-slate-300">
            <Mail className="mt-0.5 h-4 w-4 shrink-0 text-slate-400" />
            <span>{customer.email || '—'}</span>
          </div>
          <div className="flex items-start gap-2.5 text-slate-600 dark:text-slate-300">
            <MapPin className="mt-0.5 h-4 w-4 shrink-0 text-slate-400" />
            <span>{customer.billingAddress || '—'}</span>
          </div>
        </div>
        {customer.notes && (
          <p className="mt-4 rounded-lg bg-slate-50 p-3 text-sm text-slate-600 dark:bg-slate-800/60 dark:text-slate-300">
            {customer.notes}
          </p>
        )}
      </Card>

      <div className="mt-6 grid gap-6 lg:grid-cols-2">
        <Card className="overflow-hidden">
          <div className="border-b border-slate-200 px-5 py-4 dark:border-slate-800">
            <h2 className="text-base font-semibold text-slate-900 dark:text-white">Invoice History</h2>
          </div>
          {invoices.length === 0 ? (
            <EmptyState title="No invoices yet" description="Create an invoice for this customer to see it here." />
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-left text-sm">
                <thead className="bg-slate-50 text-xs font-medium uppercase text-slate-500 dark:bg-slate-800/60">
                  <tr>
                    <th className="px-4 py-3">Invoice</th>
                    <th className="px-4 py-3">Date</th>
                    <th className="px-4 py-3 text-right">Total</th>
                    <th className="px-4 py-3">Status</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                  {invoices.map((inv) => (
                    <tr key={inv.id}>
                      <td className="px-4 py-3 font-medium">
                        <Link to={`/app/invoices/${inv.id}`} className="text-blue-600 hover:underline">
                          {inv.invoiceNumber}
                        </Link>
                      </td>
                      <td className="px-4 py-3 text-slate-500">{formatDate(inv.invoiceDate)}</td>
                      <td className="tabular-nums px-4 py-3 text-right font-medium">
                        {formatCurrency(inv.totalAmount, symbol)}
                      </td>
                      <td className="px-4 py-3">
                        <InvoiceStatusBadge status={inv.status} />
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </Card>

        <Card className="overflow-hidden">
          <div className="border-b border-slate-200 px-5 py-4 dark:border-slate-800">
            <h2 className="text-base font-semibold text-slate-900 dark:text-white">Payment History</h2>
          </div>
          {payments.length === 0 ? (
            <EmptyState title="No payments yet" description="Recorded payments from this customer appear here." />
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-left text-sm">
                <thead className="bg-slate-50 text-xs font-medium uppercase text-slate-500 dark:bg-slate-800/60">
                  <tr>
                    <th className="px-4 py-3">Date</th>
                    <th className="px-4 py-3">Invoice</th>
                    <th className="px-4 py-3">Method</th>
                    <th className="px-4 py-3 text-right">Amount</th>
                    <th className="px-4 py-3">Status</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                  {payments.map((p) => (
                    <tr key={p.id}>
                      <td className="px-4 py-3 text-slate-600 dark:text-slate-300">{formatDate(p.paymentDate)}</td>
                      <td className="px-4 py-3 font-medium">
                        <Link to={`/app/invoices/${p.invoiceId}`} className="text-blue-600 hover:underline">
                          {p.invoiceNumber}
                        </Link>
                      </td>
                      <td className="px-4 py-3 text-slate-500">{formatPaymentMethod(p.method)}</td>
                      <td className="tabular-nums px-4 py-3 text-right font-medium">
                        {formatCurrency(p.amount, symbol)}
                      </td>
                      <td className="px-4 py-3">
                        <PaymentStatusBadge status={p.status} />
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </Card>
      </div>

      <CustomerFormModal
        open={editOpen}
        onClose={() => setEditOpen(false)}
        initial={customer}
        onSubmit={async (values) => {
          await updateMutation.mutateAsync(values);
        }}
      />
    </div>
  );
}
