import { describe, it, expect, vi, beforeEach } from 'vitest';
import { fireEvent, render, screen, waitFor } from '@testing-library/react';

import DecisionsTable from './DecisionsTable';
import { getDecisions } from '../api/client';

import type { DecisionRecord } from '../types';

vi.mock('../api/client', () => ({
  getDecisions: vi.fn(),
}));

const decisions: DecisionRecord[] = [
  {
    id: '1',
    transactionId: 'TX-100',
    decision: 'ACCEPTED',
    reasonCode: null,
    evaluatedAt: '2026-12-15T09:00:00Z',
  },
  {
    id: '2',
    transactionId: 'TX-200',
    decision: 'REJECTED',
    reasonCode: 'AMOUNT_EXCEEDS_LIMIT',
    evaluatedAt: '2026-12-15T09:05:00Z',
  },
];

describe('DecisionsTable', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    vi.mocked(getDecisions).mockResolvedValue(decisions);
  });

  it('loads and displays decision records', async () => {
    render(<DecisionsTable />);

    expect(await screen.findByText('TX-100')).toBeInTheDocument();
    expect(screen.getByText('TX-200')).toBeInTheDocument();

    expect(screen.getByText('ACCEPTED')).toBeInTheDocument();
    expect(screen.getByText('REJECTED')).toBeInTheDocument();

    expect(screen.getByText('AMOUNT_EXCEEDS_LIMIT')).toBeInTheDocument();
    expect(screen.getByText('—')).toBeInTheDocument();

    expect(getDecisions).toHaveBeenCalledTimes(1);
  });

  it('displays a loading message while decisions are being retrieved', () => {
    vi.mocked(getDecisions).mockReturnValue(new Promise(() => {}));

    render(<DecisionsTable />);

    expect(screen.getByRole('status')).toHaveTextContent(
      'Loading decisions...',
    );
  });

  it('displays an empty state when no decisions exist', async () => {
    vi.mocked(getDecisions).mockResolvedValue([]);

    render(<DecisionsTable />);

    expect(
      await screen.findByText(
        'No validation decisions have been recorded yet.',
      ),
    ).toBeInTheDocument();
  });

  it('displays an error when the API request fails', async () => {
    vi.mocked(getDecisions).mockRejectedValue(
      new Error('Unable to connect to the validation service.'),
    );

    render(<DecisionsTable />);

    expect(await screen.findByRole('alert')).toHaveTextContent(
      'Unable to connect to the validation service.',
    );
  });

  it('retries loading after an error', async () => {
    vi.mocked(getDecisions)
      .mockRejectedValueOnce(new Error('Temporary failure'))
      .mockResolvedValueOnce(decisions);

    render(<DecisionsTable />);

    expect(await screen.findByRole('alert')).toHaveTextContent(
      'Temporary failure',
    );

    fireEvent.click(screen.getByRole('button', { name: /retry/i }));

    expect(await screen.findByText('TX-100')).toBeInTheDocument();

    expect(getDecisions).toHaveBeenCalledTimes(2);
  });

  it('reloads decisions when refreshToken changes', async () => {
    const { rerender } = render(<DecisionsTable refreshToken={0} />);

    expect(await screen.findByText('TX-100')).toBeInTheDocument();
    expect(getDecisions).toHaveBeenCalledTimes(1);

    rerender(<DecisionsTable refreshToken={1} />);

    await waitFor(() => {
      expect(getDecisions).toHaveBeenCalledTimes(2);
    });
  });

  it('renders server-supplied values as text rather than HTML', async () => {
    const unsafeRecord: DecisionRecord = {
      id: '3',
      transactionId: '<img src=x onerror=alert(1)>',
      decision: 'REJECTED',
      reasonCode: '<script>alert(1)</script>',
      evaluatedAt: '2026-12-15T10:00:00Z',
    };

    vi.mocked(getDecisions).mockResolvedValue([unsafeRecord]);

    render(<DecisionsTable />);

    expect(
      await screen.findByText('<img src=x onerror=alert(1)>'),
    ).toBeInTheDocument();

    expect(
      screen.getByText('<script>alert(1)</script>'),
    ).toBeInTheDocument();

    expect(document.querySelector('img')).not.toBeInTheDocument();
    expect(document.querySelector('script')).not.toBeInTheDocument();
  });
});