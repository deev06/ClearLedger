export function formatDate(isoDate?: string | null): string {
  if (!isoDate) return '—';
  try {
    const d = new Date(isoDate);
    if (isNaN(d.getTime())) return isoDate;
    return d.toISOString().split('T')[0];
  } catch {
    return isoDate;
  }
}

export function formatDateTime(isoInstant?: string | null): string {
  if (!isoInstant) return '—';
  try {
    const d = new Date(isoInstant);
    if (isNaN(d.getTime())) return isoInstant;
    return new Intl.DateTimeFormat('en-US', {
      month: 'short',
      day: 'numeric',
      hour: '2-digit',
      minute: '2-digit',
      second: '2-digit',
      hour12: false,
    }).format(d);
  } catch {
    return isoInstant;
  }
}

export function formatNumber(val?: number | string | null, decimals: number = 2): string {
  if (val === null || val === undefined || val === '') return '—';
  const num = typeof val === 'number' ? val : parseFloat(val);
  if (isNaN(num)) return String(val);
  return num.toLocaleString('en-US', {
    minimumFractionDigits: decimals,
    maximumFractionDigits: 6,
  });
}

export function formatPercent(rate?: number | null): string {
  if (rate === null || rate === undefined) return '—';
  return `${rate.toFixed(1)}%`;
}
