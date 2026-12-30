import React, { useEffect } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { Modal } from './ui/Modal';
import { Input, Textarea } from './ui/Field';
import { Button } from './ui/Button';
import type { Customer, CustomerRequest } from '../types/api';

const customerSchema = z.object({
  fullName: z.string().min(2, 'Customer name is required').max(160),
  phone: z.string().min(7, 'Enter a valid phone number').max(30),
  email: z.string().email('Enter a valid email address').optional().or(z.literal('')),
  companyName: z.string().max(180).optional(),
  billingAddress: z.string().max(500).optional(),
  notes: z.string().max(1000).optional(),
});

type CustomerFormValues = z.infer<typeof customerSchema>;

interface Props {
  open: boolean;
  onClose: () => void;
  onSubmit: (values: CustomerRequest) => Promise<void>;
  initial?: Customer | null;
}

export function CustomerFormModal({ open, onClose, onSubmit, initial }: Props) {
  const {
    register,
    handleSubmit,
    reset,
    formState: { errors, isSubmitting },
  } = useForm<CustomerFormValues>({
    resolver: zodResolver(customerSchema),
    defaultValues: {
      fullName: '',
      phone: '',
      email: '',
      companyName: '',
      billingAddress: '',
      notes: '',
    },
  });

  useEffect(() => {
    if (open) {
      reset({
        fullName: initial?.fullName || '',
        phone: initial?.phone || '',
        email: initial?.email || '',
        companyName: initial?.companyName || '',
        billingAddress: initial?.billingAddress || '',
        notes: initial?.notes || '',
      });
    }
  }, [open, initial, reset]);

  const submitHandler = async (values: CustomerFormValues) => {
    await onSubmit({
      fullName: values.fullName,
      phone: values.phone,
      email: values.email || undefined,
      companyName: values.companyName || undefined,
      billingAddress: values.billingAddress || undefined,
      notes: values.notes || undefined,
    });
  };

  return (
    <Modal
      open={open}
      onClose={onClose}
      title={initial ? 'Edit customer' : 'Add customer'}
      description="Store contact and billing details for quick invoicing and WhatsApp reminders."
      maxWidth="lg"
    >
      <form onSubmit={handleSubmit(submitHandler)} className="space-y-4" noValidate>
        <div className="grid gap-4 sm:grid-cols-2">
          <Input
            label="Full name *"
            placeholder="Amit Verma"
            error={errors.fullName?.message}
            {...register('fullName')}
          />
          <Input
            label="Phone number *"
            placeholder="+91 98765 43210"
            error={errors.phone?.message}
            {...register('phone')}
          />
        </div>
        <div className="grid gap-4 sm:grid-cols-2">
          <Input
            label="Email address"
            type="email"
            placeholder="amit@example.com"
            error={errors.email?.message}
            {...register('email')}
          />
          <Input
            label="Company / business name"
            placeholder="Optional"
            error={errors.companyName?.message}
            {...register('companyName')}
          />
        </div>
        <Textarea
          label="Billing address"
          rows={2}
          placeholder="Street, area, city, PIN code"
          error={errors.billingAddress?.message}
          {...register('billingAddress')}
        />
        <Textarea
          label="Notes"
          rows={2}
          placeholder="Optional internal notes about this customer"
          error={errors.notes?.message}
          {...register('notes')}
        />
        <div className="flex justify-end gap-2 pt-2">
          <Button variant="outline" type="button" onClick={onClose}>
            Cancel
          </Button>
          <Button type="submit" isLoading={isSubmitting}>
            {initial ? 'Save changes' : 'Add customer'}
          </Button>
        </div>
      </form>
    </Modal>
  );
}
