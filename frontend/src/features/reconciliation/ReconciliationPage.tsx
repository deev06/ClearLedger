import React, { useEffect, useState } from 'react';
import { PageHeader } from '@/components/shared/PageHeader';
import { StatusBadge } from '@/components/shared/StatusBadge';
import { EmptyState } from '@/components/shared/EmptyState';
import { ErrorState } from '@/components/shared/ErrorState';
import { FieldDiff } from '@/components/shared/FieldDiff';
import { api } from '@/lib/api/client';
import {
  ImportBatchDto,
  ReconciliationResultDto,
  ReconciliationResultStatus,
  ReconciliationRunDto,
} from '@/lib/api/types';
import { formatDateTime, formatPercent } from '@/lib/format/formatters';
import {
  GitCompare,
  Play,
  Search,
  RefreshCw,
  ExternalLink,
  ChevronLeft,
  ChevronRight,
  X
} from 'lucide-react';

interface ReconciliationPageProps {
  onSelectException?: (exceptionId: string) => void;
}

export const ReconciliationPage: React.FC<ReconciliationPageProps> = ({ onSelectException }) => {
  const [runs, setRuns] = useState<ReconciliationRunDto[]>([]);
  const [loadingRuns, setLoadingRuns] = useState(true);
  const [selectedRun, setSelectedRun] = useState<ReconciliationRunDto | null>(null);

  // Results state
  const [results, setResults] = useState<ReconciliationResultDto[]>([]);
  const [loadingResults, setLoadingResults] = useState(false);
  const [statusFilter, setStatusFilter] = useState<ReconciliationResultStatus | ''>('');
  const [searchQuery, setSearchQuery] = useState('');
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(1);
  const [totalElements, setTotalElements] = useState(0);

  // New run dialog
  const [dialogOpen, setDialogOpen] = useState(false);
  const [cpBatches, setCpBatches] = useState<ImportBatchDto[]>([]);
  const [intBatches, setIntBatches] = useState<ImportBatchDto[]>([]);
  const [selectedCpBatchId, setSelectedCpBatchId] = useState('');
  const [selectedIntBatchId, setSelectedIntBatchId] = useState('');
  const [triggering, setTriggering] = useState(false);
  const [triggerError, setTriggerError] = useState<string | null>(null);

  const loadRuns = async () => {
    setLoadingRuns(true);
    try {
      const res = await api.getRuns(0, 50);
      setRuns(res.content);
      if (res.content.length > 0 && !selectedRun) {
        setSelectedRun(res.content[0]);
      }
    } catch (e) {
      console.error(e);
    } finally {
      setLoadingRuns(false);
    }
  };

  useEffect(() => {
    loadRuns();
  }, []);

  const loadResults = async (runId: string) => {
    setLoadingResults(true);
    try {
      const res = await api.getRunResults(
        runId,
        statusFilter || undefined,
        searchQuery || undefined,
        page,
        20
      );
      setResults(res.content);
      setTotalPages(res.totalPages);
      setTotalElements(res.totalElements);
    } catch (e) {
      console.error(e);
    } finally {
      setLoadingResults(false);
    }
  };

  useEffect(() => {
    if (selectedRun) {
      loadResults(selectedRun.id);
    }
  }, [selectedRun, statusFilter, searchQuery, page]);

  const openNewRunDialog = async () => {
    setDialogOpen(true);
    setTriggerError(null);
    try {
      const cpRes = await api.getBatches('COUNTERPARTY', 0, 100);
      const intRes = await api.getBatches('INTERNAL_LEDGER', 0, 100);
      setCpBatches(cpRes.content);
      setIntBatches(intRes.content);
      if (cpRes.content.length > 0) setSelectedCpBatchId(cpRes.content[0].id);
      if (intRes.content.length > 0) setSelectedIntBatchId(intRes.content[0].id);
    } catch (e) {
      console.error(e);
    }
  };

  const handleStartRun = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedCpBatchId || !selectedIntBatchId) return;

    setTriggering(true);
    setTriggerError(null);
    try {
      const newRun = await api.createReconciliationRun(selectedCpBatchId, selectedIntBatchId);
      setDialogOpen(false);
      setSelectedRun(newRun);
      loadRuns();
    } catch (err: any) {
      setTriggerError(err?.message || 'Failed to start reconciliation run.');
    } finally {
      setTriggering(false);
    }
  };

  return (
    <div className="space-y-8">
      <PageHeader
        title="Reconciliation Engine"
        description="Run deterministic comparisons between counterparty batches and internal ledger books."
        action={
          <button
            onClick={openNewRunDialog}
            className="inline-flex items-center gap-2 px-3.5 py-2 text-xs font-semibold rounded-md bg-sage-ink text-white hover:bg-sage-ink/90 transition-colors shadow-subtle"
          >
            <Play className="w-3.5 h-3.5 fill-current" />
            <span>New Reconciliation Run</span>
          </button>
        }
      />

      {/* Start Run Modal Dialog */}
      {dialogOpen && (
        <div className="fixed inset-0 bg-black/30 backdrop-blur-sm z-50 flex items-center justify-center p-4">
          <div className="bg-surface rounded-lg border border-border p-6 shadow-dialog max-w-lg w-full space-y-5 animate-in fade-in zoom-in-95 duration-150">
            <div className="flex items-center justify-between pb-3 border-b border-border">
              <div>
                <h3 className="text-base font-semibold text-foreground">Execute Reconciliation Run</h3>
                <p className="text-xs text-muted-foreground">Select one batch from each source to reconcile.</p>
              </div>
              <button
                onClick={() => setDialogOpen(false)}
                className="p-1 rounded text-muted-foreground hover:bg-surface-subtle"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            {triggerError && <ErrorState message={triggerError} />}

            <form onSubmit={handleStartRun} className="space-y-4">
              <div>
                <label className="block text-xs font-semibold uppercase tracking-wider text-muted-foreground mb-1.5">
                  Counterparty Batch (Source Statement)
                </label>
                {cpBatches.length > 0 ? (
                  <select
                    value={selectedCpBatchId}
                    onChange={(e) => setSelectedCpBatchId(e.target.value)}
                    className="w-full text-xs font-mono bg-surface border border-border rounded-md p-2.5 text-foreground focus:outline-none"
                  >
                    {cpBatches.map((b) => (
                      <option key={b.id} value={b.id}>
                        {b.originalFilename} ({b.acceptedRows} rows) — {formatDateTime(b.createdAt)}
                      </option>
                    ))}
                  </select>
                ) : (
                  <p className="text-xs text-status-warning bg-peach/40 p-2 rounded">
                    No counterparty batches found. Please import one first.
                  </p>
                )}
              </div>

              <div>
                <label className="block text-xs font-semibold uppercase tracking-wider text-muted-foreground mb-1.5">
                  Internal Ledger Batch
                </label>
                {intBatches.length > 0 ? (
                  <select
                    value={selectedIntBatchId}
                    onChange={(e) => setSelectedIntBatchId(e.target.value)}
                    className="w-full text-xs font-mono bg-surface border border-border rounded-md p-2.5 text-foreground focus:outline-none"
                  >
                    {intBatches.map((b) => (
                      <option key={b.id} value={b.id}>
                        {b.originalFilename} ({b.acceptedRows} rows) — {formatDateTime(b.createdAt)}
                      </option>
                    ))}
                  </select>
                ) : (
                  <p className="text-xs text-status-warning bg-peach/40 p-2 rounded">
                    No internal ledger batches found. Please import one first.
                  </p>
                )}
              </div>

              <div className="flex items-center justify-end gap-3 pt-3 border-t border-border">
                <button
                  type="button"
                  onClick={() => setDialogOpen(false)}
                  className="px-3 py-1.5 text-xs rounded border border-border hover:bg-surface-subtle text-muted-foreground"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={!selectedCpBatchId || !selectedIntBatchId || triggering}
                  className="inline-flex items-center gap-1.5 px-4 py-2 text-xs font-semibold rounded bg-sage-ink text-white hover:bg-sage-ink/90 disabled:opacity-50"
                >
                  {triggering ? (
                    <>
                      <RefreshCw className="w-3.5 h-3.5 animate-spin" />
                      <span>Reconciling...</span>
                    </>
                  ) : (
                    <>
                      <Play className="w-3.5 h-3.5 fill-current" />
                      <span>Run Comparison</span>
                    </>
                  )}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Runs Table Header */}
      <div className="bg-surface rounded-lg border border-border p-5 shadow-subtle">
        <div className="flex items-center justify-between mb-4 pb-2 border-b border-border">
          <div>
            <h2 className="text-base font-semibold text-foreground">Reconciliation Run History</h2>
            <p className="text-xs text-muted-foreground">Select a run below to inspect granular record results.</p>
          </div>
          <button
            onClick={loadRuns}
            className="p-1.5 rounded-md border border-border hover:bg-surface-subtle text-muted-foreground"
          >
            <RefreshCw className="w-3.5 h-3.5" />
          </button>
        </div>

        {loadingRuns ? (
          <div className="py-8 text-center text-xs text-muted-foreground animate-pulse">Loading runs...</div>
        ) : runs.length === 0 ? (
          <EmptyState
            title="No reconciliation runs yet"
            description="Import batches and click 'New Reconciliation Run' to trigger your first comparison."
            icon={<GitCompare className="w-6 h-6 text-muted-foreground" />}
          />
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs border-collapse">
              <thead>
                <tr className="border-b border-border text-muted-foreground font-mono uppercase tracking-wider">
                  <th className="py-2.5 px-3">Run ID</th>
                  <th className="py-2.5 px-3">Started</th>
                  <th className="py-2.5 px-3 tabular-nums">Total</th>
                  <th className="py-2.5 px-3 tabular-nums">Matched</th>
                  <th className="py-2.5 px-3 tabular-nums">Mismatches</th>
                  <th className="py-2.5 px-3 tabular-nums">Missing Int</th>
                  <th className="py-2.5 px-3 tabular-nums">Missing CP</th>
                  <th className="py-2.5 px-3 tabular-nums">Duplicates</th>
                  <th className="py-2.5 px-3 tabular-nums">Match Rate</th>
                  <th className="py-2.5 px-3">Status</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-border/60">
                {runs.map((r) => {
                  const isSelected = selectedRun?.id === r.id;
                  return (
                    <tr
                      key={r.id}
                      onClick={() => {
                        setSelectedRun(r);
                        setPage(0);
                      }}
                      className={`cursor-pointer transition-colors font-mono ${
                        isSelected
                          ? 'bg-sage/40 hover:bg-sage/50 font-semibold'
                          : 'hover:bg-surface-subtle/50'
                      }`}
                    >
                      <td className="py-2.5 px-3 text-foreground flex items-center gap-1.5">
                        {isSelected && <span className="w-1.5 h-1.5 rounded-full bg-sage-ink" />}
                        <span>{r.id.substring(0, 8)}...</span>
                      </td>
                      <td className="py-2.5 px-3 text-muted-foreground font-sans">{formatDateTime(r.startedAt)}</td>
                      <td className="py-2.5 px-3 tabular-nums">{r.totalRecords}</td>
                      <td className="py-2.5 px-3 tabular-nums text-sage-ink font-semibold">{r.matchedCount}</td>
                      <td className="py-2.5 px-3 tabular-nums text-peach-ink font-semibold">{r.mismatchCount}</td>
                      <td className="py-2.5 px-3 tabular-nums text-powder-ink">{r.missingInternalCount}</td>
                      <td className="py-2.5 px-3 tabular-nums text-lavender-ink">{r.missingCounterpartyCount}</td>
                      <td className="py-2.5 px-3 tabular-nums text-status-danger">{r.duplicateCount}</td>
                      <td className="py-2.5 px-3 tabular-nums font-semibold">{formatPercent(r.matchRate)}</td>
                      <td className="py-2.5 px-3">
                        <StatusBadge status={r.status} />
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {/* Selected Run Results Table */}
      {selectedRun && (
        <div className="bg-surface rounded-lg border border-border p-6 shadow-subtle space-y-5">
          <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 pb-4 border-b border-border">
            <div>
              <div className="flex items-center gap-2">
                <h3 className="text-base font-semibold text-foreground">
                  Results for Run <span className="font-mono text-sm">{selectedRun.id.substring(0, 8)}...</span>
                </h3>
                <StatusBadge status={selectedRun.status} />
              </div>
              <p className="text-xs text-muted-foreground mt-0.5">
                {totalElements} records evaluated • {selectedRun.matchedCount} matched ({formatPercent(selectedRun.matchRate)})
              </p>
            </div>

            {/* Filter and Search Bar */}
            <div className="flex flex-wrap items-center gap-2.5">
              <div className="relative">
                <Search className="w-3.5 h-3.5 absolute left-2.5 top-2.5 text-muted-foreground" />
                <input
                  type="text"
                  placeholder="Search trade ref..."
                  value={searchQuery}
                  onChange={(e) => {
                    setSearchQuery(e.target.value);
                    setPage(0);
                  }}
                  className="pl-8 pr-3 py-1.5 text-xs bg-surface border border-border rounded-md text-foreground placeholder:text-muted-foreground/70 focus:outline-none w-44"
                />
              </div>

              <select
                value={statusFilter}
                onChange={(e) => {
                  setStatusFilter(e.target.value as ReconciliationResultStatus | '');
                  setPage(0);
                }}
                className="text-xs bg-surface border border-border rounded-md px-2.5 py-1.5 text-foreground focus:outline-none"
              >
                <option value="">All Statuses</option>
                <option value="MATCHED">Matched</option>
                <option value="MISMATCH">Mismatch</option>
                <option value="MISSING_INTERNAL">Missing Internal</option>
                <option value="MISSING_COUNTERPARTY">Missing Counterparty</option>
                <option value="DUPLICATE">Duplicate</option>
              </select>
            </div>
          </div>

          {loadingResults ? (
            <div className="py-12 text-center text-xs text-muted-foreground animate-pulse">
              Loading reconciliation results...
            </div>
          ) : results.length === 0 ? (
            <EmptyState
              title="No results found"
              description="No trade records match the current filter criteria for this run."
              icon={<Search className="w-6 h-6 text-muted-foreground" />}
            />
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-left text-xs border-collapse">
                <thead>
                  <tr className="border-b border-border text-muted-foreground font-mono uppercase tracking-wider">
                    <th className="py-2.5 px-3">Trade Ref</th>
                    <th className="py-2.5 px-3">Status</th>
                    <th className="py-2.5 px-3">Field Differences / Reason</th>
                    <th className="py-2.5 px-3">Counterparty Side</th>
                    <th className="py-2.5 px-3">Internal Ledger Side</th>
                    <th className="py-2.5 px-3 text-right">Exception Case</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-border/60">
                  {results.map((res) => (
                    <tr key={res.id} className="hover:bg-surface-subtle/50 transition-colors font-mono">
                      <td className="py-3 px-3 font-semibold text-foreground">{res.tradeRef}</td>
                      <td className="py-3 px-3">
                        <StatusBadge status={res.status} />
                      </td>
                      <td className="py-3 px-3 min-w-[220px]">
                        {res.status === 'MATCHED' ? (
                          <span className="text-xs text-sage-ink font-sans flex items-center gap-1">
                            <span className="w-1.5 h-1.5 rounded-full bg-status-success" />
                            <span>All fields agree</span>
                          </span>
                        ) : (
                          <FieldDiff diffs={res.mismatchFields} />
                        )}
                      </td>
                      <td className="py-3 px-3 text-muted-foreground font-sans">
                        {res.counterpartyTrade ? (
                          <div className="text-[11px] space-y-0.5">
                            <div className="font-medium text-foreground">
                              {res.counterpartyTrade.instrument} ({res.counterpartyTrade.side})
                            </div>
                            <div>
                              Qty: {res.counterpartyTrade.quantity} @ {res.counterpartyTrade.price} {res.counterpartyTrade.currency}
                            </div>
                            <div className="text-[10px] text-muted-foreground">
                              Settles: {res.counterpartyTrade.settlementDate}
                            </div>
                          </div>
                        ) : (
                          <span className="text-status-danger italic text-[11px]">Missing row</span>
                        )}
                      </td>
                      <td className="py-3 px-3 text-muted-foreground font-sans">
                        {res.internalTrade ? (
                          <div className="text-[11px] space-y-0.5">
                            <div className="font-medium text-foreground">
                              {res.internalTrade.instrument} ({res.internalTrade.side})
                            </div>
                            <div>
                              Qty: {res.internalTrade.quantity} @ {res.internalTrade.price} {res.internalTrade.currency}
                            </div>
                            <div className="text-[10px] text-muted-foreground">
                              Settles: {res.internalTrade.settlementDate}
                            </div>
                          </div>
                        ) : (
                          <span className="text-status-danger italic text-[11px]">Missing row</span>
                        )}
                      </td>
                      <td className="py-3 px-3 text-right">
                        {res.linkedExceptionId && onSelectException ? (
                          <button
                            onClick={() => onSelectException(res.linkedExceptionId!)}
                            className="inline-flex items-center gap-1 text-[11px] font-sans font-semibold text-sage-ink hover:underline"
                          >
                            <span>Manage</span>
                            <ExternalLink className="w-3 h-3" />
                          </button>
                        ) : (
                          <span className="text-muted-foreground text-[11px]">—</span>
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>

              {/* Pagination Bar */}
              {totalPages > 1 && (
                <div className="flex items-center justify-between pt-4 mt-2 border-t border-border text-xs text-muted-foreground">
                  <div>
                    Page {page + 1} of {totalPages} ({totalElements} items)
                  </div>
                  <div className="flex items-center gap-2">
                    <button
                      onClick={() => setPage((p) => Math.max(0, p - 1))}
                      disabled={page === 0}
                      className="p-1 rounded border border-border disabled:opacity-30 hover:bg-surface-subtle"
                    >
                      <ChevronLeft className="w-4 h-4" />
                    </button>
                    <button
                      onClick={() => setPage((p) => Math.min(totalPages - 1, p + 1))}
                      disabled={page >= totalPages - 1}
                      className="p-1 rounded border border-border disabled:opacity-30 hover:bg-surface-subtle"
                    >
                      <ChevronRight className="w-4 h-4" />
                    </button>
                  </div>
                </div>
              )}
            </div>
          )}
        </div>
      )}
    </div>
  );
};
