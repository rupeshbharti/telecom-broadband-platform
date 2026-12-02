import { describe, it, expect } from 'vitest';
import { formatDataMb, formatINR } from './format';

describe('format utilities', () => {
  it('formats INR currency using Indian numbering', () => {
    expect(formatINR(1199)).toContain('1,199');
    expect(formatINR(449.5)).toContain('449.5');
  });

  it('formats data usage in MB or GB', () => {
    expect(formatDataMb(512)).toBe('512 MB');
    expect(formatDataMb(2048)).toBe('2.00 GB');
  });
});
