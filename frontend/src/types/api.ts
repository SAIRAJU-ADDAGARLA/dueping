export type InvoiceStatus = 'DRAFT' | 'UNPAID' | 'PARTIALLY_PAID' | 'PAID' | 'OVERDUE' | 'CANCELLED';
export type PaymentMethod = 'CASH' | 'UPI' | 'BANK_TRANSFER' | 'CARD' | 'OTHER';
export type PaymentStatus = 'COMPLETED' | 'VOIDED';
export type PlanCode = 'FREE' | 'STARTER' | 'BUSINESS';
export type SubscriptionStatus = 'ACTIVE' | 'TRIALING' | 'PAST_DUE' | 'CANCELLED' | 'EXPIRED' | 'PENDING_PAYMENT';
export type BillingPeriod = 'MONTHLY' | 'YEARLY';

export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}

export interface ApiErrorResponse {
  timestamp: string;
  status: number;
  error: string;
  code: string;
  message: string;
  path: string;
  fieldErrors?: Record<string, string>;
}

export interface UserProfile {
  id: number;
  fullName: string;
  email: string;
  phone: string | null;
  role: string;
  businessId: number;
  businessName: string;
  currency: string;
  currencySymbol: string;
  invoicePrefix: string;
  planCode: PlanCode;
  planName: string;
}

export interface AuthResponse {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  expiresIn: number;
  user: UserProfile;
}

export interface ForgotPasswordResponse {
  message: string;
  resetToken?: string;
}

export interface Customer {
  id: number;
  fullName: string;
  phone: string;
  email: string | null;
  companyName: string | null;
  billingAddress: string | null;
  notes: string | null;
  archived: boolean;
  totalInvoices: number;
  totalBilled: number;
  totalPaid: number;
  outstandingBalance: number;
  createdAt: string;
  updatedAt: string;
}

export interface CustomerRequest {
  fullName: string;
  phone: string;
  email?: string;
  companyName?: string;
  billingAddress?: string;
  notes?: string;
}

export interface CustomerDetail {
  customer: Customer;
  invoices: InvoiceSummary[];
  payments: Payment[];
}

export interface InvoiceItem {
  id?: number;
  description: string;
  quantity: number;
  unitPrice: number;
  lineTotal?: number;
  sortOrder?: number;
}

export interface InvoiceRequest {
  customerId: number;
  invoiceNumber?: string;
  invoiceDate: string;
  dueDate: string;
  taxPercent: number;
  discountAmount: number;
  notes?: string;
  paymentTerms?: string;
  saveAsDraft?: boolean;
  items: { description: string; quantity: number; unitPrice: number }[];
}

export interface InvoiceSummary {
  id: number;
  invoiceNumber: string;
  customerId: number;
  customerName: string;
  customerCompany: string | null;
  customerPhone: string;
  invoiceDate: string;
  dueDate: string;
  totalAmount: number;
  amountPaid: number;
  outstandingAmount: number;
  status: InvoiceStatus;
  daysOverdue: number;
  createdAt: string;
}

export interface ReminderLog {
  id: number;
  channel: string;
  recipientPhone: string;
  messageContent: string;
  status: 'INITIATED';
  createdAt: string;
}

