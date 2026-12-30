import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import {
  AlertTriangle,
  ArrowRight,
  CheckCircle2,
  Clock,
  FileText,
  IndianRupee,
  Plus,
  Users,
} from 'lucide-react';
import {
  Area,
  AreaChart,
  CartesianGrid,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import { dashboardApi } from '../services/api';
import { useAuth } from '../context/AuthContext';
import { Card, InvoiceStatusBadge, PageHeader } from '../components/ui/Surface';
import { EmptyState, ErrorState, LoadingState } from '../components/ui/States';
import {
  formatCompactCurrency,
  formatCurrency,
  formatDate,
  formatDateTime,
  getApiErrorMessage,
} from '../utils/format';

const rangeOptions = [
  { key: '7d', label: 'Last 7 days' },
  { key: '30d', label: 'Last 30 days' },
  { key: '3m', label: 'Last 3 months' },
  { key: '6m', label: 'Last 6 months' },
  { key: 'year', label: 'This year' },
];

export function DashboardPage() {
  const { user } = useAuth();
  const [range, setRange] = useState('6m');
  const symbol = user?.currencySymbol || '₹';

  const summaryQuery = useQuery({
    queryKey: ['dashboard-summary'],
    queryFn: dashboardApi.summary,
  });

  const revenueQuery = useQuery({
    queryKey: ['dashboard-revenue', range],
    queryFn: () => dashboardApi.revenue(range),
  });

  const recentQuery = useQuery({
    queryKey: ['dashboard-recent-invoices'],
    queryFn: dashboardApi.recentInvoices,
  });

  const pendingQuery = useQuery({
    queryKey: ['dashboard-pending-payments'],
    queryFn: dashboardApi.pendingPayments,
  });

  if (summaryQuery.isLoading) {
    return <LoadingState label="Loading your dashboard..." />;
  }

  if (summaryQuery.isError) {
    return (
      <ErrorState
        message={getApiErrorMessage(summaryQuery.error)}
        onRetry={() => {
          summaryQuery.refetch();
          revenueQuery.refetch();
          recentQuery.refetch();
          pendingQuery.refetch();
        }}
      />
    );
  }

  const summary = summaryQuery.data!;
  const isFreshAccount = summary.totalCustomers === 0 && summary.totalInvoices === 0;

  const statCards = [
    {
      label: 'Total Revenue',
      value: formatCurrency(summary.totalRevenue, symbol),
      icon: IndianRupee,
      accent: 'text-emerald-600 bg-emerald-50 dark:bg-emerald-950/50 dark:text-emerald-400',
    },
    {
      label: 'Pending Payments',
      value: formatCurrency(summary.totalPendingPayments, symbol),
      icon: Clock,
      accent: 'text-orange-600 bg-orange-50 dark:bg-orange-950/50 dark:text-orange-400',
    },
    {
      label: 'Paid Invoices',
      value: String(summary.totalPaidInvoices),
      icon: CheckCircle2,
      accent: 'text-emerald-600 bg-emerald-50 dark:bg-emerald-950/50 dark:text-emerald-400',
    },
    {
      label: 'Overdue Invoices',
      value: String(summary.totalOverdueInvoices),
      icon: AlertTriangle,
      accent: 'text-red-600 bg-red-50 dark:bg-red-950/50 dark:text-red-400',
    },
    {
      label: 'Total Customers',
      value: String(summary.totalCustomers),
      icon: Users,
      accent: 'text-blue-600 bg-blue-50 dark:bg-blue-950/50 dark:text-blue-400',
    },
    {
      label: 'Total Invoices',
      value: String(summary.totalInvoices),
      icon: FileText,
      accent: 'text-slate-700 bg-slate-100 dark:bg-slate-800 dark:text-slate-300',
    },
  ];

  return (
    <div>
      <PageHeader
        title="Dashboard"
        subtitle={`Overview of ${user?.businessName || 'your business'} · ${
          summary.monthlyInvoiceLimit
            ? `${summary.invoicesThisMonth}/${summary.monthlyInvoiceLimit} invoices used this month (${summary.planCode})`
            : `${summary.invoicesThisMonth} invoices created this month`
        }`}
        actions={
          <>
            <Link
              to="/app/customers"
              className="inline-flex items-center gap-1.5 rounded-lg border border-slate-300 bg-white px-3.5 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50 dark:border-slate-700 dark:bg-navy-900 dark:text-slate-200 dark:hover:bg-slate-800"
            >
              <Users className="h-4 w-4" />
              Customers
            </Link>
            <Link
              to="/app/invoices/create"
              className="inline-flex items-center gap-1.5 rounded-lg bg-blue-600 px-3.5 py-2 text-sm font-medium text-white shadow-subtle hover:bg-blue-700"
            >
              <Plus className="h-4 w-4" />
              Create Invoice
            </Link>
          </>
        }
      />

      {isFreshAccount && (
        <Card className="mb-6 border-blue-200 bg-blue-50/70 p-5 dark:border-blue-900 dark:bg-blue-950/30">
          <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
            <div>
              <h2 className="text-base font-semibold text-slate-900 dark:text-white">
                Welcome to DuePing! Get started in 2 quick steps
              </h2>
              <p className="mt-1 text-sm text-slate-600 dark:text-slate-300">
                Add your first customer, create an invoice, and start tracking pending payments effortlessly.
              </p>
            </div>
            <div className="flex flex-wrap gap-2">
              <Link
                to="/app/customers"
                className="inline-flex items-center gap-1.5 rounded-lg bg-blue-600 px-4 py-2 text-sm font-medium text-white hover:bg-blue-700"
              >
                Add first customer
                <ArrowRight className="h-4 w-4" />
              </Link>
            </div>
          </div>
        </Card>
      )}

      {/* Summary Cards */}
      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
        {statCards.map((card) => {
          const Icon = card.icon;
          return (
            <Card key={card.label} className="p-5">
              <div className="flex items-center justify-between">
                <p className="text-sm font-medium text-slate-500 dark:text-slate-400">{card.label}</p>
                <span className={`flex h-9 w-9 items-center justify-center rounded-lg ${card.accent}`}>
                  <Icon className="h-4.5 w-4.5" />
                </span>
              </div>
              <p className="tabular-nums mt-3 text-2xl font-bold tracking-tight text-slate-900 dark:text-white">
                {card.value}
              </p>
            </Card>
          );
        })}
      </div>

      {/* Revenue Overview */}
      <Card className="mt-6 p-6">
        <div className="mb-5 flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
          <div>
            <h2 className="text-base font-semibold text-slate-900 dark:text-white">Revenue Overview</h2>
            <p className="text-sm text-slate-500 dark:text-slate-400">
              Total collected in selected period:{' '}
              <span className="tabular-nums font-semibold text-slate-900 dark:text-white">
                {formatCurrency(revenueQuery.data?.totalRevenue ?? 0, symbol)}
              </span>
            </p>
          </div>
          <div className="flex flex-wrap gap-1.5">
            {rangeOptions.map((opt) => (
              <button
                key={opt.key}
                type="button"
                onClick={() => setRange(opt.key)}
                className={`rounded-lg px-2.5 py-1.5 text-xs font-medium transition-colors ${
                  range === opt.key
                    ? 'bg-blue-600 text-white'
                    : 'bg-slate-100 text-slate-600 hover:bg-slate-200 dark:bg-slate-800 dark:text-slate-300 dark:hover:bg-slate-700'
                }`}
              >
                {opt.label}
              </button>
            ))}
          </div>
        </div>

        <div className="h-72 w-full">
          {revenueQuery.isLoading ? (
            <LoadingState label="Loading chart..." />
          ) : (
            <ResponsiveContainer width="100%" height="100%">
              <AreaChart data={revenueQuery.data?.series || []} margin={{ top: 10, right: 16, left: 0, bottom: 0 }}>
                <defs>
                  <linearGradient id="duepingRev" x1="0" y1="0" x2="0" y2="1">
                    <stop offset="5%" stopColor="#2563eb" stopOpacity={0.22} />
                    <stop offset="95%" stopColor="#2563eb" stopOpacity={0} />
                  </linearGradient>
                </defs>
                <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" vertical={false} />
                <XAxis dataKey="label" tick={{ fontSize: 12, fill: '#64748b' }} axisLine={false} tickLine={false} />
                <YAxis
                  tickFormatter={(v) => formatCompactCurrency(Number(v), symbol)}
                  tick={{ fontSize: 12, fill: '#64748b' }}
                  axisLine={false}
                  tickLine={false}
                  width={68}
                />
                <Tooltip
                  formatter={(value: number) => [formatCurrency(value, symbol), 'Collected']}
                  contentStyle={{
                    borderRadius: '10px',
                    border: '1px solid #e2e8f0',
                    fontSize: '12px',
                  }}
                />
                <Area
                  type="monotone"
                  dataKey="revenue"
                  stroke="#2563eb"
                  strokeWidth={2}
                  fill="url(#duepingRev)"
                />
              </AreaChart>
            </ResponsiveContainer>
          )}
        </div>
      </Card>

      {/* Recent Invoices + Pending Payments */}
      <div className="mt-6 grid gap-6 lg:grid-cols-2">
        <Card className="overflow-hidden">
          <div className="flex items-center justify-between border-b border-slate-200 px-5 py-4 dark:border-slate-800">
            <h2 className="text-base font-semibold text-slate-900 dark:text-white">Recent Invoices</h2>
            <Link to="/app/invoices" className="text-xs font-medium text-blue-600 hover:text-blue-500">
              View all →
            </Link>
          </div>
          {(recentQuery.data || []).length === 0 ? (
            <EmptyState
              title="No invoices yet"
              description="Invoices you create will show up here with live payment status."
            />
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-left text-sm">
                <thead className="bg-slate-50 text-xs font-medium uppercase text-slate-500 dark:bg-slate-800/60 dark:text-slate-400">
                  <tr>
                    <th className="px-4 py-3">Invoice</th>
                    <th className="px-4 py-3">Customer</th>
                    <th className="px-4 py-3">Due</th>
                    <th className="px-4 py-3 text-right">Amount</th>
                    <th className="px-4 py-3">Status</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                  {(recentQuery.data || []).slice(0, 6).map((inv) => (
                    <tr key={inv.id} className="hover:bg-slate-50/70 dark:hover:bg-slate-800/30">
                      <td className="px-4 py-3 font-medium">
                        <Link to={`/app/invoices/${inv.id}`} className="text-blue-600 hover:underline">
                          {inv.invoiceNumber}
                        </Link>
                      </td>
                      <td className="px-4 py-3 text-slate-700 dark:text-slate-200">{inv.customerName}</td>
                      <td className="px-4 py-3 text-slate-500 dark:text-slate-400">{formatDate(inv.dueDate)}</td>
                      <td className="tabular-nums px-4 py-3 text-right font-medium text-slate-900 dark:text-white">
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
          <div className="flex items-center justify-between border-b border-slate-200 px-5 py-4 dark:border-slate-800">
            <h2 className="text-base font-semibold text-slate-900 dark:text-white">Pending Payments</h2>
            <Link to="/app/reports" className="text-xs font-medium text-blue-600 hover:text-blue-500">
              Overdue report →
            </Link>
          </div>
          {(pendingQuery.data || []).length === 0 ? (
            <EmptyState
              title="All caught up!"
              description="No pending or overdue invoices at the moment."
            />
          ) : (
            <div className="divide-y divide-slate-100 dark:divide-slate-800">
              {(pendingQuery.data || []).slice(0, 6).map((item) => (
                <Link
                  key={item.invoiceId}
                  to={`/app/invoices/${item.invoiceId}`}
                  className="flex items-center justify-between px-5 py-3.5 transition-colors hover:bg-slate-50 dark:hover:bg-slate-800/30"
                >
                  <div className="min-w-0">
                    <p className="truncate text-sm font-medium text-slate-900 dark:text-white">
                      {item.customerName}
                    </p>
                    <p className="text-xs text-slate-500 dark:text-slate-400">
                      {item.invoiceNumber} · Due {formatDate(item.dueDate)}
                    </p>
                  </div>
                  <div className="ml-4 text-right">
                    <p className="tabular-nums text-sm font-semibold text-slate-900 dark:text-white">
                      {formatCurrency(item.outstandingAmount, symbol)}
                    </p>
                    {item.daysOverdue > 0 ? (
                      <p className="text-xs font-medium text-red-600 dark:text-red-400">
                        {item.daysOverdue} {item.daysOverdue === 1 ? 'day' : 'days'} overdue
                      </p>
                    ) : (
                      <p className="text-xs text-orange-600 dark:text-orange-400">Due soon</p>
                    )}
                  </div>
                </Link>
              ))}
            </div>
          )}
        </Card>
      </div>

      {/* Recent Activities */}
      <Card className="mt-6">
        <div className="border-b border-slate-200 px-5 py-4 dark:border-slate-800">
          <h2 className="text-base font-semibold text-slate-900 dark:text-white">Recent Activity</h2>
        </div>
        {summary.recentActivities.length === 0 ? (
          <div className="px-5 py-8 text-center text-sm text-slate-500 dark:text-slate-400">
            Activity such as new customers, invoices, payments, and reminders will appear here.
          </div>
        ) : (
          <ul className="divide-y divide-slate-100 dark:divide-slate-800">
            {summary.recentActivities.map((act) => (
              <li key={act.id} className="flex flex-col justify-between gap-1 px-5 py-3 text-sm sm:flex-row sm:items-center">
                <span className="text-slate-700 dark:text-slate-200">{act.description}</span>
                <span className="shrink-0 text-xs text-slate-400">{formatDateTime(act.createdAt)}</span>
              </li>
            ))}
          </ul>
        )}
      </Card>
    </div>
  );
}
