import React from 'react';
import type { InvoiceStatus, PaymentStatus } from '../../types/api';

export function Card({ className = '', children }: { className?: string; children: React.ReactNode }) {
  return (
    <div
      className={`rounded-xl border border-slate-200 bg-white shadow-card dark:border-slate-800 dark:bg-navy-900 ${className}`}
    >
      {children}
    </div>
  );
}

export function Badge({
  tone = 'slate',
  className = '',
  children,
}: {
  tone?: 'green' | 'orange' | 'red' | 'blue' | 'slate';
  className?: string;
  children: React.ReactNode;
}) {
  const tones = {
    green: 'bg-emerald-50 text-emerald-700 ring-emerald-200 dark:bg-emerald-950/50 dark:text-emerald-300 dark:ring-emerald-800',
    orange: 'bg-orange-50 text-orange-700 ring-orange-200 dark:bg-orange-950/50 dark:text-orange-300 dark:ring-orange-800',
    red: 'bg-red-50 text-red-700 ring-red-200 dark:bg-red-950/50 dark:text-red-300 dark:ring-red-800',
    blue: 'bg-blue-50 text-blue-700 ring-blue-200 dark:bg-blue-950/50 dark:text-blue-300 dark:ring-blue-800',
    slate: 'bg-slate-100 text-slate-700 ring-slate-200 dark:bg-slate-800 dark:text-slate-300 dark:ring-slate-700',
  };
  return (
    <span
      className={`inline-flex items-center rounded-full px-2.5 py-0.5 text-xs font-medium ring-1 ring-inset ${tones[tone]} ${className}`}
    >
      {children}
    </span>
  );
}

export function InvoiceStatusBadge({ status }: { status: InvoiceStatus }) {
  switch (status) {
    case 'PAID':
      return <Badge tone="green">Paid</Badge>;
    case 'UNPAID':
      return <Badge tone="orange">Pending</Badge>;
    case 'PARTIALLY_PAID':
      return <Badge tone="orange">Partially Paid</Badge>;
    case 'OVERDUE':
      return <Badge tone="red">Overdue</Badge>;
    case 'DRAFT':
      return <Badge tone="slate">Draft</Badge>;
    case 'CANCELLED':
      return <Badge tone="slate">Cancelled</Badge>;
  }
}

export function PaymentStatusBadge({ status }: { status: PaymentStatus }) {
  return status === 'COMPLETED' ? <Badge tone="green">Completed</Badge> : <Badge tone="red">Voided</Badge>;
}

export function PageHeader({
  title,
  subtitle,
  actions,
}: {
  title: string;
  subtitle?: string;
  actions?: React.ReactNode;
}) {
  return (
    <div className="mb-6 flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
      <div>
        <h1 className="text-2xl font-semibold tracking-tight text-slate-900 dark:text-white">{title}</h1>
        {subtitle && <p className="mt-1 text-sm text-slate-500 dark:text-slate-400">{subtitle}</p>}
      </div>
      {actions && <div className="flex flex-wrap items-center gap-2">{actions}</div>}
    </div>
  );
}
