import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { AuthLayout } from '../layouts/AuthLayout';
import { Input } from '../components/ui/Field';
import { Button } from '../components/ui/Button';
import { authApi } from '../services/api';
import { getApiErrorMessage } from '../utils/format';

const schema = z.object({
  email: z.string().email('Enter a valid email address'),
});

export function ForgotPasswordPage() {
  const [result, setResult] = useState<{ message: string; resetToken?: string } | null>(null);
  const [error, setError] = useState<string | null>(null);

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<{ email: string }>({ resolver: zodResolver(schema) });

  const onSubmit = async (values: { email: string }) => {
    setError(null);
    try {
      const res = await authApi.forgotPassword(values.email);
      setResult(res);
    } catch (err) {
      setError(getApiErrorMessage(err));
    }
  };

  return (
    <AuthLayout title="Reset your password" subtitle="Enter the email address associated with your account">
      {result ? (
        <div className="space-y-4">
          <div className="rounded-lg border border-emerald-200 bg-emerald-50 p-4 text-sm text-emerald-800 dark:border-emerald-900 dark:bg-emerald-950/40 dark:text-emerald-300">
            <p>{result.message}</p>
            {result.resetToken && (
              <div className="mt-3 rounded border border-emerald-300/70 bg-white/80 p-2.5 text-xs dark:bg-navy-900">
                <p className="font-semibold text-slate-700 dark:text-slate-200">
                  Development mode reset link:
                </p>
                <Link
                  to={`/reset-password?token=${encodeURIComponent(result.resetToken)}`}
                  className="mt-1 inline-block break-all font-medium text-blue-600 underline"
                >
                  Continue to reset password →
                </Link>
              </div>
            )}
          </div>
          <Link to="/login" className="block text-center text-sm font-medium text-blue-600 hover:text-blue-500">
            Back to sign in
          </Link>
        </div>
      ) : (
        <form onSubmit={handleSubmit(onSubmit)} className="space-y-4" noValidate>
          {error && (
            <div className="rounded-lg border border-red-200 bg-red-50 px-3.5 py-2.5 text-sm text-red-700">
              {error}
            </div>
          )}
          <Input
            label="Email address"
            type="email"
            placeholder="you@business.com"
            error={errors.email?.message}
            {...register('email')}
          />
          <Button type="submit" className="w-full" isLoading={isSubmitting}>
            Send reset instructions
          </Button>
          <Link to="/login" className="block text-center text-sm text-slate-600 hover:text-slate-900 dark:text-slate-400">
            Back to sign in
          </Link>
        </form>
      )}
    </AuthLayout>
  );
}
