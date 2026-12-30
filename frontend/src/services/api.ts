import { apiClient } from './apiClient';
import type {
  AuthResponse,
  BillingPeriod,
  BusinessSettings,
  CheckoutResponse,
  Customer,
  CustomerDetail,
  CustomerRequest,
  DashboardSummary,
  ForgotPasswordResponse,
  InvoiceDetail,
  InvoiceReminderResponse,
  InvoiceRequest,
  InvoiceStatus,
  InvoiceSummary,
  OverdueReport,
  PageResponse,
  Payment,
  PaymentMethod,
  PaymentRequest,
  PaymentsReport,
  PaymentStatus,
  PendingPaymentItem,
  PlanCode,
  RevenueOverview,
  RevenueReport,
  Subscription,
  SubscriptionPlan,
  UserProfile,
} from '../types/api';

export const authApi = {
  register: (payload: {
    fullName: string;
    businessName: string;
    email: string;
    phone: string;
    password: string;
    confirmPassword: string;
  }) => apiClient.post<AuthResponse>('/auth/register', payload).then((r) => r.data),

  login: (payload: { email: string; password: string }) =>
    apiClient.post<AuthResponse>('/auth/login', payload).then((r) => r.data),

  logout: (refreshToken: string | null) =>
    apiClient.post('/auth/logout', { refreshToken }).then((r) => r.data),

  forgotPassword: (email: string) =>
    apiClient.post<ForgotPasswordResponse>('/auth/forgot-password', { email }).then((r) => r.data),

  resetPassword: (payload: { token: string; newPassword: string; confirmPassword: string }) =>
    apiClient.post<{ message: string }>('/auth/reset-password', payload).then((r) => r.data),

  me: () => apiClient.get<UserProfile>('/auth/me').then((r) => r.data),

  updateProfile: (payload: { fullName: string; phone?: string }) =>
    apiClient.put<UserProfile>('/auth/me', payload).then((r) => r.data),
};

export const dashboardApi = {
  summary: () => apiClient.get<DashboardSummary>('/dashboard/summary').then((r) => r.data),
  revenue: (range: string) =>
    apiClient.get<RevenueOverview>('/dashboard/revenue', { params: { range } }).then((r) => r.data),
  recentInvoices: () =>
    apiClient.get<InvoiceSummary[]>('/dashboard/recent-invoices').then((r) => r.data),
  pendingPayments: () =>
    apiClient.get<PendingPaymentItem[]>('/dashboard/pending-payments').then((r) => r.data),
};

export const customerApi = {
  list: (params: { search?: string; archived?: boolean; page?: number; size?: number }) =>
    apiClient.get<PageResponse<Customer>>('/customers', { params }).then((r) => r.data),

  get: (id: number) => apiClient.get<CustomerDetail>(`/customers/${id}`).then((r) => r.data),

  create: (payload: CustomerRequest) =>
    apiClient.post<Customer>('/customers', payload).then((r) => r.data),

  update: (id: number, payload: CustomerRequest) =>
    apiClient.put<Customer>(`/customers/${id}`, payload).then((r) => r.data),

  archive: (id: number) => apiClient.delete<{ message: string }>(`/customers/${id}`).then((r) => r.data),
};

export const invoiceApi = {
  list: (params: {
    search?: string;
    status?: InvoiceStatus | '';
    customerId?: number;
    startDate?: string;
    endDate?: string;
    page?: number;
    size?: number;
  }) => {
    const clean = Object.fromEntries(
      Object.entries(params).filter(([, v]) => v !== '' && v !== undefined && v !== null)
    );
    return apiClient.get<PageResponse<InvoiceSummary>>('/invoices', { params: clean }).then((r) => r.data);
  },

  get: (id: number) => apiClient.get<InvoiceDetail>(`/invoices/${id}`).then((r) => r.data),

  create: (payload: InvoiceRequest) =>
    apiClient.post<InvoiceDetail>('/invoices', payload).then((r) => r.data),

  update: (id: number, payload: InvoiceRequest) =>
    apiClient.put<InvoiceDetail>(`/invoices/${id}`, payload).then((r) => r.data),

  deleteOrCancel: (id: number) =>
    apiClient.delete<{ message: string }>(`/invoices/${id}`).then((r) => r.data),

  downloadPdf: (id: number) =>
    apiClient.get<Blob>(`/invoices/${id}/pdf`, { responseType: 'blob' }).then((r) => r.data),

  logReminder: (id: number, message?: string) =>
    apiClient.post<InvoiceReminderResponse>(`/invoices/${id}/reminder`, { message }).then((r) => r.data),
};

export const paymentApi = {
  list: (params: {
    search?: string;
    invoiceId?: number;
    customerId?: number;
    method?: PaymentMethod | '';
    status?: PaymentStatus | '';
    startDate?: string;
    endDate?: string;
    page?: number;
    size?: number;
  }) => {
    const clean = Object.fromEntries(
      Object.entries(params).filter(([, v]) => v !== '' && v !== undefined && v !== null)
    );
    return apiClient.get<PageResponse<Payment>>('/payments', { params: clean }).then((r) => r.data);
  },

  record: (payload: PaymentRequest) =>
    apiClient.post<Payment>('/payments', payload).then((r) => r.data),

  update: (id: number, payload: Omit<PaymentRequest, 'invoiceId'>) =>
    apiClient.put<Payment>(`/payments/${id}`, payload).then((r) => r.data),

  voidPayment: (id: number, reason: string) =>
    apiClient.post<Payment>(`/payments/${id}/void`, { reason }).then((r) => r.data),
};

export const reportApi = {
  revenue: (params: { startDate?: string; endDate?: string }) =>
    apiClient.get<RevenueReport>('/reports/revenue', { params }).then((r) => r.data),

  overdue: () => apiClient.get<OverdueReport>('/reports/overdue').then((r) => r.data),

  payments: (params: { startDate?: string; endDate?: string }) =>
    apiClient.get<PaymentsReport>('/reports/payments', { params }).then((r) => r.data),

  exportInvoicesCsv: (params: { startDate?: string; endDate?: string }) =>
    apiClient
      .get<Blob>('/reports/invoices/export', { params, responseType: 'blob' })
      .then((r) => r.data),
};

export const settingsApi = {
  getBusiness: () => apiClient.get<BusinessSettings>('/settings/business').then((r) => r.data),
  updateBusiness: (payload: Omit<BusinessSettings, 'id' | 'nextInvoiceSeq'>) =>
    apiClient.put<BusinessSettings>('/settings/business', payload).then((r) => r.data),
};

export const subscriptionApi = {
  plans: () => apiClient.get<SubscriptionPlan[]>('/subscriptions/plans').then((r) => r.data),
  current: () => apiClient.get<Subscription>('/subscriptions/current').then((r) => r.data),
  checkout: (planCode: PlanCode, billingPeriod: BillingPeriod = 'MONTHLY') =>
    apiClient.post<CheckoutResponse>('/subscriptions/checkout', { planCode, billingPeriod }).then((r) => r.data),
};
