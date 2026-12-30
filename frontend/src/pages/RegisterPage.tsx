import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { toast } from 'sonner';
import { AuthLayout } from '../layouts/AuthLayout';
import { Input } from '../components/ui/Field';
import { Button } from '../components/ui/Button';
import { authApi } from '../services/api';
import { useAuth } from '../context/AuthContext';
import { getApiErrorMessage } from '../utils/format';

const registerSchema = z
  .object({
    fullName: z.string().min(2, 'Full name is required').max(120),
    businessName: z.string().min(2, 'Business name is required').max(180),
    email: z.string().email('Enter a valid email address'),
    phone: z.string().min(7, 'Enter a valid phone number').max(20),
    password: z.string().min(8, 'Password must be at least 8 characters'),
    confirmPassword: z.string().min(1, 'Please confirm your password'),
  })
  .refine((data) => data.password === data.confirmPassword, {
    message: 'Passwords do not match',
    path: ['confirmPassword'],
  });

type RegisterValues = z.infer<typeof registerSchema>;

export function RegisterPage() {
  const { setSession } = useAuth();
  const navigate = useNavigate();
  const [serverError, setServerError] = useState<string | null>(null);

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<RegisterValues>({
    resolver: zodResolver(registerSchema),
  });

  const onSubmit = async (values: RegisterValues) => {
    setServerError(null);
    try {
      const auth = await authApi.register(values);
      setSession(auth);
      toast.success('Business account created! Welcome to DuePing.');
      navigate('/app/dashboard', { replace: true });
    } catch (err) {
      setServerError(getApiErrorMessage(err));
    }
  };

  return (
    <AuthLayout
      title="Create your DuePing account"
      subtitle="Start invoicing customers and tracking payments in under a minute"
    >
      <form onSubmit={handleSubmit(onSubmit)} className="space-y-3.5" noValidate>
        {serverError && (
          <div className="rounded-lg border border-red-200 bg-red-50 px-3.5 py-2.5 text-sm text-red-700 dark:border-red-900 dark:bg-red-950/40 dark:text-red-300">
            {serverError}
          </div>
        )}

        <Input
          label="Full name"
          placeholder="Rajesh Sharma"
          error={errors.fullName?.message}
          {...register('fullName')}
        />

        <Input
          label="Business name"
          placeholder="Sharma Cooling Services"
          error={errors.businessName?.message}
          {...register('businessName')}
        />

        <Input
          label="Email address"
          type="email"
          placeholder="rajesh@sharmacooling.in"
          error={errors.email?.message}
          {...register('email')}
        />

        <Input
          label="Phone number"
          placeholder="+91 98765 43210"
          error={errors.phone?.message}
          {...register('phone')}
        />

        <div className="grid gap-3.5 sm:grid-cols-2">
          <Input
            label="Password"
            type="password"
            placeholder="Min 8 characters"
            error={errors.password?.message}
            {...register('password')}
          />
          <Input
            label="Confirm password"
            type="password"
            placeholder="Repeat password"
            error={errors.confirmPassword?.message}
            {...register('confirmPassword')}
          />
        </div>

        <Button type="submit" className="w-full" isLoading={isSubmitting}>
          Create free account
        </Button>

        <p className="pt-2 text-center text-sm text-slate-600 dark:text-slate-400">
          Already have an account?{' '}
          <Link to="/login" className="font-medium text-blue-600 hover:text-blue-500">
            Sign in
          </Link>
        </p>
      </form>
    </AuthLayout>
  );
}
