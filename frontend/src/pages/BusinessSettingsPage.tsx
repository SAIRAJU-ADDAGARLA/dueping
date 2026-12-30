import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { Upload, X } from 'lucide-react';
import { toast } from 'sonner';
import { settingsApi } from '../services/api';
import { useAuth } from '../context/AuthContext';
import { Button } from '../components/ui/Button';
import { Input, Select, Textarea } from '../components/ui/Field';
import { Card, PageHeader } from '../components/ui/Surface';
import { ErrorState, LoadingState } from '../components/ui/States';
import { getApiErrorMessage } from '../utils/format';

const schema = z.object({
  name: z.string().min(2, 'Business name is required').max(180),
  ownerName: z.string().min(2, 'Owner name is required').max(120),
  email: z.string().email('Enter a valid email').optional().or(z.literal('')),
  phone: z.string().max(30).optional(),
  address: z.string().max(500).optional(),
  website: z.string().max(255).optional(),
  gstNumber: z.string().max(30).optional(),
  invoicePrefix: z
    .string()
    .min(1, 'Invoice prefix is required')
    .max(12)
    .regex(/^[A-Za-z0-9_-]+$/, 'Use letters, numbers, hyphens, or underscores'),
  currency: z.string().min(1),
  currencySymbol: z.string().max(10).optional(),
  defaultPaymentTerms: z.string().max(500).optional(),
  paymentInstructions: z.string().max(500).optional(),
  invoiceFooterMessage: z.string().max(500).optional(),
});

type Values = z.infer<typeof schema>;

