import { describe, it, expect } from 'vitest';
import { render, screen } from '@testing-library/react';
import App from './App';

/**
 * WORKED EXAMPLE TEST.
 *
 * This is the one fully-working test in the starter. It renders the composed App and
 * asserts the three panels are present. Use it as the template for the component tests
 * you write (render → query by role/label → assert). React Testing Library + Vitest are
 * already configured (see vite.config.ts + src/test/setup.ts).
 *
 * The Vitest 80% coverage threshold (vite.config.ts) will FAIL `npm test` until you add
 * real tests for the client and the three components. That failing gate is intentional
 * (OJL 6.b) — getting it green is part of the capstone.
 */
describe('App', () => {
  it('renders the console header and the three panels', () => {
    render(<App />);
    expect(
      screen.getByRole('heading', { name: 'Validation Console' }),
    ).toBeInTheDocument();
    expect(
      screen.getByRole('heading', { name: 'Submit Transaction' }),
    ).toBeInTheDocument();
    expect(
      screen.getByRole('heading', { name: 'Decisions' }),
    ).toBeInTheDocument();
    expect(
      screen.getByRole('heading', { name: 'Rules' }),
    ).toBeInTheDocument();
  });
});
