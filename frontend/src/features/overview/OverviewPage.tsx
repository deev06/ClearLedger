import React, { useEffect, useState } from 'react';
import { PageHeader } from '@/components/shared/PageHeader';
import { KpiCard } from '@/components/shared/KpiCard';
import { StatusBadge } from '@/components/shared/StatusBadge';
import { EmptyState } from '@/components/shared/EmptyState';
import { ErrorState } from '@/components/shared/ErrorState';
import { api } from '@/lib/api/client';
import { DashboardSummaryDto } from '@/lib/api/types';
import { formatDateTime, formatPercent } from '@/lib/format/formatters';
import {
  FileText,
  CheckCircle2,
  AlertOctagon,
  ArrowRight,
  RefreshCw,
  GitCompare,
  UploadCloud
} from 'lucide-react';
import { BarChart, Bar, XAxis, YAxis, Tooltip, ResponsiveContainer, Cell } from 'recharts';

interface OverviewPageProps {
  onNavigate: (tab: 'reconciliation' | 'exceptions' | 'imports') => void;
}

export const OverviewPage: React.FC<OverviewPageProps> = ({ onNavigate }) => {
  const [data, setData] = useState<DashboardSummaryDto | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const loadData = async () => {
    setLoading(true);
    setError(null);
    try {
      const summary = await api.getDashboardSummary();
      setData(summary);
    } catch (err: any) {
      setError(err?.message || 'Failed to load dashboard summary.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, []);

  if (loading) {
    return (
      <div>
        <PageHeader
          title="Operations Overview"
          description="Real-time trade reconciliation status and exception metrics calculated from persisted records."
        />
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4 animate-pulse">
          {[1, 2, 3, 4].map((i) => (
            <div key={i} className="h-28 bg-surface-subtle border border-border rounded-lg" />
          ))}
        </div>
      </div>
    );
  }

  if (error) {
    return (
      <div>
        <PageHeader
          title="Operations Overview"
          description="Real-time trade reconciliation status and exception metrics calculated from persisted records."
        />
        <ErrorState message={error} onRetry={loadData} />
      </div>
    );
  }

  const hasRuns = data && data.totalRuns > 0;
  const hasBatches = data && data.totalBatches > 0;

  // Chart data from latest run
  const chartData = data?.latestRun
    ? [
        { name: 'Matched', count: data.latestRun.matchedCount, color: '#2D6A4F' },
        { name: 'Mismatches', count: data.latestRun.mismatchCount, color: '#8A5A14' },
        { name: 'Missing Internal', count: data.latestRun.missingInternalCount, color: '#1D638B' },
        { name: 'Missing CP', count: data.latestRun.missingCounterpartyCount, color: '#4E3A6B' },
        { name: 'Duplicate', count: data.latestRun.duplicateCount, color: '#A23B3B' },
      ]
    : [];

  return (
    <div className="space-y-8">
      <PageHeader
        title="Operations Overview"
        description="Deterministic trade reconciliation across internal books and counterparty trade statements."
        action={
          <div className="flex items-center gap-2">
            <button
              onClick={loadData}
              className="p-2 rounded-md border border-border bg-surface hover:bg-surface-subtle text-muted-foreground hover:text-foreground transition-colors shadow-subtle"
              title="Refresh metrics"
            >
              <RefreshCw className="w-4 h-4" />
            </button>
            <button
              onClick={() => onNavigate('imports')}
              className="inline-flex items-center gap-2 px-3.5 py-2 text-xs font-semibold rounded-md bg-sage-ink text-white hover:bg-sage-ink/90 transition-colors shadow-subtle"
            >
              <UploadCloud className="w-3.5 h-3.5" />
              <span>Import CSV</span>
            </button>
          </div>
        }
      />

      {/* Primary KPI Row */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <KpiCard
          label="Total Records Processed"
          value={data?.totalRecordsReconciled ?? 0}
          subtext={`${data?.totalBatches ?? 0} imported batches`}
          accent="neutral"
          icon={<FileText className="w-4 h-4 text-muted-foreground" />}
        />
        <KpiCard
          label="Matched Records"
          value={data?.totalMatchedRecords ?? 0}
          subtext={
            data?.latestMatchRate !== null && data?.latestMatchRate !== undefined
              ? `${formatPercent(data.latestMatchRate)} match rate (latest run)`
              : 'Awaiting initial run'
          }
          accent="sage"
          icon={<CheckCircle2 className="w-4 h-4 text-sage-ink" />}
        />
        <KpiCard
          label="Open Exceptions"
          value={data?.openExceptionsCount ?? 0}
          subtext={`${data?.resolvedExceptionsCount ?? 0} resolved cases`}
          accent={data && data.openExceptionsCount > 0 ? 'peach' : 'neutral'}
          icon={<AlertOctagon className="w-4 h-4 text-peach-ink" />}
        />
        <KpiCard
          label="Total Reconciliation Runs"
          value={data?.totalRuns ?? 0}
          subtext={data?.latestRun ? `Last: ${formatDateTime(data.latestRun.startedAt)}` : 'No runs executed'}
          accent="powder"
          icon={<GitCompare className="w-4 h-4 text-powder-ink" />}
        />
      </div>

      {/* Main Content Area */}
      {!hasBatches ? (
        <EmptyState
          title="No trade files imported yet"
          description="ClearLedger operates strictly on persisted database records. Upload the synthetic counterparty and internal ledger CSV files to begin."
          icon={<UploadCloud className="w-6 h-6 text-muted-foreground" />}
          action={
            <button
              onClick={() => onNavigate('imports')}
              className="inline-flex items-center gap-2 px-4 py-2 text-xs font-semibold rounded-md bg-sage-ink text-white hover:bg-sage-ink/90 transition-colors"
            >
              <span>Go to Imports</span>
              <ArrowRight className="w-3.5 h-3.5" />
            </button>
          }
        />
      ) : (
        <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
          {/* Recent Runs Table */}
          <div className="lg:col-span-2 bg-surface rounded-lg border border-border p-5 shadow-subtle">
            <div className="flex items-center justify-between mb-4 pb-2 border-b border-border">
              <div>
                <h2 className="text-base font-semibold text-foreground">Recent Reconciliation Runs</h2>
                <p className="text-xs text-muted-foreground">Deterministic run executions and their match rates</p>
              </div>
              <button
                onClick={() => onNavigate('reconciliation')}
                className="text-xs font-medium text-sage-ink hover:underline flex items-center gap-1"
              >
                <span>View all</span>
                <ArrowRight className="w-3 h-3" />
              </button>
            </div>

            {hasRuns && data.recentRuns.length > 0 ? (
              <div className="overflow-x-auto">
                <table className="w-full text-left text-xs border-collapse">
                  <thead>
                    <tr className="border-b border-border text-muted-foreground uppercase font-mono tracking-wider">
                      <th className="py-2.5 px-3">Run ID</th>
                      <th className="py-2.5 px-3">Started</th>
                      <th className="py-2.5 px-3 tabular-nums">Records</th>
                      <th className="py-2.5 px-3 tabular-nums">Matched</th>
                      <th className="py-2.5 px-3 tabular-nums">Exceptions</th>
                      <th className="py-2.5 px-3 tabular-nums">Rate</th>
                      <th className="py-2.5 px-3">Status</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-border/60">
                    {data.recentRuns.map((r) => (
                      <tr key={r.id} className="hover:bg-surface-subtle/50 transition-colors font-mono">
                        <td className="py-2.5 px-3 font-semibold text-foreground">
                          {r.id.substring(0, 8)}...
                        </td>
                        <td className="py-2.5 px-3 text-muted-foreground font-sans">
                          {formatDateTime(r.startedAt)}
                        </td>
                        <td className="py-2.5 px-3 tabular-nums">{r.totalRecords}</td>
                        <td className="py-2.5 px-3 tabular-nums text-sage-ink font-semibold">{r.matchedCount}</td>
                        <td className="py-2.5 px-3 tabular-nums text-peach-ink font-semibold">{r.exceptionCount}</td>
                        <td className="py-2.5 px-3 tabular-nums font-semibold">
                          {formatPercent(r.matchRate)}
                        </td>
                        <td className="py-2.5 px-3">
                          <StatusBadge status={r.status} />
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            ) : (
              <div className="py-8 text-center text-muted-foreground text-xs font-sans">
                Batches are imported. Execute a reconciliation run to view result summaries.
                <div className="mt-3">
                  <button
                    onClick={() => onNavigate('reconciliation')}
                    className="inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-semibold rounded bg-surface border border-border hover:bg-surface-subtle transition-colors"
                  >
                    <GitCompare className="w-3.5 h-3.5 text-sage-ink" />
                    <span>Start Reconciliation</span>
                  </button>
                </div>
              </div>
            )}
          </div>

          {/* Real Data Distribution Chart */}
          <div className="bg-surface rounded-lg border border-border p-5 shadow-subtle flex flex-col justify-between">
            <div>
              <div className="mb-4 pb-2 border-b border-border">
                <h2 className="text-base font-semibold text-foreground">Discrepancy Breakdown</h2>
                <p className="text-xs text-muted-foreground">Category distribution for latest run</p>
              </div>

              {chartData.length > 0 ? (
                <div className="h-56 w-full pt-2">
                  <ResponsiveContainer width="100%" height="100%">
                    <BarChart data={chartData} margin={{ top: 10, right: 10, left: -25, bottom: 25 }}>
                      <XAxis
                        dataKey="name"
                        fontSize={10}
                        tickLine={false}
                        axisLine={{ stroke: '#E2E4DC' }}
                        angle={-20}
                        textAnchor="end"
                      />
                      <YAxis
                        fontSize={10}
                        tickLine={false}
                        axisLine={{ stroke: '#E2E4DC' }}
                        allowDecimals={false}
                      />
                      <Tooltip
                        contentStyle={{
                          backgroundColor: '#FFFFFF',
                          borderColor: '#E2E4DC',
                          fontSize: '11px',
                          borderRadius: '6px',
                        }}
                      />
                      <Bar dataKey="count" radius={[4, 4, 0, 0]}>
                        {chartData.map((entry, index) => (
                          <Cell key={`cell-${index}`} fill={entry.color} />
                        ))}
                      </Bar>
                    </BarChart>
                  </ResponsiveContainer>
                </div>
              ) : (
                <div className="py-12 text-center text-xs text-muted-foreground">
                  Run reconciliation to view category discrepancies.
                </div>
              )}
            </div>

            <div className="pt-4 border-t border-border mt-4">
              <button
                onClick={() => onNavigate('exceptions')}
                className="w-full py-2 text-xs font-semibold text-center rounded border border-border bg-surface-subtle hover:bg-surface-muted text-foreground transition-colors flex items-center justify-center gap-1.5"
              >
                <span>View Exception Management Queue</span>
                <ArrowRight className="w-3.5 h-3.5" />
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
