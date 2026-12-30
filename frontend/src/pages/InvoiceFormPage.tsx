import React, { useEffect, useState } from 'react';
import { Link, useNavigate, useParams, useSearchParams } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useFieldArray, useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { ArrowLeft, Plus, Trash2 } from 'lucide-react';
import { toast } from 'sonner';
import { customerApi, invoiceApi } from '../services/api';
import { useAuth } from '../context/AuthContext';
import { Button } from '../components/ui/Button';
import { Input, Select, Textarea } from '../components/ui/Field';
import { Card, PageHeader } from '../components/ui/Surface';
import { LoadingState } from '../components/ui/States';
import { addDaysIso, formatCurrency, getApiErrorMessage, todayIsoDate } from '../utils/format';

const itemSchema = z.object({
  description: z.string().min(1, 'Description is required').max(300),
  quantity: z.coerce.number({ invalid_type_error: 'Invalid' }).positive('Qty > 0'),
  unitPrice: z.coerce.number({ invalid_type_error: 'Invalid' }).min(0, 'Price ≥ 0'),
});

const invoiceSchema = z
  .object({
    customerId: z.coerce.number().positive('Select a customer'),
    invoiceNumber: z.string().max(60).optional(),
    invoiceDate: z.string().min(1, 'Invoice date is required'),
    dueDate: z.string().min(1, 'Due date is required'),
    taxPercent: z.coerce.number().min(0, 'Tax ≥ 0').max(100, 'Tax ≤ 100'),
    discountAmount: z.coerce.number().min(0, 'Discount ≥ 0'),
    notes: z.string().max(1000).optional(),
    paymentTerms: z.string().max(500).optional(),
    items: z.array(itemSchema).min(1, 'Add at least one line item'),
  })
  .refine((d) => d.dueDate >= d.invoiceDate, {
    message: 'Due date cannot be earlier than invoice date',
    path: ['dueDate'],
  });

type FormValues = z.infer<typeof invoiceSchema>;

