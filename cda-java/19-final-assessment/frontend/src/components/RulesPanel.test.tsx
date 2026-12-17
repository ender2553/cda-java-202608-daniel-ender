import { beforeEach, describe, expect, it, vi } from 'vitest';
import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { getRules, updateRule } from '../api/client';
import type { Rule } from '../types';
import { RulesPanel } from './RulesPanel';

vi.mock('../api/client', () => ({
  getRules: vi.fn(),
  updateRule: vi.fn(),
}));

const sampleRules: Rule[] = [
  { id: 'AMOUNT_BOUNDS', name: 'Amount bounds', enabled: true },
  { id: 'ACCOUNT_STATUS', name: 'Account status', enabled: false },
];

describe('RulesPanel', () => {
  beforeEach(() => {
    vi.resetAllMocks();
  });

  it('loads and displays rules with their enabled states', async () => {
    vi.mocked(getRules).mockResolvedValue(sampleRules);

    render(<RulesPanel />);

    expect(await screen.findByText('Amount bounds')).toBeInTheDocument();
    expect(screen.getByText('Account status')).toBeInTheDocument();

    expect(screen.getByRole('checkbox', { name: 'Enable Amount bounds' }))
      .toBeChecked();
    expect(screen.getByRole('checkbox', { name: 'Enable Account status' }))
      .not.toBeChecked();

    expect(getRules).toHaveBeenCalledOnce();
  });

  it('shows a loading message while rules are being fetched', () => {
    vi.mocked(getRules).mockReturnValue(new Promise(() => {}));

    render(<RulesPanel />);

    expect(screen.getByRole('status')).toHaveTextContent('Loading rules...');
  });

  it('shows an empty state when no rules are returned', async () => {
    vi.mocked(getRules).mockResolvedValue([]);

    render(<RulesPanel />);

    expect(await screen.findByText('No validation rules found.'))
      .toBeInTheDocument();
  });

  it('shows an error and allows the operator to retry loading rules', async () => {
    vi.mocked(getRules)
      .mockRejectedValueOnce(new Error('Rules service unavailable'))
      .mockResolvedValueOnce(sampleRules);

    render(<RulesPanel />);

    expect(await screen.findByRole('alert'))
      .toHaveTextContent('Rules service unavailable');

    fireEvent.click(screen.getByRole('button', { name: 'Retry' }));

    expect(await screen.findByText('Amount bounds')).toBeInTheDocument();
    expect(getRules).toHaveBeenCalledTimes(2);
  });

  it('calls updateRule and adopts the rule returned by the server', async () => {
    vi.mocked(getRules).mockResolvedValue(sampleRules);

    const serverResponse: Rule = {
      id: 'ACCOUNT_STATUS',
      name: 'Account status',
      enabled: true,
    };

    vi.mocked(updateRule).mockResolvedValue(serverResponse);

    render(<RulesPanel />);

    const toggle = await screen.findByRole('checkbox', {
      name: 'Enable Account status',
    });

    fireEvent.click(toggle);

    await waitFor(() => {
      expect(updateRule).toHaveBeenCalledWith('ACCOUNT_STATUS', true);
      expect(toggle).toBeChecked();
    });
  });

  it('adopts the server state even when it differs from the requested state', async () => {
    vi.mocked(getRules).mockResolvedValue(sampleRules);

    const serverResponse: Rule = {
      id: 'ACCOUNT_STATUS',
      name: 'Account status',
      enabled: false,
    };

    vi.mocked(updateRule).mockResolvedValue(serverResponse);

    render(<RulesPanel />);

    const toggle = await screen.findByRole('checkbox', {
      name: 'Enable Account status',
    });

    fireEvent.click(toggle);

    await waitFor(() => {
      expect(updateRule).toHaveBeenCalledWith('ACCOUNT_STATUS', true);
      expect(toggle).not.toBeChecked();
    });
  });

  it('shows an error and keeps the existing state when an update fails', async () => {
    vi.mocked(getRules).mockResolvedValue(sampleRules);
    vi.mocked(updateRule).mockRejectedValue(new Error('Update failed'));

    render(<RulesPanel />);

    const toggle = await screen.findByRole('checkbox', {
      name: 'Enable Account status',
    });

    fireEvent.click(toggle);

    expect(await screen.findByRole('alert'))
      .toHaveTextContent('Update failed');

    expect(toggle).not.toBeChecked();
  });

  it('disables a toggle while its update is pending', async () => {
    vi.mocked(getRules).mockResolvedValue(sampleRules);

    let resolveUpdate!: (rule: Rule) => void;

    vi.mocked(updateRule).mockReturnValue(
      new Promise((resolve) => {
        resolveUpdate = resolve;
      }),
    );

    render(<RulesPanel />);

    const toggle = await screen.findByRole('checkbox', {
      name: 'Enable Account status',
    });

    fireEvent.click(toggle);

    expect(toggle).toBeDisabled();

    resolveUpdate({
      id: 'ACCOUNT_STATUS',
      name: 'Account status',
      enabled: true,
    });

    await waitFor(() => {
      expect(toggle).toBeEnabled();
      expect(toggle).toBeChecked();
    });
  });

  it('renders rule names as text rather than interpreting HTML', async () => {
    const unsafeName = '<img src=x onerror=alert(1)>';

    vi.mocked(getRules).mockResolvedValue([
      { id: 'TEST_RULE', name: unsafeName, enabled: true },
    ]);

    render(<RulesPanel />);

    expect(await screen.findByText(unsafeName)).toBeInTheDocument();
    expect(document.querySelector('img')).toBeNull();
  });
});