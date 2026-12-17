/*
 * API client tests.
 *
 * IMPLEMENTATION NOTE:
 * These tests verify that all frontend API requests use the shared typed
 * client, send the correct HTTP methods and payloads, and handle errors
 * safely and consistently.
 */

import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';

import {
  ApiError,
  apiBaseUrl,
  getDecisions,
  getRules,
  updateRule,
  validateTransaction,
} from './client';

import type {
  DecisionRecord,
  Rule,
  Transaction,
  ValidationResult,
} from '../types';

describe('api/client', () => {
  beforeEach(() => {
    vi.stubGlobal('fetch', vi.fn());
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    vi.restoreAllMocks();
  });

  const mockFetch = () => vi.mocked(fetch);

  const transaction: Transaction = {
    transactionId: 'TX-100',
    accountId: 'ACC-100',
    amount: 125.5,
    currency: 'USD',
    merchantId: 'MER-100',
    paymentMethod: 'CARD',
    timestamp: '2026-12-14T10:00:00Z',
    reference: 'REF-100',
  };

  const validationResult: ValidationResult = {
    decision: 'ACCEPTED',
    reasonCode: null,
    transactionId: 'TX-100',
  };

  const decisions: DecisionRecord[] = [
    {
      id: '1',
      transactionId: 'TX-100',
      decision: 'ACCEPTED',
      reasonCode: null,
      evaluatedAt: '2026-12-14T10:00:00Z',
    },
  ];

  const rules: Rule[] = [
    {
      id: 'AMOUNT_BOUNDS',
      name: 'Amount bounds',
      enabled: true,
    },
  ];

  describe('validateTransaction', () => {
    it('POSTs a transaction and returns the validation result', async () => {
      mockFetch().mockResolvedValue(
        new Response(JSON.stringify(validationResult), {
          status: 200,
          headers: { 'Content-Type': 'application/json' },
        }),
      );

      const result = await validateTransaction(transaction);

      expect(result).toEqual(validationResult);
      expect(fetch).toHaveBeenCalledWith(
        `${apiBaseUrl}/api/validate`,
        expect.objectContaining({
          method: 'POST',
          headers: expect.objectContaining({
            Accept: 'application/json',
            'Content-Type': 'application/json',
          }),
          body: JSON.stringify(transaction),
        }),
      );
    });

    it('throws ApiError when the server responds unsuccessfully', async () => {
      mockFetch().mockResolvedValue(
        new Response('Bad request', { status: 400 }),
      );

      await expect(validateTransaction(transaction)).rejects.toMatchObject({
        name: 'ApiError',
        status: 400,
      });
    });

    it('throws ApiError when a network failure occurs', async () => {
      mockFetch().mockRejectedValue(new Error('Network unavailable'));

      await expect(validateTransaction(transaction)).rejects.toBeInstanceOf(
        ApiError,
      );

      await expect(
        validateTransaction(transaction),
      ).rejects.toMatchObject({ status: 0 });
    });
  });

  describe('getDecisions', () => {
    it('GETs and returns decision records', async () => {
      mockFetch().mockResolvedValue(
        new Response(JSON.stringify(decisions), {
          status: 200,
          headers: { 'Content-Type': 'application/json' },
        }),
      );

      const result = await getDecisions();

      expect(result).toEqual(decisions);
      expect(fetch).toHaveBeenCalledWith(
        `${apiBaseUrl}/api/decisions`,
        expect.objectContaining({
          headers: expect.objectContaining({
            Accept: 'application/json',
          }),
        }),
      );
    });

    it('throws ApiError when the server responds unsuccessfully', async () => {
      mockFetch().mockResolvedValue(
        new Response('Server error', { status: 500 }),
      );

      await expect(getDecisions()).rejects.toMatchObject({
        name: 'ApiError',
        status: 500,
      });
    });
  });

  describe('getRules', () => {
    it('GETs and returns validation rules', async () => {
      mockFetch().mockResolvedValue(
        new Response(JSON.stringify(rules), {
          status: 200,
          headers: { 'Content-Type': 'application/json' },
        }),
      );

      const result = await getRules();

      expect(result).toEqual(rules);
      expect(fetch).toHaveBeenCalledWith(
        `${apiBaseUrl}/api/rules`,
        expect.objectContaining({
          headers: expect.objectContaining({
            Accept: 'application/json',
          }),
        }),
      );
    });

    it('throws ApiError on a network failure', async () => {
      mockFetch().mockRejectedValue(new Error('Network unavailable'));

      await expect(getRules()).rejects.toBeInstanceOf(ApiError);
    });
  });

  describe('updateRule', () => {
    it('PUTs the enabled state and returns the updated rule', async () => {
      const updatedRule: Rule = {
        ...rules[0],
        enabled: false,
      };

      mockFetch().mockResolvedValue(
        new Response(JSON.stringify(updatedRule), {
          status: 200,
          headers: { 'Content-Type': 'application/json' },
        }),
      );

      const result = await updateRule('AMOUNT_BOUNDS', false);

      expect(result).toEqual(updatedRule);
      expect(fetch).toHaveBeenCalledWith(
        `${apiBaseUrl}/api/rules/AMOUNT_BOUNDS`,
        expect.objectContaining({
          method: 'PUT',
          headers: expect.objectContaining({
            Accept: 'application/json',
            'Content-Type': 'application/json',
          }),
          body: JSON.stringify({ enabled: false }),
        }),
      );
    });

    it('URL-encodes rule IDs', async () => {
      mockFetch().mockResolvedValue(
        new Response(JSON.stringify(rules[0]), {
          status: 200,
          headers: { 'Content-Type': 'application/json' },
        }),
      );

      await updateRule('RULE/ONE TWO', true);

      expect(fetch).toHaveBeenCalledWith(
        `${apiBaseUrl}/api/rules/RULE%2FONE%20TWO`,
        expect.any(Object),
      );
    });

    it('handles a 204 No Content response', async () => {
      mockFetch().mockResolvedValue(
        new Response(null, { status: 204 }),
      );

      const result = await updateRule('AMOUNT_BOUNDS', false);

      expect(result).toBeUndefined();
    });
  });

  describe('response handling', () => {
    it('handles an empty successful response', async () => {
      mockFetch().mockResolvedValue(
        new Response(null, { status: 200 }),
      );

      const result = await getDecisions();

      expect(result).toBeUndefined();
    });

    it('throws ApiError when the server returns invalid JSON', async () => {
      mockFetch().mockResolvedValue(
        new Response('not valid JSON', {
          status: 200,
          headers: { 'Content-Type': 'application/json' },
        }),
      );

      await expect(getDecisions()).rejects.toMatchObject({
        name: 'ApiError',
        status: 200,
      });
    });
  });
});