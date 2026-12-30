import React, { useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { toast } from 'sonner';
import { AuthLayout } from '../layouts/AuthLayout';
import { Input } from '../components/ui/Field';
import { Button } from '../components/ui/Button';
import { authApi } from '../services/api';
import { getApiErrorMessage } from '../utils/format';

const schema = z
  .object({
    token: z.string().min(1, 'Reset token is required'),
    newPassword: z.string().min(8, 'Password must be at least 8 characters'),
    confirmPassword: z.string().min(1, 'Please confirm your password'),
  })
  .refine((d) => d.newPassword === d.confirmPassword, {
    message: 'Passwords do not match',
    path: ['confirmPassword'],
  });

type Values = z.infer<typeof schema>;

export function ResetPasswordPage() {
  const [params] = useSearchParams();
  const navigate = useNavigate();
  const [error, setError] = useState<string | null>(null);

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<Values>({
    resolver: zodResolver(schema),
    defaultValues: {
      token: params.get('token') || '',
    },
  });

  const onSubmit = async (values: Values) => {
    setError(null);
    try {
      const res = await authApi.resetPassword(values);
      toast.success(res.message);
      navigate('/login', { replace: true });
    } catch (err) {
      setError(getApiErrorMessage(err));
    }
  };

  return (
    <AuthLayout title="Set a new password" subtitle="Choose a strong password for your DuePing account">
      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4" noValidate>
        {error && (
          <div className="rounded-lg border border-red-200 bg-red-50 px-3.5 py-2.5 text-sm text-red-700">
            {error}
          </div>
        )}
        <Input label="Reset token" error={errors.token?.message} {...register('token')} />
        <Input
          label="New password"
          type="password"
          placeholder="Min 8 characters"
          error={errors.newPassword?.message}
          {...register('newPassword')}
        />
        <Input
          label="Confirm new password"
          type="password"
          placeholder="Repeat password"
          error={errors.confirmPassword?.message}
          {...register('confirmPassword')}
        />
        <Button type="submit" className="w-full" isLoading={isSubmitting}>
          Reset password
        </Button>
        <Link to="/login" className="block text-center text-sm text-slate-600 hover:text-slate-900 dark:text-slate-400">
          Back to sign in
        </Link>
      </form>
    </AuthLayout>
  );
}
