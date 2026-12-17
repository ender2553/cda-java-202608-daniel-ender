import { describe, it, expect, vi, beforeEach } from 'vitest';
import { fireEvent, render, screen, waitFor } from '@testing-library/react';

import SubmitTransaction from './SubmitTransaction';
import { validateTransaction } from '../api/client';

import type { ValidationResult } from '../types';

vi.mock('../api/client', () => ({
  validateTransaction: vi.fn(),
}));

const acceptedResult: ValidationResult = {
  decision: 'ACCEPTED',
  reasonCode: null,
  transactionId: 'TX-100',
};

const rejectedResult: ValidationResult = {
  decision: 'REJECTED',
  reasonCode: 'AMOUNT_EXCEEDS_LIMIT',
  transactionId: 'TX-100',
};

function fillValidForm() {
  fireEvent.change(screen.getByLabelText(/transaction id/i), {
    target: { value: 'TX-100' },
  });

  fireEvent.change(screen.getByLabelText(/account id/i), {
    target: { value: 'ACC-100' },
  });

  fireEvent.change(screen.getByLabelText(/^amount$/i), {
    target: { value: '125.50' },
  });

  fireEvent.change(screen.getByLabelText(/currency/i), {
    target: { value: 'USD' },
  });

  fireEvent.change(screen.getByLabelText(/merchant id/i), {
    target: { value: 'MER-100' },
  });

  fireEvent.change(screen.getByLabelText(/payment method/i), {
    target: { value: 'CARD' },
  });

  fireEvent.change(screen.getByLabelText(/transaction timestamp/i), {
    target: { value: '2026-12-15T09:00' },
  });

  fireEvent.change(screen.getByLabelText(/^reference$/i), {
    target: { value: 'REF-100' },
  });
}

describe('SubmitTransaction', () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  it('renders all transaction form fields', () => {
    render(<SubmitTransaction />);

    expect(screen.getByLabelText(/transaction id/i)).toBeInTheDocument();
    expect(screen.getByLabelText(/account id/i)).toBeInTheDocument();
    expect(screen.getByLabelText(/^amount$/i)).toBeInTheDocument();
    expect(screen.getByLabelText(/currency/i)).toBeInTheDocument();
    expect(screen.getByLabelText(/merchant id/i)).toBeInTheDocument();
    expect(screen.getByLabelText(/payment method/i)).toBeInTheDocument();
    expect(
      screen.getByLabelText(/transaction timestamp/i),
    ).toBeInTheDocument();
    expect(screen.getByLabelText(/^reference$/i)).toBeInTheDocument();
  });

  it('requires transaction fields before submission', () => {
    render(<SubmitTransaction />);

    const transactionId = screen.getByLabelText(/transaction id/i);

    expect(transactionId).toBeRequired();
    expect(screen.getByLabelText(/account id/i)).toBeRequired();
    expect(screen.getByLabelText(/^amount$/i)).toBeRequired();

    expect(validateTransaction).not.toHaveBeenCalled();
  });

  it('submits a valid transaction, displays the decision, and calls onValidated', async () => {
    vi.mocked(validateTransaction).mockResolvedValue(acceptedResult);

    const onValidated = vi.fn();

    render(<SubmitTransaction onValidated={onValidated} />);

    fillValidForm();

    fireEvent.click(
      screen.getByRole('button', { name: /submit for validation/i }),
    );

    await waitFor(() => {
      expect(validateTransaction).toHaveBeenCalledTimes(1);
    });

    expect(validateTransaction).toHaveBeenCalledWith(
      expect.objectContaining({
        transactionId: 'TX-100',
        accountId: 'ACC-100',
        amount: 125.5,
        currency: 'USD',
        merchantId: 'MER-100',
        paymentMethod: 'CARD',
        reference: 'REF-100',
      }),
    );

    expect(await screen.findByText('ACCEPTED')).toBeInTheDocument();

    expect(onValidated).toHaveBeenCalledWith(acceptedResult);
  });

  it('displays a rejected decision and its reason code', async () => {
    vi.mocked(validateTransaction).mockResolvedValue(rejectedResult);

    render(<SubmitTransaction />);

    fillValidForm();

    fireEvent.click(
      screen.getByRole('button', { name: /submit for validation/i }),
    );

    expect(await screen.findByText('REJECTED')).toBeInTheDocument();

    expect(
      screen.getByText('AMOUNT_EXCEEDS_LIMIT'),
    ).toBeInTheDocument();
  });

  it('displays an API error message', async () => {
    vi.mocked(validateTransaction).mockRejectedValue(
      new Error('Request failed with status 400.'),
    );

    render(<SubmitTransaction />);

    fillValidForm();

    fireEvent.click(
      screen.getByRole('button', { name: /submit for validation/i }),
    );

    expect(
      await screen.findByRole('alert'),
    ).toHaveTextContent('Request failed with status 400.');
  });

  it('displays a generic message for an unexpected error', async () => {
    vi.mocked(validateTransaction).mockRejectedValue('unexpected failure');

    render(<SubmitTransaction />);

    fillValidForm();

    fireEvent.click(
      screen.getByRole('button', { name: /submit for validation/i }),
    );

    expect(
      await screen.findByRole('alert'),
    ).toHaveTextContent(
      'An unexpected error occurred while submitting the transaction.',
    );
  });

  it('disables the submit button while the request is pending', async () => {
    let resolveRequest!: (value: ValidationResult) => void;

    vi.mocked(validateTransaction).mockReturnValue(
      new Promise<ValidationResult>((resolve) => {
        resolveRequest = resolve;
      }),
    );

    render(<SubmitTransaction />);

    fillValidForm();

    fireEvent.click(
      screen.getByRole('button', { name: /submit for validation/i }),
    );

    expect(
      await screen.findByRole('button', { name: /submitting/i }),
    ).toBeDisabled();

    resolveRequest(acceptedResult);

    await waitFor(() => {
      expect(
        screen.getByRole('button', { name: /submit for validation/i }),
      ).toBeEnabled();
    });
  });
});