export function BusinessSettingsPage() {
  const { refreshProfile } = useAuth();
  const queryClient = useQueryClient();
  const [logoUrl, setLogoUrl] = useState<string | null>(null);

  const query = useQuery({
    queryKey: ['business-settings'],
    queryFn: settingsApi.getBusiness,
  });

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors, isSubmitting },
  } = useForm<Values>({ resolver: zodResolver(schema) });

  useEffect(() => {
    if (query.data) {
      reset({
        name: query.data.name,
        ownerName: query.data.ownerName,
        email: query.data.email || '',
        phone: query.data.phone || '',
        address: query.data.address || '',
        website: query.data.website || '',
        gstNumber: query.data.gstNumber || '',
        invoicePrefix: query.data.invoicePrefix,
        currency: query.data.currency || 'INR',
        currencySymbol: query.data.currencySymbol || '₹',
        defaultPaymentTerms: query.data.defaultPaymentTerms || '',
        paymentInstructions: query.data.paymentInstructions || '',
        invoiceFooterMessage: query.data.invoiceFooterMessage || '',
      });
      setLogoUrl(query.data.logoUrl);
    }
  }, [query.data, reset]);

  const mutation = useMutation({
    mutationFn: (values: Values) =>
      settingsApi.updateBusiness({
        name: values.name,
        ownerName: values.ownerName,
        email: values.email || null,
        phone: values.phone || null,
        address: values.address || null,
        website: values.website || null,
        logoUrl: logoUrl || null,
        gstNumber: values.gstNumber || null,
        invoicePrefix: values.invoicePrefix,
        currency: values.currency,
        currencySymbol: values.currencySymbol || '₹',
        defaultPaymentTerms: values.defaultPaymentTerms || null,
        paymentInstructions: values.paymentInstructions || null,
        invoiceFooterMessage: values.invoiceFooterMessage || null,
      }),
    onSuccess: async () => {
      toast.success('Business settings saved');
      queryClient.invalidateQueries({ queryKey: ['business-settings'] });
      await refreshProfile();
    },
    onError: (err) => toast.error(getApiErrorMessage(err)),
  });

  const handleLogoUpload = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    if (file.size > 200 * 1024) {
      toast.error('Please upload a logo smaller than 200 KB (PNG or JPG).');
      return;
    }
    const reader = new FileReader();
    reader.onload = () => setLogoUrl(String(reader.result));
    reader.readAsDataURL(file);
  };

  if (query.isLoading) return <LoadingState label="Loading settings..." />;
  if (query.isError) return <ErrorState message={getApiErrorMessage(query.error)} onRetry={() => query.refetch()} />;

  return (
    <div>
      <PageHeader
        title="Business Settings"
        subtitle="These details appear on newly generated invoices and PDF downloads"
        actions={
          <div className="flex gap-2">
            <Link
              to="/app/settings/business"
              className="rounded-lg bg-slate-900 px-3 py-1.5 text-xs font-medium text-white dark:bg-white dark:text-slate-900"
            >
              Business Profile
            </Link>
            <Link
              to="/app/settings/subscription"
              className="rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50 dark:border-slate-700 dark:bg-navy-900 dark:text-slate-200"
            >
              Subscription
            </Link>
          </div>
        }
      />

      <form onSubmit={handleSubmit((v) => mutation.mutateAsync(v))} className="space-y-6" noValidate>
        <Card className="p-6">
          <h2 className="mb-4 text-base font-semibold text-slate-900 dark:text-white">Brand &amp; Contact Details</h2>

          <div className="mb-5 flex flex-wrap items-center gap-4">
            <div className="flex h-16 w-28 items-center justify-center overflow-hidden rounded-lg border border-dashed border-slate-300 bg-slate-50 dark:border-slate-700 dark:bg-slate-800/40">
              {logoUrl ? (
                <img src={logoUrl} alt="Business logo" className="max-h-full max-w-full object-contain" />
              ) : (
                <span className="text-xs text-slate-400">No logo</span>
              )}
            </div>
            <div className="flex items-center gap-2">
              <label className="inline-flex cursor-pointer items-center gap-1.5 rounded-lg border border-slate-300 bg-white px-3 py-2 text-xs font-medium text-slate-700 hover:bg-slate-50 dark:border-slate-700 dark:bg-navy-900 dark:text-slate-200">
                <Upload className="h-3.5 w-3.5" />
                Upload logo
                <input type="file" accept="image/png,image/jpeg" className="hidden" onChange={handleLogoUpload} />
              </label>
              {logoUrl && (
                <Button type="button" variant="ghost" size="sm" onClick={() => setLogoUrl(null)}>
                  <X className="h-4 w-4" />
                  Remove
                </Button>
              )}
            </div>
          </div>

          <div className="grid gap-4 sm:grid-cols-2">
            <Input label="Business name *" error={errors.name?.message} {...register('name')} />
            <Input label="Owner name *" error={errors.ownerName?.message} {...register('ownerName')} />
            <Input label="Business email" type="email" error={errors.email?.message} {...register('email')} />
            <Input label="Phone number" error={errors.phone?.message} {...register('phone')} />
            <Input label="Website" placeholder="https://" error={errors.website?.message} {...register('website')} />
            <Input label="GST Number (optional)" error={errors.gstNumber?.message} {...register('gstNumber')} />
          </div>
          <div className="mt-4">
            <Textarea label="Business address" rows={2} error={errors.address?.message} {...register('address')} />
          </div>
        </Card>

        <Card className="p-6">
          <h2 className="mb-4 text-base font-semibold text-slate-900 dark:text-white">Invoice Preferences</h2>
          <div className="grid gap-4 sm:grid-cols-3">
            <Input label="Invoice prefix *" hint="Example: INV → INV-0001" error={errors.invoicePrefix?.message} {...register('invoicePrefix')} />
            <Select label="Currency *" {...register('currency')}>
              <option value="INR">INR (₹)</option>
              <option value="USD">USD ($)</option>
              <option value="EUR">EUR (€)</option>
              <option value="GBP">GBP (£)</option>
            </Select>
            <Input label="Currency symbol" error={errors.currencySymbol?.message} {...register('currencySymbol')} />
          </div>
          <div className="mt-4 grid gap-4 sm:grid-cols-2">
            <Textarea label="Default payment terms" rows={2} {...register('defaultPaymentTerms')} />
            <Textarea
              label="Payment instructions (UPI ID / Bank details)"
              rows={2}
              placeholder="UPI: yourshop@upi · Bank: ..."
              {...register('paymentInstructions')}
            />
          </div>
          <div className="mt-4">
            <Input label="Invoice footer message" placeholder="Thank you for your business!" {...register('invoiceFooterMessage')} />
          </div>
        </Card>

        <div className="flex justify-end">
          <Button type="submit" isLoading={isSubmitting || mutation.isPending}>
            Save Settings
          </Button>
        </div>
      </form>
    </div>
  );
}
