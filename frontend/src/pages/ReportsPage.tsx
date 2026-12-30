import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { Download } from 'lucide-react';
import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts';
import { toast } from 'sonner';
import { reportApi } from '../services/api';
import { useAuth } from '../context/AuthContext';
import { Button } from '../components/ui/Button';
import { Card, PageHeader } from '../components/ui/Surface';
import { EmptyState, ErrorState, LoadingState } from '../components/ui/States';
import {
  addDaysIso,
  formatCompactCurrency,
  formatCurrency,
  formatDate,
  getApiErrorMessage,
  todayIsoDate,
  triggerBlobDownload,
} from '../utils/format';

export function ReportsPage() {
  const { user } = useAuth();
  const symbol = user?.currencySymbol || '₹';
  const today = todayIsoDate();
  const [startDate, setStartDate] = useState(addDaysIso(today, -180));
  const [endDate, setEndDate] = useState(today);
  const [exporting, setExporting] = useState(false);

  const revenueQuery = useQuery({
    queryKey: ['report-revenue', { startDate, endDate }],
    queryFn: () => reportApi.revenue({ startDate, endDate }),
  });

  const overdueQuery = useQuery({
    queryKey: ['report-overdue'],
    queryFn: reportApi.overdue,
  });

  const handleCsvExport = async () => {
    setExporting(true);
    try {
      const blob = await reportApi.exportInvoicesCsv({ startDate, endDate });
      triggerBlobDownload(blob, `dueping-invoices-${startDate}-to-${endDate}.csv`);
      toast.success('CSV report downloaded');
    } catch (err) {
      toast.error(getApiErrorMessage(err, 'CSV export requires the Business plan.'));
    } finally {
      setExporting(false);
    }
  };

  return (
    <div>
      <PageHeader
        title="Reports & Analytics"
        subtitle="Real-time revenue, pending payments, overdue invoices, and customer balances"
        actions={
          <>
            <input
              type="date"
              value={startDate}
              onChange={(e) => setStartDate(e.target.value)}
              aria-label="Report start date"
              className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm dark:border-slate-700 dark:bg-navy-900 dark:text-slate-100"
            />
            <span className="text-sm text-slate-400">to</span>
            <input
              type="date"
              value={endDate}
              onChange={(e) => setEndDate(e.target.value)}
              aria-label="Report end date"
              className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm dark:border-slate-700 dark:bg-navy-900 dark:text-slate-100"
            />
            <Button
              variant="outline"
              leftIcon={<Download className="h-4 w-4" />}
              isLoading={exporting}
              onClick={handleCsvExport}
            >
              Export CSV
            </Button>
          </>
        }
      />

      {revenueQuery.isLoading ? (
        <LoadingState label="Calculating report..." />
      ) : revenueQuery.isError ? (
        <ErrorState message={getApiErrorMessage(revenueQuery.error)} onRetry={() => revenueQuery.refetch()} />
      ) : (
        <div className="space-y-6">
          {/* Summary KPIs */}
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
            <Card className="p-5">
              <p className="text-xs font-medium uppercase tracking-wide text-slate-500">Total Collected</p>
              <p className="tabular-nums mt-2 text-2xl font-bold text-emerald-600 dark:text-emerald-400">
                {formatCurrency(revenueQuery.data!.totalCollected, symbol)}
              </p>
              <p className="mt-1 text-xs text-slate-400">{revenueQuery.data!.paymentCount} payments</p>
            </Card>
            <Card className="p-5">
              <p className="text-xs font-medium uppercase tracking-wide text-slate-500">Total Invoiced</p>
              <p className="tabular-nums mt-2 text-2xl font-bold text-slate-900 dark:text-white">
                {formatCurrency(revenueQuery.data!.totalInvoiced, symbol)}
              </p>
              <p className="mt-1 text-xs text-slate-400">{revenueQuery.data!.invoiceCount} active invoices</p>
            </Card>
            <Card className="p-5">
              <p className="text-xs font-medium uppercase tracking-wide text-slate-500">Pending Balance</p>
              <p className="tabular-nums mt-2 text-2xl font-bold text-orange-600 dark:text-orange-400">
                {formatCurrency(revenueQuery.data!.totalPending, symbol)}
              </p>
            </Card>
            <Card className="p-5">
              <p className="text-xs font-medium uppercase tracking-wide text-slate-500">Total Overdue</p>
              <p className="tabular-nums mt-2 text-2xl font-bold text-red-600 dark:text-red-400">
                {formatCurrency(overdueQuery.data?.totalOverdueAmount ?? 0, symbol)}
              </p>
              <p className="mt-1 text-xs text-slate-400">
                {overdueQuery.data?.totalOverdueInvoices ?? 0} overdue invoices
              </p>
            </Card>
          </div>

          {/* Monthly Chart */}
          <Card className="p-6">
            <h2 className="mb-4 text-base font-semibold text-slate-900 dark:text-white">
              Monthly Invoiced vs Collected
            </h2>
            <div className="h-72">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={revenueQuery.data!.monthlyInvoices}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" vertical={false} />
                  <XAxis dataKey="label" tick={{ fontSize: 12, fill: '#64748b' }} axisLine={false} tickLine={false} />
                  <YAxis
                    tickFormatter={(v) => formatCompactCurrency(Number(v), symbol)}
                    tick={{ fontSize: 12, fill: '#64748b' }}
                    axisLine={false}
                    tickLine={false}
                    width={68}
                  />
                  <Tooltip formatter={(val: number) => formatCurrency(val, symbol)} />
                  <Bar dataKey="invoicedAmount" name="Invoiced" fill="#94a3b8" radius={[4, 4, 0, 0]} />
                  <Bar dataKey="collectedAmount" name="Collected" fill="#2563eb" radius={[4, 4, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            </div>
          </Card>

          {/* Customer Payment Report + Overdue Report */}
          <div className="grid gap-6 lg:grid-cols-2">
            <Card className="overflow-hidden">
              <div className="border-b border-slate-200 px-5 py-4 dark:border-slate-800">
                <h2 className="text-base font-semibold text-slate-900 dark:text-white">Customer Payment Report</h2>
              </div>
              {revenueQuery.data!.customerPayments.length === 0 ? (
                <EmptyState title="No data in range" description="Invoices in the selected date range will appear here." />
              ) : (
                <div className="overflow-x-auto">
                  <table className="w-full text-left text-sm">
                    <thead className="bg-slate-50 text-xs uppercase text-slate-500 dark:bg-slate-800/60">
                      <tr>
                        <th className="px-4 py-3">Customer</th>
                        <th className="px-4 py-3 text-right">Billed</th>
                        <th className="px-4 py-3 text-right">Paid</th>
                        <th className="px-4 py-3 text-right">Due</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                      {revenueQuery.data!.customerPayments.map((c) => (
                        <tr key={c.customerId}>
                          <td className="px-4 py-3">
                            <Link to={`/app/customers/${c.customerId}`} className="font-medium text-blue-600 hover:underline">
                              {c.customerName}
                            </Link>
                          </td>
                          <td className="tabular-nums px-4 py-3 text-right">{formatCurrency(c.totalBilled, symbol)}</td>
                          <td className="tabular-nums px-4 py-3 text-right text-emerald-600 dark:text-emerald-400">
                            {formatCurrency(c.totalPaid, symbol)}
                          </td>
                          <td className="tabular-nums px-4 py-3 text-right font-semibold text-orange-600 dark:text-orange-400">
                            {formatCurrency(c.outstandingAmount, symbol)}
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
                <h2 className="text-base font-semibold text-slate-900 dark:text-white">Overdue Invoices Report</h2>
              </div>
              {(overdueQuery.data?.invoices || []).length === 0 ? (
                <EmptyState title="Zero overdue invoices" description="Great job — every invoice is paid or within its due date." />
              ) : (
                <div className="overflow-x-auto">
                  <table className="w-full text-left text-sm">
                    <thead className="bg-slate-50 text-xs uppercase text-slate-500 dark:bg-slate-800/60">
                      <tr>
                        <th className="px-4 py-3">Invoice</th>
                        <th className="px-4 py-3">Customer</th>
                        <th className="px-4 py-3">Due</th>
                        <th className="px-4 py-3 text-right">Overdue</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                      {(overdueQuery.data?.invoices || []).map((inv) => (
                        <tr key={inv.invoiceId}>
                          <td className="px-4 py-3 font-medium">
                            <Link to={`/app/invoices/${inv.invoiceId}`} className="text-blue-600 hover:underline">
                              {inv.invoiceNumber}
                            </Link>
                          </td>
                          <td className="px-4 py-3">{inv.customerName}</td>
                          <td className="px-4 py-3 text-slate-500">
                            {formatDate(inv.dueDate)}{' '}
                            <span className="text-xs font-medium text-red-600">({inv.daysOverdue}d)</span>
                          </td>
                          <td className="tabular-nums px-4 py-3 text-right font-semibold text-red-600 dark:text-red-400">
                            {formatCurrency(inv.outstandingAmount, symbol)}
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </Card>
          </div>
        </div>
      )}
    </div>
  );
}
