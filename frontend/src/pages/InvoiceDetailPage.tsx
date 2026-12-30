import React, { useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  ArrowLeft,
  Ban,
  CheckCircle2,
  Download,
  Edit2,
  IndianRupee,
  MessageCircle,
  Printer,
  Share2,
} from 'lucide-react';
import { toast } from 'sonner';
import { invoiceApi, paymentApi } from '../services/api';
import { useAuth } from '../context/AuthContext';
import { Button } from '../components/ui/Button';
import { Card, InvoiceStatusBadge, PaymentStatusBadge } from '../components/ui/Surface';
import { ConfirmDialog, Modal } from '../components/ui/Modal';
import { Textarea } from '../components/ui/Field';
import { ErrorState, LoadingState } from '../components/ui/States';
import { RecordPaymentModal } from '../components/RecordPaymentModal';
import type { Payment, PaymentRequest } from '../types/api';
import {
  formatCurrency,
  formatDate,
  formatDateTime,
  formatPaymentMethod,
  getApiErrorMessage,
  triggerBlobDownload,
} from '../utils/format';

export function InvoiceDetailPage() {
  const { id } = useParams();
  const invoiceId = Number(id);
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const { user } = useAuth();
  const symbol = user?.currencySymbol || '₹';

  const [paymentModalOpen, setPaymentModalOpen] = useState(false);
  const [reminderOpen, setReminderOpen] = useState(false);
  const [reminderText, setReminderText] = useState('');
  const [cancelOpen, setCancelOpen] = useState(false);
  const [voidTarget, setVoidTarget] = useState<Payment | null>(null);
  const [voidReason, setVoidReason] = useState('');

  const query = useQuery({
    queryKey: ['invoice', invoiceId],
    queryFn: () => invoiceApi.get(invoiceId),
    enabled: Number.isFinite(invoiceId),
  });

  const invalidate = () => {
    queryClient.invalidateQueries({ queryKey: ['invoice', invoiceId] });
    queryClient.invalidateQueries({ queryKey: ['invoices'] });
    queryClient.invalidateQueries({ queryKey: ['payments'] });
    queryClient.invalidateQueries({ queryKey: ['dashboard-summary'] });
    queryClient.invalidateQueries({ queryKey: ['dashboard-revenue'] });
    queryClient.invalidateQueries({ queryKey: ['dashboard-recent-invoices'] });
    queryClient.invalidateQueries({ queryKey: ['dashboard-pending-payments'] });
  };

  const recordPaymentMutation = useMutation({
    mutationFn: (payload: PaymentRequest) => paymentApi.record(payload),
    onSuccess: () => {
      toast.success('Payment recorded and invoice balance updated');
      setPaymentModalOpen(false);
      invalidate();
    },
    onError: (err) => toast.error(getApiErrorMessage(err)),
  });

  const voidPaymentMutation = useMutation({
    mutationFn: ({ paymentId, reason }: { paymentId: number; reason: string }) =>
      paymentApi.voidPayment(paymentId, reason),
    onSuccess: () => {
      toast.success('Payment voided with audit trail');
      setVoidTarget(null);
      setVoidReason('');
      invalidate();
    },
    onError: (err) => toast.error(getApiErrorMessage(err)),
  });

  const cancelMutation = useMutation({
    mutationFn: () => invoiceApi.deleteOrCancel(invoiceId),
    onSuccess: () => {
      toast.success('Invoice removed/cancelled');
      invalidate();
      navigate('/app/invoices');
    },
    onError: (err) => toast.error(getApiErrorMessage(err)),
  });

  const reminderMutation = useMutation({
    mutationFn: (message: string) => invoiceApi.logReminder(invoiceId, message),
    onSuccess: (res) => {
      window.open(res.whatsappUrl, '_blank', 'noopener,noreferrer');
      toast.success('WhatsApp reminder opened. Confirm sending inside WhatsApp.');
      setReminderOpen(false);
      invalidate();
    },
    onError: (err) => toast.error(getApiErrorMessage(err)),
  });

  const handleDownloadPdf = async () => {
    if (!query.data) return;
    try {
      const blob = await invoiceApi.downloadPdf(query.data.id);
      triggerBlobDownload(blob, `${query.data.invoiceNumber}.pdf`);
      toast.success('PDF downloaded');
    } catch (err) {
      toast.error(getApiErrorMessage(err, 'Failed to download PDF'));
    }
  };

  const handleShare = async () => {
    if (!query.data) return;
    const shareText = `Invoice ${query.data.invoiceNumber} from ${user?.businessName} — Total: ${formatCurrency(
      query.data.totalAmount,
      symbol
    )}, Outstanding: ${formatCurrency(query.data.outstandingAmount, symbol)}, Due: ${formatDate(
      query.data.dueDate
    )}`;
    if (navigator.share) {
      try {
        await navigator.share({ title: `Invoice ${query.data.invoiceNumber}`, text: shareText });
        return;
      } catch {
        // user cancelled
      }
    }
    try {
      await navigator.clipboard.writeText(shareText);
      toast.success('Invoice summary copied to clipboard');
    } catch {
      toast.info(shareText);
    }
  };

  if (query.isLoading) return <LoadingState label="Loading invoice..." />;
  if (query.isError) return <ErrorState message={getApiErrorMessage(query.error)} onRetry={() => query.refetch()} />;

  const inv = query.data!;
  const canPay = inv.status !== 'CANCELLED' && inv.status !== 'DRAFT' && inv.status !== 'PAID' && inv.outstandingAmount > 0;
  const canRemind = inv.status !== 'CANCELLED' && inv.status !== 'PAID' && inv.outstandingAmount > 0;

  return (
    <div>
      <Link
        to="/app/invoices"
        className="no-print mb-3 inline-flex items-center gap-1.5 text-sm text-slate-500 hover:text-slate-900 dark:text-slate-400 dark:hover:text-white"
      >
        <ArrowLeft className="h-4 w-4" />
        Back to Invoices
      </Link>

      {/* Action bar */}
      <div className="no-print mb-6 flex flex-col gap-3 lg:flex-row lg:items-center lg:justify-between">
        <div>
          <div className="flex flex-wrap items-center gap-3">
            <h1 className="text-2xl font-bold tracking-tight text-slate-900 dark:text-white">
              {inv.invoiceNumber}
            </h1>
            <InvoiceStatusBadge status={inv.status} />
            {inv.daysOverdue > 0 && (
              <span className="text-xs font-semibold text-red-600 dark:text-red-400">
                {inv.daysOverdue} {inv.daysOverdue === 1 ? 'day' : 'days'} overdue
              </span>
            )}
          </div>
          <p className="mt-1 text-sm text-slate-500 dark:text-slate-400">
            Billed to{' '}
            <Link to={`/app/customers/${inv.customerId}`} className="font-medium text-blue-600 hover:underline">
              {inv.customerName}
            </Link>
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          {canPay && (
            <Button
              variant="success"
              leftIcon={<IndianRupee className="h-4 w-4" />}
              onClick={() => setPaymentModalOpen(true)}
            >
              Record Payment
            </Button>
          )}
          {canRemind && (
            <Button
              variant="primary"
              leftIcon={<MessageCircle className="h-4 w-4" />}
              onClick={() => {
                setReminderText(inv.defaultReminderMessage);
                setReminderOpen(true);
              }}
            >
              WhatsApp Reminder
            </Button>
          )}
          <Button variant="outline" leftIcon={<Download className="h-4 w-4" />} onClick={handleDownloadPdf}>
            PDF
          </Button>
          <Button variant="outline" leftIcon={<Printer className="h-4 w-4" />} onClick={() => window.print()}>
            Print
          </Button>
          <Button variant="outline" leftIcon={<Share2 className="h-4 w-4" />} onClick={handleShare}>
            Share
          </Button>
          {inv.status !== 'CANCELLED' && (
            <Link
              to={`/app/invoices/${inv.id}/edit`}
              className="inline-flex items-center gap-1.5 rounded-lg border border-slate-300 bg-white px-3.5 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50 dark:border-slate-700 dark:bg-navy-900 dark:text-slate-200"
            >
              <Edit2 className="h-4 w-4" />
              Edit
            </Link>
          )}
          {inv.status !== 'CANCELLED' && inv.amountPaid === 0 && (
            <Button
              variant="ghost"
              className="text-red-600 hover:bg-red-50 hover:text-red-700 dark:text-red-400"
              leftIcon={<Ban className="h-4 w-4" />}
              onClick={() => setCancelOpen(true)}
            >
              {inv.status === 'DRAFT' ? 'Delete' : 'Cancel'}
            </Button>
          )}
        </div>
      </div>

      {/* Invoice Document Card */}
      <Card className="p-6 sm:p-8">
        <div className="flex flex-col justify-between gap-6 border-b border-slate-200 pb-6 dark:border-slate-800 sm:flex-row">
          <div>
            <p className="text-xs font-semibold uppercase tracking-wide text-slate-500">Bill To</p>
            <h2 className="mt-1 text-lg font-semibold text-slate-900 dark:text-white">{inv.customerName}</h2>
            {inv.customerCompany && <p className="text-sm text-slate-600 dark:text-slate-300">{inv.customerCompany}</p>}
            <p className="mt-1 text-sm text-slate-500">{inv.customerPhone}</p>
            {inv.customerEmail && <p className="text-sm text-slate-500">{inv.customerEmail}</p>}
            {inv.customerAddress && <p className="mt-1 max-w-sm text-sm text-slate-500">{inv.customerAddress}</p>}
          </div>

          <div className="grid grid-cols-2 gap-x-8 gap-y-2 text-sm sm:text-right">
            <span className="text-slate-500">Invoice Date</span>
            <span className="font-medium text-slate-900 dark:text-white">{formatDate(inv.invoiceDate)}</span>
            <span className="text-slate-500">Due Date</span>
            <span className="font-medium text-slate-900 dark:text-white">{formatDate(inv.dueDate)}</span>
            <span className="text-slate-500">Total Amount</span>
            <span className="tabular-nums font-semibold text-slate-900 dark:text-white">
              {formatCurrency(inv.totalAmount, symbol)}
            </span>
            <span className="text-slate-500">Amount Paid</span>
            <span className="tabular-nums font-medium text-emerald-600 dark:text-emerald-400">
              {formatCurrency(inv.amountPaid, symbol)}
            </span>
            <span className="text-slate-500">Outstanding</span>
            <span
              className={`tabular-nums text-base font-bold ${
                inv.outstandingAmount > 0 ? 'text-orange-600 dark:text-orange-400' : 'text-emerald-600 dark:text-emerald-400'
              }`}
            >
              {formatCurrency(inv.outstandingAmount, symbol)}
            </span>
          </div>
        </div>

        {/* Items table */}
        <div className="mt-6 overflow-x-auto">
          <table className="w-full text-left text-sm">
            <thead className="bg-slate-50 text-xs font-semibold uppercase text-slate-500 dark:bg-slate-800/60">
              <tr>
                <th className="px-4 py-3">Description</th>
                <th className="px-4 py-3 text-right">Qty</th>
                <th className="px-4 py-3 text-right">Unit Price</th>
                <th className="px-4 py-3 text-right">Amount</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
              {inv.items.map((item, idx) => (
                <tr key={item.id ?? idx}>
                  <td className="px-4 py-3 text-slate-900 dark:text-white">{item.description}</td>
                  <td className="tabular-nums px-4 py-3 text-right text-slate-600 dark:text-slate-300">
                    {item.quantity}
                  </td>
                  <td className="tabular-nums px-4 py-3 text-right text-slate-600 dark:text-slate-300">
                    {formatCurrency(item.unitPrice, symbol)}
                  </td>
                  <td className="tabular-nums px-4 py-3 text-right font-medium text-slate-900 dark:text-white">
                    {formatCurrency(item.lineTotal, symbol)}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>

        {/* Totals */}
        <div className="mt-6 flex justify-end">
          <div className="w-full max-w-xs space-y-2 text-sm">
            <div className="flex justify-between">
              <span className="text-slate-500">Subtotal</span>
              <span className="tabular-nums font-medium">{formatCurrency(inv.subtotal, symbol)}</span>
            </div>
            {inv.discountAmount > 0 && (
              <div className="flex justify-between">
                <span className="text-slate-500">Discount</span>
                <span className="tabular-nums font-medium">- {formatCurrency(inv.discountAmount, symbol)}</span>
              </div>
            )}
            {inv.taxAmount > 0 && (
              <div className="flex justify-between">
                <span className="text-slate-500">Tax ({inv.taxPercent}%)</span>
                <span className="tabular-nums font-medium">{formatCurrency(inv.taxAmount, symbol)}</span>
              </div>
            )}
            <div className="flex justify-between border-t border-slate-200 pt-2 text-base font-bold dark:border-slate-700">
              <span>Grand Total</span>
              <span className="tabular-nums text-blue-600 dark:text-blue-400">
                {formatCurrency(inv.totalAmount, symbol)}
              </span>
            </div>
          </div>
        </div>

        {(inv.paymentTerms || inv.notes) && (
          <div className="mt-6 grid gap-4 border-t border-slate-200 pt-5 text-sm dark:border-slate-800 sm:grid-cols-2">
            {inv.paymentTerms && (
              <div>
                <p className="text-xs font-semibold uppercase tracking-wide text-slate-500">Payment Terms</p>
                <p className="mt-1 text-slate-600 dark:text-slate-300">{inv.paymentTerms}</p>
              </div>
            )}
            {inv.notes && (
              <div>
                <p className="text-xs font-semibold uppercase tracking-wide text-slate-500">Notes</p>
                <p className="mt-1 text-slate-600 dark:text-slate-300">{inv.notes}</p>
              </div>
            )}
          </div>
        )}
      </Card>

      {/* Payments & Reminder History */}
      <div className="no-print mt-6 grid gap-6 lg:grid-cols-2">
        <Card className="overflow-hidden">
          <div className="flex items-center justify-between border-b border-slate-200 px-5 py-4 dark:border-slate-800">
            <h2 className="text-base font-semibold text-slate-900 dark:text-white">Payment History</h2>
            {canPay && (
              <Button size="sm" variant="outline" onClick={() => setPaymentModalOpen(true)}>
                + Record
              </Button>
            )}
          </div>
          {inv.payments.length === 0 ? (
            <div className="px-5 py-8 text-center text-sm text-slate-500">No payments recorded yet.</div>
          ) : (
            <div className="divide-y divide-slate-100 dark:divide-slate-800">
              {inv.payments.map((p) => (
                <div key={p.id} className="flex items-center justify-between gap-3 px-5 py-3.5 text-sm">
                  <div>
                    <div className="flex items-center gap-2">
                      <span className="tabular-nums font-semibold text-slate-900 dark:text-white">
                        {formatCurrency(p.amount, symbol)}
                      </span>
                      <PaymentStatusBadge status={p.status} />
                    </div>
                    <p className="mt-0.5 text-xs text-slate-500">
                      {formatDate(p.paymentDate)} · {formatPaymentMethod(p.method)}
                      {p.transactionReference ? ` · Ref: ${p.transactionReference}` : ''}
                    </p>
                    {p.voidReason && (
                      <p className="mt-0.5 text-xs text-red-600 dark:text-red-400">Voided: {p.voidReason}</p>
                    )}
                  </div>
                  {p.status === 'COMPLETED' && (
                    <Button
                      size="sm"
                      variant="ghost"
                      className="text-red-600 hover:bg-red-50"
                      onClick={() => setVoidTarget(p)}
                    >
                      Void
                    </Button>
                  )}
                </div>
              ))}
            </div>
          )}
        </Card>

        <Card className="overflow-hidden">
          <div className="border-b border-slate-200 px-5 py-4 dark:border-slate-800">
            <h2 className="text-base font-semibold text-slate-900 dark:text-white">Reminder Log</h2>
            <p className="text-xs text-slate-500">User-initiated WhatsApp click-to-chat attempts (delivery confirmed in WhatsApp)</p>
          </div>
          {inv.reminders.length === 0 ? (
            <div className="px-5 py-8 text-center text-sm text-slate-500">No reminders sent yet.</div>
          ) : (
            <div className="divide-y divide-slate-100 dark:divide-slate-800">
              {inv.reminders.map((r) => (
                <div key={r.id} className="px-5 py-3.5 text-sm">
                  <div className="flex items-center justify-between">
                    <span className="inline-flex items-center gap-1.5 font-medium text-slate-800 dark:text-slate-200">
                      <CheckCircle2 className="h-3.5 w-3.5 text-blue-500" />
                      Initiated to {r.recipientPhone}
                    </span>
                    <span className="text-xs text-slate-400">{formatDateTime(r.createdAt)}</span>
                  </div>
                  <p className="mt-1 whitespace-pre-line text-xs text-slate-500 line-clamp-3">{r.messageContent}</p>
                </div>
              ))}
            </div>
          )}
        </Card>
      </div>

      {/* Modals */}
      <RecordPaymentModal
        open={paymentModalOpen}
        onClose={() => setPaymentModalOpen(false)}
        invoiceId={inv.id}
        invoiceNumber={inv.invoiceNumber}
        outstandingAmount={Number(inv.outstandingAmount)}
        currencySymbol={symbol}
        onSubmit={async (payload) => {
          await recordPaymentMutation.mutateAsync(payload);
        }}
      />

      <Modal
        open={reminderOpen}
        onClose={() => setReminderOpen(false)}
        title="Send WhatsApp Payment Reminder"
        description={`Recipient: ${inv.customerName} (${inv.customerPhone})`}
        maxWidth="lg"
      >
        <div className="space-y-4">
          <div className="rounded-lg border border-blue-200 bg-blue-50 px-3.5 py-2.5 text-xs text-blue-800 dark:border-blue-900 dark:bg-blue-950/40 dark:text-blue-200">
            This opens WhatsApp click-to-chat with your message prefilled. DuePing logs the reminder attempt as
            <strong> Initiated</strong> — you must tap Send in WhatsApp to deliver it.
          </div>
          <Textarea
            label="Reminder message"
            rows={8}
            value={reminderText}
            onChange={(e) => setReminderText(e.target.value)}
          />
          <div className="flex justify-end gap-2">
            <Button variant="outline" onClick={() => setReminderOpen(false)}>
              Cancel
            </Button>
            <Button
              variant="success"
              leftIcon={<MessageCircle className="h-4 w-4" />}
              isLoading={reminderMutation.isPending}
              onClick={() => reminderMutation.mutate(reminderText)}
            >
              Open in WhatsApp
            </Button>
          </div>
        </div>
      </Modal>

      <Modal
        open={Boolean(voidTarget)}
        onClose={() => {
          setVoidTarget(null);
          setVoidReason('');
        }}
        title="Void payment?"
        description={`This will reverse ${formatCurrency(voidTarget?.amount ?? 0, symbol)} and preserve it in the audit trail.`}
        maxWidth="sm"
      >
        <div className="space-y-4">
          <Textarea
            label="Reason for voiding *"
            rows={3}
            placeholder="e.g. Entered wrong amount or duplicate entry"
            value={voidReason}
            onChange={(e) => setVoidReason(e.target.value)}
          />
          <div className="flex justify-end gap-2">
            <Button
              variant="outline"
              onClick={() => {
                setVoidTarget(null);
                setVoidReason('');
              }}
            >
              Cancel
            </Button>
            <Button
              variant="danger"
              disabled={!voidReason.trim()}
              isLoading={voidPaymentMutation.isPending}
              onClick={() =>
                voidTarget && voidPaymentMutation.mutate({ paymentId: voidTarget.id, reason: voidReason.trim() })
              }
            >
              Void payment
            </Button>
          </div>
        </div>
      </Modal>

      <ConfirmDialog
        open={cancelOpen}
        onClose={() => setCancelOpen(false)}
        onConfirm={() => cancelMutation.mutate()}
        title={inv.status === 'DRAFT' ? 'Delete draft invoice?' : 'Cancel this invoice?'}
        description={
          inv.status === 'DRAFT'
            ? `Draft invoice ${inv.invoiceNumber} will be permanently deleted.`
            : `Invoice ${inv.invoiceNumber} will be marked as Cancelled and excluded from pending dues.`
        }
        confirmLabel={inv.status === 'DRAFT' ? 'Delete draft' : 'Cancel invoice'}
        isLoading={cancelMutation.isPending}
      />
    </div>
  );
}
