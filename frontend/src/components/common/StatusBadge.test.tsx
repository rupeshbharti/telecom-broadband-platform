import { describe, it, expect } from 'vitest';
import { render, screen } from '@testing-library/react';
import { StatusBadge } from './StatusBadge';

describe('StatusBadge', () => {
  it('renders custom label when provided', () => {
    render(<StatusBadge status="NEEDS_REVIEW" label="NEEDS REVIEW" />);
    expect(screen.getByText('NEEDS REVIEW')).toBeInTheDocument();
  });

  it('renders status text by default', () => {
    render(<StatusBadge status="ACTIVE" />);
    expect(screen.getByText('ACTIVE')).toBeInTheDocument();
  });
});