export function InvoiceFormPage() {
  const { id } = useParams();
  const isEdit = Boolean(id);
  const invoiceId = Number(id);
  const [searchParams] = useSearchParams();
  const preselectedCustomerId = Number(searchParams.get('customerId') || 0);
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const { user } = useAuth();
  const symbol = user?.currencySymbol || '₹';
  const [saveAsDraft, setSaveAsDraft] = useState(false);

  const customersQuery = useQuery({
    queryKey: ['customers-select'],
    queryFn: () => customerApi.list({ archived: false, page: 0, size: 100 }),
  });

  const existingQuery = useQuery({
    queryKey: ['invoice', invoiceId],
    queryFn: () => invoiceApi.get(invoiceId),
    enabled: isEdit && Number.isFinite(invoiceId),
  });

  const today = todayIsoDate();
  const {
    register,
    control,
    handleSubmit,
    watch,
    reset,
    formState: { errors, isSubmitting },
  } = useForm<FormValues>({
    resolver: zodResolver(invoiceSchema),
    defaultValues: {
      customerId: preselectedCustomerId || 0,
      invoiceNumber: '',
      invoiceDate: today,
      dueDate: addDaysIso(today, 15),
      taxPercent: 0,
      discountAmount: 0,
      notes: '',
      paymentTerms: 'Payment due within 15 days of invoice date.',
      items: [{ description: '', quantity: 1, unitPrice: 0 }],
    },
  });

  const { fields, append, remove } = useFieldArray({ control, name: 'items' });

  useEffect(() => {
    if (isEdit && existingQuery.data) {
      const inv = existingQuery.data;
      reset({
        customerId: inv.customerId,
        invoiceNumber: inv.invoiceNumber,
        invoiceDate: inv.invoiceDate,
        dueDate: inv.dueDate,
        taxPercent: Number(inv.taxPercent),
        discountAmount: Number(inv.discountAmount),
        notes: inv.notes || '',
        paymentTerms: inv.paymentTerms || '',
        items: inv.items.map((it) => ({
          description: it.description,
          quantity: Number(it.quantity),
          unitPrice: Number(it.unitPrice),
        })),
      });
    }
  }, [isEdit, existingQuery.data, reset]);

  const watchedItems = watch('items') || [];
  const watchedTax = Number(watch('taxPercent') || 0);
  const watchedDiscount = Number(watch('discountAmount') || 0);

  const previewSubtotal = watchedItems.reduce((sum, item) => {
    const qty = Number(item?.quantity || 0);
    const price = Number(item?.unitPrice || 0);
    return sum + (Number.isFinite(qty * price) ? qty * price : 0);
  }, 0);
  const previewTaxable = Math.max(0, previewSubtotal - watchedDiscount);
  const previewTax = (previewTaxable * watchedTax) / 100;
  const previewTotal = previewTaxable + previewTax;

  const saveMutation = useMutation({
    mutationFn: (payload: { values: FormValues; draft: boolean }) => {
      const body = {
        customerId: payload.values.customerId,
        invoiceNumber: payload.values.invoiceNumber || undefined,
        invoiceDate: payload.values.invoiceDate,
        dueDate: payload.values.dueDate,
        taxPercent: payload.values.taxPercent,
        discountAmount: payload.values.discountAmount,
        notes: payload.values.notes || undefined,
        paymentTerms: payload.values.paymentTerms || undefined,
        saveAsDraft: payload.draft,
        items: payload.values.items,
      };
      return isEdit ? invoiceApi.update(invoiceId, body) : invoiceApi.create(body);
    },
    onSuccess: (created) => {
      toast.success(isEdit ? 'Invoice updated' : 'Invoice created successfully');
      queryClient.invalidateQueries({ queryKey: ['invoices'] });
      queryClient.invalidateQueries({ queryKey: ['invoice', created.id] });
      queryClient.invalidateQueries({ queryKey: ['dashboard-summary'] });
      queryClient.invalidateQueries({ queryKey: ['dashboard-recent-invoices'] });
      queryClient.invalidateQueries({ queryKey: ['dashboard-pending-payments'] });
      navigate(`/app/invoices/${created.id}`);
    },
    onError: (err) => toast.error(getApiErrorMessage(err)),
  });

  if (customersQuery.isLoading || (isEdit && existingQuery.isLoading)) {
    return <LoadingState label="Preparing invoice editor..." />;
  }

  const customers = customersQuery.data?.content || [];

  const onValid = async (values: FormValues) => {
    await saveMutation.mutateAsync({ values, draft: saveAsDraft });
  };

  return (
    <div>
      <Link
        to="/app/invoices"
        className="mb-3 inline-flex items-center gap-1.5 text-sm text-slate-500 hover:text-slate-900 dark:text-slate-400 dark:hover:text-white"
      >
        <ArrowLeft className="h-4 w-4" />
        Back to Invoices
      </Link>

      <PageHeader
        title={isEdit ? `Edit Invoice ${existingQuery.data?.invoiceNumber || ''}` : 'Create Invoice'}
        subtitle="Totals are displayed as a live preview and verified securely by the server on save."
      />

      {customers.length === 0 ? (
        <Card className="p-8 text-center">
          <h2 className="text-base font-semibold text-slate-900 dark:text-white">
            Add a customer before creating an invoice
          </h2>
          <p className="mt-1 text-sm text-slate-500 dark:text-slate-400">
            Every invoice must be linked to a customer record.
          </p>
          <Link
            to="/app/customers"
            className="mt-4 inline-flex items-center gap-1.5 rounded-lg bg-blue-600 px-4 py-2 text-sm font-medium text-white hover:bg-blue-700"
          >
            Go to Customers
          </Link>
        </Card>
      ) : (
        <form onSubmit={handleSubmit(onValid)} className="space-y-6" noValidate>
          <Card className="p-6">
            <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
              <div className="sm:col-span-2">
                <Select label="Customer *" error={errors.customerId?.message} {...register('customerId')}>
                  <option value={0}>Select a customer...</option>
                  {customers.map((c) => (
                    <option key={c.id} value={c.id}>
                      {c.fullName} {c.companyName ? `(${c.companyName})` : ''} — {c.phone}
                    </option>
                  ))}
                </Select>
              </div>
              <Input
                label="Invoice number"
                placeholder="Auto-generated"
                hint="Leave blank to auto-number"
                error={errors.invoiceNumber?.message}
                {...register('invoiceNumber')}
              />
              <div className="hidden lg:block" />
              <Input
                label="Invoice date *"
                type="date"
                error={errors.invoiceDate?.message}
                {...register('invoiceDate')}
              />
              <Input
                label="Due date *"
                type="date"
                error={errors.dueDate?.message}
                {...register('dueDate')}
              />
            </div>
          </Card>

          <Card className="p-6">
            <div className="mb-4 flex items-center justify-between">
              <h2 className="text-base font-semibold text-slate-900 dark:text-white">Line Items</h2>
              <Button
                type="button"
                variant="outline"
                size="sm"
                leftIcon={<Plus className="h-4 w-4" />}
                onClick={() => append({ description: '', quantity: 1, unitPrice: 0 })}
              >
                Add item
              </Button>
            </div>

            <div className="space-y-3">
              {fields.map((field, idx) => {
                const qty = Number(watchedItems[idx]?.quantity || 0);
                const price = Number(watchedItems[idx]?.unitPrice || 0);
                const lineTotal = Number.isFinite(qty * price) ? qty * price : 0;
                return (
                  <div key={field.id} className="grid gap-3 rounded-lg border border-slate-200 p-3 dark:border-slate-800 sm:grid-cols-12 sm:items-end">
                    <div className="sm:col-span-5">
                      <Input
                        label={idx === 0 ? 'Description *' : undefined}
                        placeholder="e.g. AC Gas Refill & Service"
                        error={errors.items?.[idx]?.description?.message}
                        {...register(`items.${idx}.description`)}
                      />
                    </div>
                    <div className="sm:col-span-2">
                      <Input
                        label={idx === 0 ? 'Qty *' : undefined}
                        type="number"
                        step="0.01"
                        min="0.01"
                        error={errors.items?.[idx]?.quantity?.message}
                        {...register(`items.${idx}.quantity`)}
                      />
                    </div>
                    <div className="sm:col-span-2">
                      <Input
                        label={idx === 0 ? `Unit Price (${symbol}) *` : undefined}
                        type="number"
                        step="0.01"
                        min="0"
                        error={errors.items?.[idx]?.unitPrice?.message}
                        {...register(`items.${idx}.unitPrice`)}
                      />
                    </div>
                    <div className="flex items-center justify-between gap-2 sm:col-span-3 sm:justify-end">
                      <span className="tabular-nums text-sm font-semibold text-slate-900 dark:text-white">
                        {formatCurrency(lineTotal, symbol)}
                      </span>
                      <button
                        type="button"
                        disabled={fields.length <= 1}
                        onClick={() => remove(idx)}
                        aria-label="Remove item"
                        className="rounded-lg p-2 text-slate-400 hover:bg-red-50 hover:text-red-600 disabled:opacity-40 dark:hover:bg-red-950/40"
                      >
                        <Trash2 className="h-4 w-4" />
                      </button>
                    </div>
                  </div>
                );
              })}
            </div>
            {errors.items?.message && (
              <p className="mt-2 text-xs text-red-600">{errors.items.message}</p>
            )}

            {/* Totals Breakdown */}
            <div className="mt-6 grid gap-6 border-t border-slate-200 pt-6 dark:border-slate-800 lg:grid-cols-2">
              <div className="space-y-4">
                <div className="grid gap-4 sm:grid-cols-2">
                  <Input
                    label="Tax (%)"
                    type="number"
                    step="0.01"
                    min="0"
                    max="100"
                    error={errors.taxPercent?.message}
                    {...register('taxPercent')}
                  />
                  <Input
                    label={`Discount (${symbol})`}
                    type="number"
                    step="0.01"
                    min="0"
                    error={errors.discountAmount?.message}
                    {...register('discountAmount')}
                  />
                </div>
                <Textarea
                  label="Payment terms"
                  rows={2}
                  error={errors.paymentTerms?.message}
                  {...register('paymentTerms')}
                />
                <Textarea
                  label="Notes"
                  rows={2}
                  placeholder="Optional note shown on the invoice"
                  error={errors.notes?.message}
                  {...register('notes')}
                />
              </div>

              <div className="rounded-xl bg-slate-50 p-5 dark:bg-slate-800/60">
                <p className="mb-3 text-xs font-semibold uppercase tracking-wide text-slate-500 dark:text-slate-400">
                  Summary Preview
                </p>
                <div className="space-y-2.5 text-sm">
                  <div className="flex justify-between">
                    <span className="text-slate-600 dark:text-slate-300">Subtotal</span>
                    <span className="tabular-nums font-medium">{formatCurrency(previewSubtotal, symbol)}</span>
                  </div>
                  <div className="flex justify-between">
                    <span className="text-slate-600 dark:text-slate-300">Discount</span>
                    <span className="tabular-nums font-medium">- {formatCurrency(watchedDiscount, symbol)}</span>
                  </div>
                  <div className="flex justify-between">
                    <span className="text-slate-600 dark:text-slate-300">Tax ({watchedTax}%)</span>
                    <span className="tabular-nums font-medium">{formatCurrency(previewTax, symbol)}</span>
                  </div>
                  <div className="flex justify-between border-t border-slate-200 pt-3 text-base font-bold dark:border-slate-700">
                    <span>Grand Total</span>
                    <span className="tabular-nums text-blue-600 dark:text-blue-400">
                      {formatCurrency(previewTotal, symbol)}
                    </span>
                  </div>
                </div>
              </div>
            </div>
          </Card>

          <div className="flex flex-wrap justify-end gap-2">
            <Link
              to="/app/invoices"
              className="rounded-lg border border-slate-300 bg-white px-4 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50 dark:border-slate-700 dark:bg-navy-900 dark:text-slate-200"
            >
              Cancel
            </Link>
            <Button
              type="submit"
              variant="outline"
              isLoading={isSubmitting && saveAsDraft}
              onClick={() => setSaveAsDraft(true)}
            >
              Save as Draft
            </Button>
            <Button
              type="submit"
              isLoading={isSubmitting && !saveAsDraft}
              onClick={() => setSaveAsDraft(false)}
            >
              {isEdit ? 'Save & Update Invoice' : 'Save & Issue Invoice'}
            </Button>
          </div>
        </form>
      )}
    </div>
  );
}
