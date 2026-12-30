import React, { useEffect } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { Modal } from './ui/Modal';
import { Input, Select, Textarea } from './ui/Field';
import { Button } from './ui/Button';
import type { PaymentMethod, PaymentRequest } from '../types/api';
import { formatCurrency, todayIsoDate } from '../utils/format';

interface Props {
  open: boolean;
  onClose: () => void;
  invoiceId: number;
  invoiceNumber: string;
  outstandingAmount: number;
  currencySymbol?: string;
  onSubmit: (payload: PaymentRequest) => Promise<void>;
}

export function RecordPaymentModal({
  open,
  onClose,
  invoiceId,
  invoiceNumber,
  outstandingAmount,
  currencySymbol = '₹',
  onSubmit,
}: Props) {
  const schema = z.object({
    amount: z.coerce
      .number({ invalid_type_error: 'Enter a valid amount' })
      .positive('Amount must be greater than zero')
      .max(outstandingAmount, `Cannot exceed remaining balance of ${formatCurrency(outstandingAmount, currencySymbol)}`),
    paymentDate: z.string().min(1, 'Payment date is required'),
    method: z.enum(['CASH', 'UPI', 'BANK_TRANSFER', 'CARD', 'OTHER']),
    transactionReference: z.string().max(120).optional(),
    notes: z.string().max(500).optional(),
  });

  type Values = z.infer<typeof schema>;

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors, isSubmitting },
  } = useForm<Values>({
    resolver: zodResolver(schema),
    defaultValues: {
      amount: outstandingAmount,
      paymentDate: todayIsoDate(),
      method: 'UPI',
      transactionReference: '',
      notes: '',
    },
  });

  useEffect(() => {
    if (open) {
      reset({
        amount: outstandingAmount,
        paymentDate: todayIsoDate(),
        method: 'UPI',
        transactionReference: '',
        notes: '',
      });
    }
  }, [open, outstandingAmount, reset]);

  const submitHandler = async (values: Values) => {
    await onSubmit({
      invoiceId,
      amount: values.amount,
      paymentDate: values.paymentDate,
      method: values.method as PaymentMethod,
      transactionReference: values.transactionReference || undefined,
      notes: values.notes || undefined,
    });
  };

  return (
    <Modal
      open={open}
      onClose={onClose}
      title={`Record payment · ${invoiceNumber}`}
      description={`Remaining balance: ${formatCurrency(outstandingAmount, currencySymbol)}`}
      maxWidth="md"
    >
      <form onSubmit={handleSubmit(submitHandler)} className="space-y-4" noValidate>
        <div className="grid gap-4 sm:grid-cols-2">
          <Input
            label={`Amount (${currencySymbol}) *`}
            type="number"
            step="0.01"
            min="0.01"
            error={errors.amount?.message}
            {...register('amount')}
          />
          <Input
            label="Payment date *"
            type="date"
            error={errors.paymentDate?.message}
            {...register('paymentDate')}
          />
        </div>

        <Select label="Payment method *" error={errors.method?.message} {...register('method')}>
          <option value="UPI">UPI</option>
          <option value="CASH">Cash</option>
          <option value="BANK_TRANSFER">Bank Transfer</option>
          <option value="CARD">Card</option>
          <option value="OTHER">Other</option>
        </Select>

        <Input
          label="Transaction reference"
          placeholder="UTR / UPI Ref / Cheque No. (optional)"
          error={errors.transactionReference?.message}
          {...register('transactionReference')}
        />

        <Textarea
          label="Notes"
          rows={2}
          placeholder="Optional payment notes"
          error={errors.notes?.message}
          {...register('notes')}
        />

        <div className="flex justify-end gap-2 pt-2">
          <Button variant="outline" type="button" onClick={onClose}>
            Cancel
          </Button>
          <Button type="submit" variant="success" isLoading={isSubmitting}>
            Save payment
          </Button>
        </div>
      </form>
    </Modal>
  );
}
