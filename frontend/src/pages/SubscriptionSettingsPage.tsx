import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { useMutation, useQuery } from '@tanstack/react-query';
import { Check, Info } from 'lucide-react';
import { toast } from 'sonner';
import { subscriptionApi } from '../services/api';
import { Button } from '../components/ui/Button';
import { Badge, Card, PageHeader } from '../components/ui/Surface';
import { ErrorState, LoadingState } from '../components/ui/States';
import type { CheckoutResponse, PlanCode } from '../types/api';
import { formatCurrency, getApiErrorMessage } from '../utils/format';

export function SubscriptionSettingsPage() {
  const [gatewayNotice, setGatewayNotice] = useState<CheckoutResponse | null>(null);

  const currentQuery = useQuery({
    queryKey: ['subscription-current'],
    queryFn: subscriptionApi.current,
  });

  const plansQuery = useQuery({
    queryKey: ['subscription-plans'],
    queryFn: subscriptionApi.plans,
  });

  const checkoutMutation = useMutation({
    mutationFn: (planCode: PlanCode) => subscriptionApi.checkout(planCode, 'MONTHLY'),
    onSuccess: (res) => {
      setGatewayNotice(res);
      if (!res.gatewayConfigured) {
        toast.info('Payment gateway is not yet configured on this server.');
      }
    },
    onError: (err) => toast.error(getApiErrorMessage(err)),
  });

  if (currentQuery.isLoading || plansQuery.isLoading) {
    return <LoadingState label="Loading subscription..." />;
  }
  if (currentQuery.isError) {
    return <ErrorState message={getApiErrorMessage(currentQuery.error)} onRetry={() => currentQuery.refetch()} />;
  }

  const sub = currentQuery.data!;
  const plans = plansQuery.data || [];
  const limit = sub.plan.maxInvoicesPerMonth;
  const used = sub.invoicesUsedThisMonth;
  const pct = limit ? Math.min(100, Math.round((used / limit) * 100)) : 0;

  return (
    <div>
      <PageHeader
        title="Subscription & Billing"
        subtitle="Manage your DuePing plan and monthly usage limits"
        actions={
          <div className="flex gap-2">
            <Link
              to="/app/settings/business"
              className="rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50 dark:border-slate-700 dark:bg-navy-900 dark:text-slate-200"
            >
              Business Profile
            </Link>
            <Link
              to="/app/settings/subscription"
              className="rounded-lg bg-slate-900 px-3 py-1.5 text-xs font-medium text-white dark:bg-white dark:text-slate-900"
            >
              Subscription
            </Link>
          </div>
        }
      />

      <Card className="mb-6 p-6">
        <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
          <div>
            <div className="flex items-center gap-2.5">
              <h2 className="text-lg font-semibold text-slate-900 dark:text-white">
                Current Plan: {sub.plan.name}
              </h2>
              <Badge tone="blue">{sub.status}</Badge>
            </div>
            <p className="mt-1 text-sm text-slate-500 dark:text-slate-400">{sub.plan.description}</p>
          </div>
          <div className="text-left sm:text-right">
            <p className="tabular-nums text-2xl font-bold text-slate-900 dark:text-white">
              {formatCurrency(sub.plan.monthlyPrice)}
              <span className="text-sm font-normal text-slate-500">/mo</span>
            </p>
          </div>
        </div>

        <div className="mt-5 border-t border-slate-200 pt-5 dark:border-slate-800">
          <div className="flex items-center justify-between text-sm">
            <span className="text-slate-600 dark:text-slate-300">Invoices created this month</span>
            <span className="tabular-nums font-semibold text-slate-900 dark:text-white">
              {limit ? `${used} / ${limit}` : `${used} (Unlimited)`}
            </span>
          </div>
          {limit && (
            <div className="mt-2 h-2 w-full overflow-hidden rounded-full bg-slate-200 dark:bg-slate-800">
              <div
                className={`h-full rounded-full transition-all ${pct >= 90 ? 'bg-red-500' : 'bg-blue-600'}`}
                style={{ width: `${pct}%` }}
              />
            </div>
          )}
        </div>
      </Card>

      {gatewayNotice && (
        <div className="mb-6 flex items-start gap-3 rounded-xl border border-blue-200 bg-blue-50 p-4 text-sm text-blue-900 dark:border-blue-900 dark:bg-blue-950/40 dark:text-blue-200">
          <Info className="mt-0.5 h-5 w-5 shrink-0 text-blue-600 dark:text-blue-400" />
          <div>
            <p className="font-semibold">Billing Provider Status: {gatewayNotice.status}</p>
            <p className="mt-1">{gatewayNotice.message}</p>
          </div>
        </div>
      )}

      <div className="grid gap-6 md:grid-cols-3">
        {plans.map((plan) => {
          const isCurrent = plan.code === sub.plan.code;
          const features = [
            plan.maxInvoicesPerMonth ? `Up to ${plan.maxInvoicesPerMonth} invoices/month` : 'Unlimited invoices',
            'Unlimited customers',
            'PDF invoice downloads',
            'Payment tracking & void audit trail',
            'WhatsApp reminders',
            ...(plan.csvExportEnabled ? ['CSV exports', 'Custom business branding'] : []),
          ];

          return (
            <Card key={plan.code} className={`flex flex-col p-6 ${isCurrent ? 'ring-2 ring-blue-600' : ''}`}>
              <div className="flex items-center justify-between">
                <h3 className="text-base font-semibold text-slate-900 dark:text-white">{plan.name}</h3>
                {isCurrent && <Badge tone="green">Current</Badge>}
              </div>
              <p className="mt-2 tabular-nums text-3xl font-bold text-slate-900 dark:text-white">
                {formatCurrency(plan.monthlyPrice)}
                <span className="text-sm font-normal text-slate-500">/mo</span>
              </p>
              <ul className="mt-5 flex-1 space-y-2.5 text-sm text-slate-600 dark:text-slate-300">
                {features.map((f) => (
                  <li key={f} className="flex items-center gap-2">
                    <Check className="h-4 w-4 shrink-0 text-emerald-500" />
                    {f}
                  </li>
                ))}
              </ul>
              <div className="mt-6">
                {isCurrent ? (
                  <Button variant="outline" className="w-full" disabled>
                    Active Plan
                  </Button>
                ) : plan.code === 'FREE' ? (
                  <Button variant="outline" className="w-full" disabled>
                    Free Tier
                  </Button>
                ) : (
                  <Button
                    className="w-full"
                    isLoading={checkoutMutation.isPending && checkoutMutation.variables === plan.code}
                    onClick={() => checkoutMutation.mutate(plan.code)}
                  >
                    Upgrade to {plan.name}
                  </Button>
                )}
              </div>
            </Card>
          );
        })}
      </div>
    </div>
  );
}
