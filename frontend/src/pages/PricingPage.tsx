import React from 'react';
import { Link } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { Check, ArrowRight } from 'lucide-react';
import { subscriptionApi } from '../services/api';
import { BrandLogo } from '../components/BrandLogo';
import { LoadingState, ErrorState } from '../components/ui/States';
import { useAuth } from '../context/AuthContext';
import { formatCurrency, getApiErrorMessage } from '../utils/format';

export function PricingPage() {
  const { isAuthenticated } = useAuth();
  const { data: plans, isLoading, isError, error, refetch } = useQuery({
    queryKey: ['subscription-plans'],
    queryFn: subscriptionApi.plans,
  });

  return (
    <div className="min-h-screen bg-slate-50 dark:bg-navy-950">
      <header className="border-b border-slate-200 bg-white dark:border-slate-800 dark:bg-navy-900">
        <div className="mx-auto flex h-16 max-w-7xl items-center justify-between px-4 sm:px-6 lg:px-8">
          <BrandLogo />
          <div className="flex items-center gap-4">
            {isAuthenticated ? (
              <Link
                to="/app/dashboard"
                className="rounded-lg bg-blue-600 px-4 py-2 text-sm font-medium text-white hover:bg-blue-700"
              >
                Dashboard
              </Link>
            ) : (
              <>
                <Link to="/login" className="text-sm font-medium text-slate-600 hover:text-slate-900 dark:text-slate-300">
                  Sign in
                </Link>
                <Link
                  to="/register"
                  className="rounded-lg bg-blue-600 px-4 py-2 text-sm font-medium text-white hover:bg-blue-700"
                >
                  Start free
                </Link>
              </>
            )}
          </div>
        </div>
      </header>

      <main className="mx-auto max-w-6xl px-4 py-16 sm:px-6 lg:px-8">
        <div className="mx-auto max-w-2xl text-center">
          <h1 className="text-3xl font-bold tracking-tight text-slate-900 dark:text-white sm:text-4xl">
            Simple, transparent pricing
          </h1>
          <p className="mt-3 text-base text-slate-600 dark:text-slate-400">
            Start free and upgrade only when your business needs unlimited invoices or CSV exports.
          </p>
        </div>

        <div className="mt-12">
          {isLoading ? (
            <LoadingState label="Loading plans..." />
          ) : isError ? (
            <ErrorState message={getApiErrorMessage(error)} onRetry={() => refetch()} />
          ) : (
            <div className="grid gap-6 md:grid-cols-3">
              {(plans || []).map((plan) => {
                const isPopular = plan.code === 'STARTER';
                const features = [
                  plan.maxInvoicesPerMonth
                    ? `Up to ${plan.maxInvoicesPerMonth} invoices per month`
                    : 'Unlimited invoices per month',
                  'Unlimited customers',
                  'PDF invoice downloads',
                  'Partial & full payment tracking',
                  'WhatsApp click-to-chat reminders',
                  ...(plan.reportsEnabled ? ['Dashboard analytics & reports'] : []),
                  ...(plan.csvExportEnabled ? ['CSV invoice exports'] : []),
                  ...(plan.customBrandingEnabled ? ['Custom business branding'] : []),
                ];

                return (
                  <div
                    key={plan.code}
                    className={`flex flex-col rounded-2xl border p-7 ${
                      isPopular
                        ? 'border-blue-600 bg-white shadow-md ring-1 ring-blue-600 dark:bg-navy-900'
                        : 'border-slate-200 bg-white shadow-subtle dark:border-slate-800 dark:bg-navy-900'
                    }`}
                  >
                    <div className="flex items-center justify-between">
                      <h2 className="text-lg font-semibold text-slate-900 dark:text-white">{plan.name}</h2>
                      {isPopular && (
                        <span className="rounded-full bg-blue-50 px-2.5 py-0.5 text-xs font-semibold text-blue-700 dark:bg-blue-950/60 dark:text-blue-300">
                          Popular
                        </span>
                      )}
                    </div>
                    <p className="mt-2 text-sm text-slate-500 dark:text-slate-400">{plan.description}</p>
                    <div className="mt-6 flex items-baseline gap-1">
                      <span className="tabular-nums text-4xl font-bold text-slate-900 dark:text-white">
                        {formatCurrency(plan.monthlyPrice)}
                      </span>
                      <span className="text-sm text-slate-500">/month</span>
                    </div>
                    <ul className="mt-6 flex-1 space-y-3 text-sm text-slate-700 dark:text-slate-300">
                      {features.map((feat) => (
                        <li key={feat} className="flex items-start gap-2.5">
                          <Check className="mt-0.5 h-4 w-4 shrink-0 text-emerald-500" />
                          <span>{feat}</span>
                        </li>
                      ))}
                    </ul>
                    <Link
                      to={isAuthenticated ? '/app/settings/subscription' : '/register'}
                      className={`mt-8 inline-flex items-center justify-center gap-2 rounded-lg px-4 py-2.5 text-sm font-semibold transition-colors ${
                        isPopular
                          ? 'bg-blue-600 text-white hover:bg-blue-700'
                          : 'border border-slate-300 text-slate-800 hover:bg-slate-50 dark:border-slate-700 dark:text-slate-100 dark:hover:bg-slate-800'
                      }`}
                    >
                      {plan.code === 'FREE' ? 'Get started free' : `Choose ${plan.name}`}
                      <ArrowRight className="h-4 w-4" />
                    </Link>
                  </div>
                );
              })}
            </div>
          )}
        </div>
      </main>
    </div>
  );
}
