import { describe, expect, it, vi } from 'vitest';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { CustomerFormModal } from '../components/CustomerFormModal';

describe('CustomerFormModal', () => {
  it('validates required customer fields and submits valid payload', async () => {
    const onSubmit = vi.fn().mockResolvedValue(undefined);
    const user = userEvent.setup();

    render(<CustomerFormModal open onClose={() => {}} onSubmit={onSubmit} />);

    await user.click(screen.getByRole('button', { name: /add customer/i }));
    await waitFor(() => {
      expect(screen.getByText(/customer name is required/i)).toBeInTheDocument();
      expect(screen.getByText(/enter a valid phone number/i)).toBeInTheDocument();
    });

    await user.type(screen.getByLabelText(/full name/i), 'Amit Verma');
    await user.type(screen.getByLabelText(/phone number/i), '9876543210');
    await user.click(screen.getByRole('button', { name: /add customer/i }));

    await waitFor(() => {
      expect(onSubmit).toHaveBeenCalledWith(
        expect.objectContaining({
          fullName: 'Amit Verma',
          phone: '9876543210',
        })
      );
    });
  });
});
