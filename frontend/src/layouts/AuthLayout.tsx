import React from 'react';
import { CheckCircle2 } from 'lucide-react';
import { BrandLogo } from '../components/BrandLogo';

export function AuthLayout({
  title,
  subtitle,
  children,
}: {
  title: string;
  subtitle: string;
  children: React.ReactNode;
}) {
  return (
    <div className="grid min-h-screen bg-slate-50 dark:bg-navy-950 lg:grid-cols-2">
      <div className="hidden flex-col justify-between bg-navy-900 p-12 text-white lg:flex">
        <BrandLogo dark />
        <div className="max-w-md space-y-6">
          <h1 className="text-3xl font-semibold leading-tight tracking-tight">
            Create invoices, track payments and never miss a pending payment.
          </h1>
          <p className="text-sm leading-relaxed text-slate-300">
            Built for Indian small businesses, freelancers, repair shops, electricians, plumbers,
            computer service centres, printing shops, and local service providers.
          </p>
          <ul className="space-y-3 text-sm text-slate-200">
            {[
              'Professional PDF invoices in seconds',
              'Partial payment tracking with full audit trail',
              'One-click WhatsApp payment reminders',
              'Real-time overdue alerts and revenue reports',
            ].map((item) => (
              <li key={item} className="flex items-center gap-2.5">
                <CheckCircle2 className="h-4.5 w-4.5 shrink-0 text-blue-400" />
                {item}
              </li>
            ))}
          </ul>
        </div>
        <p className="text-xs text-slate-400">DuePing · Multi-tenant SaaS for Growing Businesses</p>
      </div>

      <div className="flex flex-col items-center justify-center px-4 py-10 sm:px-8">
        <div className="mb-8 lg:hidden">
          <BrandLogo />
        </div>
        <div className="w-full max-w-md rounded-xl border border-slate-200 bg-white p-7 shadow-card dark:border-slate-800 dark:bg-navy-900 sm:p-8">
          <div className="mb-6">
            <h2 className="text-xl font-semibold tracking-tight text-slate-900 dark:text-white">{title}</h2>
            <p className="mt-1 text-sm text-slate-500 dark:text-slate-400">{subtitle}</p>
          </div>
          {children}
        </div>
      </div>
    </div>
  );
}
