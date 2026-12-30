import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Archive, Edit2, Eye, Plus, Search, Users } from 'lucide-react';
import { toast } from 'sonner';
import { customerApi } from '../services/api';
import { useAuth } from '../context/AuthContext';
import { Button } from '../components/ui/Button';
import { Card, PageHeader } from '../components/ui/Surface';
import { ConfirmDialog } from '../components/ui/Modal';
import { EmptyState, ErrorState, LoadingState, Pagination } from '../components/ui/States';
import { CustomerFormModal } from '../components/CustomerFormModal';
import type { Customer, CustomerRequest } from '../types/api';
import { formatCurrency, getApiErrorMessage } from '../utils/format';

export function CustomersPage() {
  const { user } = useAuth();
  const symbol = user?.currencySymbol || '₹';
  const queryClient = useQueryClient();

  const [search, setSearch] = useState('');
  const [archived, setArchived] = useState(false);
  const [page, setPage] = useState(0);
  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState<Customer | null>(null);
  const [toArchive, setToArchive] = useState<Customer | null>(null);

  const customersQuery = useQuery({
    queryKey: ['customers', { search, archived, page }],
    queryFn: () => customerApi.list({ search, archived, page, size: 15 }),
  });

  const invalidateAll = () => {
    queryClient.invalidateQueries({ queryKey: ['customers'] });
    queryClient.invalidateQueries({ queryKey: ['dashboard-summary'] });
  };

  const createMutation = useMutation({
    mutationFn: (payload: CustomerRequest) => customerApi.create(payload),
    onSuccess: () => {
      toast.success('Customer added successfully');
      setModalOpen(false);
      invalidateAll();
    },
    onError: (err) => toast.error(getApiErrorMessage(err)),
  });

  const updateMutation = useMutation({
    mutationFn: ({ id, payload }: { id: number; payload: CustomerRequest }) =>
      customerApi.update(id, payload),
    onSuccess: () => {
      toast.success('Customer updated');
      setEditing(null);
      setModalOpen(false);
      invalidateAll();
    },
    onError: (err) => toast.error(getApiErrorMessage(err)),
  });

  const archiveMutation = useMutation({
    mutationFn: (id: number) => customerApi.archive(id),
    onSuccess: () => {
      toast.success('Customer archived');
      setToArchive(null);
      invalidateAll();
    },
    onError: (err) => toast.error(getApiErrorMessage(err)),
  });

  const handleFormSubmit = async (values: CustomerRequest) => {
    if (editing) {
      await updateMutation.mutateAsync({ id: editing.id, payload: values });
    } else {
      await createMutation.mutateAsync(values);
    }
  };

  return (
    <div>
      <PageHeader
        title="Customers"
        subtitle="Manage customer profiles, billing addresses, and pending balances"
        actions={
          <Button
            leftIcon={<Plus className="h-4 w-4" />}
            onClick={() => {
              setEditing(null);
              setModalOpen(true);
            }}
          >
            Add Customer
          </Button>
        }
      />

      <Card className="overflow-hidden">
        <div className="flex flex-col gap-3 border-b border-slate-200 p-4 dark:border-slate-800 sm:flex-row sm:items-center sm:justify-between">
          <div className="relative w-full max-w-sm">
            <Search className="pointer-events-none absolute top-2.5 left-3 h-4 w-4 text-slate-400" />
            <input
              type="text"
              value={search}
              onChange={(e) => {
                setSearch(e.target.value);
                setPage(0);
              }}
              placeholder="Search by name, phone, email, or company..."
              className="block w-full rounded-lg border border-slate-300 bg-white py-2 pr-3 pl-9 text-sm text-slate-900 placeholder:text-slate-400 focus:border-blue-500 focus:outline-none focus:ring-2 focus:ring-blue-500/20 dark:border-slate-700 dark:bg-navy-900 dark:text-slate-100"
            />
          </div>
          <div className="flex items-center gap-1.5">
            <button
              type="button"
              onClick={() => {
                setArchived(false);
                setPage(0);
              }}
              className={`rounded-lg px-3 py-1.5 text-xs font-medium ${
                !archived
                  ? 'bg-blue-600 text-white'
                  : 'bg-slate-100 text-slate-600 dark:bg-slate-800 dark:text-slate-300'
              }`}
            >
              Active
            </button>
            <button
              type="button"
              onClick={() => {
                setArchived(true);
                setPage(0);
              }}
              className={`rounded-lg px-3 py-1.5 text-xs font-medium ${
                archived
                  ? 'bg-blue-600 text-white'
                  : 'bg-slate-100 text-slate-600 dark:bg-slate-800 dark:text-slate-300'
              }`}
            >
              Archived
            </button>
          </div>
        </div>

        {customersQuery.isLoading ? (
          <LoadingState label="Loading customers..." />
        ) : customersQuery.isError ? (
          <div className="p-6">
            <ErrorState
              message={getApiErrorMessage(customersQuery.error)}
              onRetry={() => customersQuery.refetch()}
            />
          </div>
        ) : (customersQuery.data?.content || []).length === 0 ? (
          <EmptyState
            icon={<Users className="h-6 w-6" />}
            title={archived ? 'No archived customers' : 'No customers found'}
            description={
              search
                ? 'Try a different search keyword.'
                : 'Add your first customer to start creating invoices and tracking dues.'
            }
            action={
              !archived && !search ? (
                <Button
                  leftIcon={<Plus className="h-4 w-4" />}
                  onClick={() => {
                    setEditing(null);
                    setModalOpen(true);
                  }}
                >
                  Add Customer
                </Button>
              ) : undefined
            }
          />
        ) : (
          <>
            <div className="overflow-x-auto">
              <table className="w-full text-left text-sm">
                <thead className="bg-slate-50 text-xs font-medium uppercase text-slate-500 dark:bg-slate-800/60 dark:text-slate-400">
                  <tr>
                    <th className="px-5 py-3">Customer</th>
                    <th className="px-5 py-3">Phone</th>
                    <th className="px-5 py-3 text-right">Invoices</th>
                    <th className="px-5 py-3 text-right">Total Billed</th>
                    <th className="px-5 py-3 text-right">Outstanding</th>
                    <th className="px-5 py-3 text-right">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
                  {(customersQuery.data?.content || []).map((c) => (
                    <tr key={c.id} className="hover:bg-slate-50/70 dark:hover:bg-slate-800/30">
                      <td className="px-5 py-3.5">
                        <Link
                          to={`/app/customers/${c.id}`}
                          className="font-medium text-slate-900 hover:text-blue-600 dark:text-white dark:hover:text-blue-400"
                        >
                          {c.fullName}
                        </Link>
                        {c.companyName && (
                          <p className="text-xs text-slate-500 dark:text-slate-400">{c.companyName}</p>
                        )}
                      </td>
                      <td className="px-5 py-3.5 text-slate-600 dark:text-slate-300">{c.phone}</td>
                      <td className="tabular-nums px-5 py-3.5 text-right text-slate-700 dark:text-slate-200">
                        {c.totalInvoices}
                      </td>
                      <td className="tabular-nums px-5 py-3.5 text-right text-slate-700 dark:text-slate-200">
                        {formatCurrency(c.totalBilled, symbol)}
                      </td>
                      <td className="tabular-nums px-5 py-3.5 text-right font-semibold">
                        <span
                          className={
                            c.outstandingBalance > 0
                              ? 'text-orange-600 dark:text-orange-400'
                              : 'text-emerald-600 dark:text-emerald-400'
                          }
                        >
                          {formatCurrency(c.outstandingBalance, symbol)}
                        </span>
                      </td>
                      <td className="px-5 py-3.5 text-right">
                        <div className="inline-flex items-center gap-1">
                          <Link
                            to={`/app/customers/${c.id}`}
                            className="rounded-lg p-1.5 text-slate-500 hover:bg-slate-100 hover:text-slate-900 dark:hover:bg-slate-800 dark:hover:text-white"
                            title="View details"
                          >
                            <Eye className="h-4 w-4" />
                          </Link>
                          <button
                            type="button"
                            onClick={() => {
                              setEditing(c);
                              setModalOpen(true);
                            }}
                            className="rounded-lg p-1.5 text-slate-500 hover:bg-slate-100 hover:text-blue-600 dark:hover:bg-slate-800"
                            title="Edit customer"
                          >
                            <Edit2 className="h-4 w-4" />
                          </button>
                          {!c.archived && (
                            <button
                              type="button"
                              onClick={() => setToArchive(c)}
                              className="rounded-lg p-1.5 text-slate-500 hover:bg-red-50 hover:text-red-600 dark:hover:bg-red-950/40"
                              title="Archive customer"
                            >
                              <Archive className="h-4 w-4" />
                            </button>
                          )}
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <Pagination
              page={customersQuery.data!.page}
              totalPages={customersQuery.data!.totalPages}
              totalElements={customersQuery.data!.totalElements}
              onPageChange={setPage}
            />
          </>
        )}
      </Card>

      <CustomerFormModal
        open={modalOpen}
        onClose={() => {
          setModalOpen(false);
          setEditing(null);
        }}
        initial={editing}
        onSubmit={handleFormSubmit}
      />

      <ConfirmDialog
        open={Boolean(toArchive)}
        onClose={() => setToArchive(null)}
        onConfirm={() => toArchive && archiveMutation.mutate(toArchive.id)}
        title="Archive customer?"
        description={`"${toArchive?.fullName}" will be archived to preserve existing invoice and payment history.`}
        confirmLabel="Archive"
        isLoading={archiveMutation.isPending}
      />
    </div>
  );
}