export interface InvoiceDetail {
  id: number;
  invoiceNumber: string;
  customerId: number;
  customerName: string;
  customerCompany: string | null;
  customerPhone: string;
  customerEmail: string | null;
  customerAddress: string | null;
  invoiceDate: string;
  dueDate: string;
  subtotal: number;
  taxPercent: number;
  taxAmount: number;
  discountAmount: number;
  totalAmount: number;
  amountPaid: number;
  outstandingAmount: number;
  status: InvoiceStatus;
  daysOverdue: number;
  notes: string | null;
  paymentTerms: string | null;
  items: InvoiceItem[];
  payments: Payment[];
  reminders: ReminderLog[];
  defaultReminderMessage: string;
  whatsappUrl: string | null;
  cancelledAt: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface InvoiceReminderResponse {
  logId: number;
  whatsappUrl: string;
  recipientPhone: string;
  messageContent: string;
  status: 'INITIATED';
  note: string;
  createdAt: string;
}

export interface Payment {
  id: number;
  invoiceId: number;
  invoiceNumber: string;
  customerId: number;
  customerName: string;
  amount: number;
  paymentDate: string;
  method: PaymentMethod;
  transactionReference: string | null;
  notes: string | null;
  status: PaymentStatus;
  voidReason: string | null;
  voidedAt: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface PaymentRequest {
  invoiceId: number;
  amount: number;
  paymentDate: string;
  method: PaymentMethod;
  transactionReference?: string;
  notes?: string;
}

export interface ActivityLog {
  id: number;
  eventType: string;
  entityType: string;
  entityId: number | null;
  description: string;
  createdAt: string;
}

export interface DashboardSummary {
  totalRevenue: number;
  totalPendingPayments: number;
  totalPaidInvoices: number;
  totalOverdueInvoices: number;
  totalCustomers: number;
  totalInvoices: number;
  invoicesThisMonth: number;
  monthlyInvoiceLimit: number | null;
  planCode: PlanCode;
  recentActivities: ActivityLog[];
}

export interface RevenueSeriesPoint {
  label: string;
  period: string;
  revenue: number;
  paymentCount: number;
}

export interface RevenueOverview {
  range: string;
  startDate: string;
  endDate: string;
  totalRevenue: number;
  series: RevenueSeriesPoint[];
}

export interface PendingPaymentItem {
  invoiceId: number;
  invoiceNumber: string;
  customerId: number;
  customerName: string;
  customerPhone: string;
  outstandingAmount: number;
  totalAmount: number;
  dueDate: string;
  daysOverdue: number;
  status: InvoiceStatus;
}

export interface CustomerPaymentReportItem {
  customerId: number;
  customerName: string;
  phone: string;
  invoiceCount: number;
  totalBilled: number;
  totalPaid: number;
  outstandingAmount: number;
}

export interface MonthlyInvoiceReportItem {
  month: string;
  label: string;
  invoiceCount: number;
  invoicedAmount: number;
  collectedAmount: number;
  outstandingAmount: number;
}

export interface RevenueReport {
  startDate: string;
  endDate: string;
  totalCollected: number;
  totalInvoiced: number;
  totalPending: number;
  invoiceCount: number;
  paymentCount: number;
  revenueTrend: RevenueSeriesPoint[];
  monthlyInvoices: MonthlyInvoiceReportItem[];
  customerPayments: CustomerPaymentReportItem[];
}

export interface OverdueReport {
  totalOverdueInvoices: number;
  totalOverdueAmount: number;
  invoices: PendingPaymentItem[];
}

export interface PaymentsReport {
  startDate: string;
  endDate: string;
  totalAmount: number;
  paymentCount: number;
  byMethod: Record<string, number>;
  payments: Payment[];
}

export interface BusinessSettings {
  id: number;
  name: string;
  ownerName: string;
  email: string | null;
  phone: string | null;
  address: string | null;
  website: string | null;
  logoUrl: string | null;
  invoicePrefix: string;
  nextInvoiceSeq: number;
  defaultPaymentTerms: string | null;
  currency: string;
  currencySymbol: string;
  invoiceFooterMessage: string | null;
  gstNumber: string | null;
  paymentInstructions: string | null;
}

export interface SubscriptionPlan {
  id: number;
  code: PlanCode;
  name: string;
  description: string;
  monthlyPrice: number;
  currency: string;
  maxInvoicesPerMonth: number | null;
  maxCustomers: number | null;
  pdfEnabled: boolean;
  whatsappEnabled: boolean;
  reportsEnabled: boolean;
  csvExportEnabled: boolean;
  customBrandingEnabled: boolean;
}

export interface Subscription {
  id: number;
  status: SubscriptionStatus;
  billingPeriod: BillingPeriod;
  startDate: string;
  endDate: string | null;
  provider: string;
  invoicesUsedThisMonth: number;
  plan: SubscriptionPlan;
}

export interface CheckoutResponse {
  gatewayConfigured: boolean;
  provider: string;
  status: string;
  planCode: string;
  amount: number;
  currency: string;
  orderId?: string;
  publicKey?: string;
  message: string;
}
