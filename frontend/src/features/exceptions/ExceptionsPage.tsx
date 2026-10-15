import React, { useEffect, useState } from 'react';
import { PageHeader } from '@/components/shared/PageHeader';
import { StatusBadge } from '@/components/shared/StatusBadge';
import { EmptyState } from '@/components/shared/EmptyState';
import { ErrorState } from '@/components/shared/ErrorState';
import { FieldDiff } from '@/components/shared/FieldDiff';
import { api } from '@/lib/api/client';
import {
  ExceptionCaseDto,
  ExceptionStatus,
  ExceptionType,
} from '@/lib/api/types';
import { formatDateTime } from '@/lib/format/formatters';
import {
  Search,
  RefreshCw,
  X,
  History,
  CheckCircle2,
  ChevronLeft,
  ChevronRight,
  ShieldCheck,
  User
} from 'lucide-react';

interface ExceptionsPageProps {
  initialExceptionId?: string | null;
  onClearInitialException?: () => void;
}

export const ExceptionsPage: React.FC<ExceptionsPageProps> = ({
  initialExceptionId,
  onClearInitialException,
}) => {
  const [exceptions, setExceptions] = useState<ExceptionCaseDto[]>([]);
  const [loading, setLoading] = useState(true);
  const [statusFilter, setStatusFilter] = useState<ExceptionStatus | ''>('OPEN');
  const [typeFilter, setTypeFilter] = useState<ExceptionType | ''>('');
  const [searchQuery, setSearchQuery] = useState('');
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(1);
  const [totalElements, setTotalElements] = useState(0);

  // Selected Exception Detail & Workflow Drawer/Modal
  const [selectedCase, setSelectedCase] = useState<ExceptionCaseDto | null>(null);
  const [targetStatus, setTargetStatus] = useState<ExceptionStatus>('IN_REVIEW');
  const [resolutionNote, setResolutionNote] = useState('');
  const [assignedTo, setAssignedTo] = useState('analyst_ops');
  const [transitioning, setTransitioning] = useState(false);
  const [transitionError, setTransitionError] = useState<string | null>(null);

  const loadExceptions = async () => {
    setLoading(true);
    try {
      const res = await api.getExceptions(
        statusFilter || undefined,
        typeFilter || undefined,
        undefined,
        searchQuery || undefined,
        page,
        20
      );
      setExceptions(res.content);
      setTotalPages(res.totalPages);
      setTotalElements(res.totalElements);
    } catch (e) {
      console.error(e);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadExceptions();
  }, [statusFilter, typeFilter, searchQuery, page]);

  const openExceptionDetail = async (id: string) => {
    setTransitionError(null);
    try {
      const details = await api.getException(id);
      setSelectedCase(details);
      setResolutionNote(details.resolutionNote || '');
      // Determine default next status
      if (details.status === 'OPEN') setTargetStatus('IN_REVIEW');
      else if (details.status === 'IN_REVIEW') setTargetStatus('RESOLVED');
      else if (details.status === 'RESOLVED') setTargetStatus('REOPENED');
      else if (details.status === 'REOPENED') setTargetStatus('RESOLVED');
    } catch (e) {
      console.error(e);
    }
  };

  useEffect(() => {
    if (initialExceptionId) {
      openExceptionDetail(initialExceptionId);
      if (onClearInitialException) onClearInitialException();
    }
  }, [initialExceptionId]);

  const handleStatusTransition = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedCase) return;

    if (targetStatus === 'RESOLVED' && resolutionNote.trim().length < 5) {
      setTransitionError('Resolution requires an explanation note of at least 5 characters.');
      return;
    }

    setTransitioning(true);
    setTransitionError(null);

    try {
      const updated = await api.updateExceptionStatus(
        selectedCase.id,
        targetStatus,
        resolutionNote.trim(),
        assignedTo.trim()
      );
      setSelectedCase(updated);
      loadExceptions();
    } catch (err: any) {
      setTransitionError(err?.message || 'Failed to update exception status.');
    } finally {
      setTransitioning(false);
    }
  };

  return (
    <div className="space-y-8">
      <PageHeader
        title="Exception Management"
        description="Review discrepancy cases, apply state lifecycle transitions, and record append-only operational audit trails."
      />

      {/* Filter and Search Bar */}
      <div className="bg-surface rounded-lg border border-border p-4 shadow-subtle flex flex-wrap items-center justify-between gap-3">
        <div className="flex flex-wrap items-center gap-3">
          <div className="relative">
            <Search className="w-3.5 h-3.5 absolute left-2.5 top-2.5 text-muted-foreground" />
            <input
              type="text"
              placeholder="Filter by trade ref..."
              value={searchQuery}
              onChange={(e) => {
                setSearchQuery(e.target.value);
                setPage(0);
              }}
              className="pl-8 pr-3 py-1.5 text-xs bg-surface border border-border rounded-md text-foreground placeholder:text-muted-foreground/70 focus:outline-none w-48"
            />
          </div>

          <select
            value={statusFilter}
            onChange={(e) => {
              setStatusFilter(e.target.value as ExceptionStatus | '');
              setPage(0);
            }}
            className="text-xs bg-surface border border-border rounded-md px-2.5 py-1.5 text-foreground focus:outline-none"
          >
            <option value="">All Statuses</option>
            <option value="OPEN">Open</option>
            <option value="IN_REVIEW">In Review</option>
            <option value="RESOLVED">Resolved</option>
            <option value="REOPENED">Reopened</option>
          </select>

          <select
            value={typeFilter}
            onChange={(e) => {
              setTypeFilter(e.target.value as ExceptionType | '');
              setPage(0);
            }}
            className="text-xs bg-surface border border-border rounded-md px-2.5 py-1.5 text-foreground focus:outline-none"
          >
            <option value="">All Exception Types</option>
            <option value="PRICE_MISMATCH">Price Mismatch</option>
            <option value="QUANTITY_MISMATCH">Quantity Mismatch</option>
            <option value="DATE_MISMATCH">Date Mismatch</option>
            <option value="MISSING_INTERNAL">Missing Internal</option>
            <option value="MISSING_COUNTERPARTY">Missing Counterparty</option>
            <option value="DUPLICATE_RECORD">Duplicate Record</option>
          </select>
        </div>

        <button
          onClick={loadExceptions}
          className="p-1.5 rounded-md border border-border hover:bg-surface-subtle text-muted-foreground"
          title="Refresh queue"
        >
          <RefreshCw className="w-3.5 h-3.5" />
        </button>
      </div>

      {/* Exceptions Queue Table */}
      <div className="bg-surface rounded-lg border border-border p-6 shadow-subtle">
        {loading ? (
          <div className="py-12 text-center text-xs text-muted-foreground animate-pulse">
            Loading exceptions...
          </div>
        ) : exceptions.length === 0 ? (
          <EmptyState
            title="No exception cases match"
            description="All trade records under current filter criteria are clear or have been resolved."
            icon={<CheckCircle2 className="w-6 h-6 text-sage-ink" />}
          />
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs border-collapse">
              <thead>
                <tr className="border-b border-border text-muted-foreground font-mono uppercase tracking-wider">
                  <th className="py-2.5 px-3">Trade Ref</th>
                  <th className="py-2.5 px-3">Discrepancy Type</th>
                  <th className="py-2.5 px-3">Severity</th>
                  <th className="py-2.5 px-3">Status</th>
                  <th className="py-2.5 px-3">Created</th>
                  <th className="py-2.5 px-3">Resolution Summary</th>
                  <th className="py-2.5 px-3 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-border/60">
                {exceptions.map((ex) => (
                  <tr key={ex.id} className="hover:bg-surface-subtle/50 transition-colors font-mono">
                    <td className="py-3 px-3 font-semibold text-foreground">{ex.tradeRef}</td>
                    <td className="py-3 px-3">
                      <span className="font-sans font-medium text-foreground">{ex.type.replace(/_/g, ' ')}</span>
                    </td>
                    <td className="py-3 px-3">
                      <StatusBadge status={ex.severity} size="sm" />
                    </td>
                    <td className="py-3 px-3">
                      <StatusBadge status={ex.status} size="sm" />
                    </td>
                    <td className="py-3 px-3 text-muted-foreground font-sans">{formatDateTime(ex.createdAt)}</td>
                    <td className="py-3 px-3 text-muted-foreground font-sans truncate max-w-xs">
                      {ex.resolutionNote || '—'}
                    </td>
                    <td className="py-3 px-3 text-right">
                      <button
                        onClick={() => openExceptionDetail(ex.id)}
                        className="px-2.5 py-1 text-xs font-semibold rounded bg-surface border border-border hover:bg-surface-subtle text-sage-ink font-sans transition-colors"
                      >
                        Inspect & Resolve
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>

            {/* Pagination Bar */}
            {totalPages > 1 && (
              <div className="flex items-center justify-between pt-4 mt-2 border-t border-border text-xs text-muted-foreground">
                <div>
                  Page {page + 1} of {totalPages} ({totalElements} cases)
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

      {/* Exception Detail & State Lifecycle Drawer Modal */}
      {selectedCase && (
        <div className="fixed inset-0 bg-black/30 backdrop-blur-sm z-50 flex items-center justify-center p-4">
          <div className="bg-surface rounded-lg border border-border p-6 shadow-dialog max-w-2xl w-full max-h-[90vh] overflow-y-auto space-y-6 animate-in fade-in zoom-in-95 duration-150">
            {/* Modal Header */}
            <div className="flex items-center justify-between pb-4 border-b border-border">
              <div>
                <div className="flex items-center gap-2">
                  <span className="font-mono text-base font-bold text-foreground">
                    Case: {selectedCase.tradeRef}
                  </span>
                  <StatusBadge status={selectedCase.status} />
                  <StatusBadge status={selectedCase.severity} />
                </div>
                <p className="text-xs text-muted-foreground mt-0.5">
                  Type: {selectedCase.type.replace(/_/g, ' ')} • Case ID: {selectedCase.id}
                </p>
              </div>
              <button
                onClick={() => setSelectedCase(null)}
                className="p-1 rounded text-muted-foreground hover:bg-surface-subtle"
              >
                <X className="w-5 h-5" />
              </button>
            </div>

            {/* Field Discrepancy Breakdown */}
            {selectedCase.result && selectedCase.result.mismatchFields.length > 0 && (
              <div className="bg-surface-subtle rounded-md p-4 border border-border space-y-2">
                <span className="text-xs font-semibold uppercase tracking-wider text-muted-foreground block">
                  Discrepancy Details
                </span>
                <FieldDiff diffs={selectedCase.result.mismatchFields} />
              </div>
            )}

            {/* State Transition Form */}
            <form onSubmit={handleStatusTransition} className="bg-surface rounded-md border border-border p-4 space-y-4">
              <div className="flex items-center gap-2 text-xs font-semibold text-foreground uppercase tracking-wider">
                <ShieldCheck className="w-4 h-4 text-sage-ink" />
                <span>Lifecycle State Transition</span>
              </div>

              {transitionError && <ErrorState message={transitionError} />}

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                <div>
                  <label className="block text-xs text-muted-foreground mb-1">Target Status</label>
                  <select
                    value={targetStatus}
                    onChange={(e) => setTargetStatus(e.target.value as ExceptionStatus)}
                    className="w-full text-xs font-mono bg-surface border border-border rounded p-2 text-foreground focus:outline-none"
                  >
                    {selectedCase.status === 'OPEN' && (
                      <>
                        <option value="IN_REVIEW">IN_REVIEW (Move to Investigation)</option>
                        <option value="RESOLVED">RESOLVED (Resolve Case)</option>
                      </>
                    )}
                    {selectedCase.status === 'IN_REVIEW' && (
                      <>
                        <option value="RESOLVED">RESOLVED (Resolve Case)</option>
                        <option value="OPEN">OPEN (Return to Open)</option>
                      </>
                    )}
                    {selectedCase.status === 'RESOLVED' && (
                      <option value="REOPENED">REOPENED (Reopen for Review)</option>
                    )}
                    {selectedCase.status === 'REOPENED' && (
                      <>
                        <option value="IN_REVIEW">IN_REVIEW (Move to Investigation)</option>
                        <option value="RESOLVED">RESOLVED (Resolve Case)</option>
                      </>
                    )}
                  </select>
                </div>

                <div>
                  <label className="block text-xs text-muted-foreground mb-1">Assigned Analyst</label>
                  <input
                    type="text"
                    value={assignedTo}
                    onChange={(e) => setAssignedTo(e.target.value)}
                    className="w-full text-xs bg-surface border border-border rounded p-2 text-foreground focus:outline-none"
                  />
                </div>
              </div>

              <div>
                <label className="block text-xs text-muted-foreground mb-1">
                  Resolution / Investigation Note {targetStatus === 'RESOLVED' && <span className="text-status-danger">* (required, min 5 chars)</span>}
                </label>
                <textarea
                  rows={2}
                  value={resolutionNote}
                  onChange={(e) => setResolutionNote(e.target.value)}
                  placeholder="Provide audit justification or resolution confirmation details..."
                  className="w-full text-xs bg-surface border border-border rounded p-2 text-foreground focus:outline-none"
                />
              </div>

              <div className="flex justify-end">
                <button
                  type="submit"
                  disabled={transitioning}
                  className="px-4 py-2 text-xs font-semibold rounded bg-sage-ink text-white hover:bg-sage-ink/90 disabled:opacity-50 transition-colors flex items-center gap-1.5"
                >
                  {transitioning ? (
                    <>
                      <RefreshCw className="w-3 h-3 animate-spin" />
                      <span>Updating...</span>
                    </>
                  ) : (
                    <>
                      <CheckCircle2 className="w-3.5 h-3.5" />
                      <span>Apply Transition</span>
                    </>
                  )}
                </button>
              </div>
            </form>

            {/* Chronological Append-Only Audit Trail */}
            <div className="space-y-3 pt-2">
              <div className="flex items-center gap-2 pb-2 border-b border-border">
                <History className="w-4 h-4 text-muted-foreground" />
                <h4 className="text-xs font-semibold uppercase tracking-wider text-muted-foreground">
                  Append-Only Audit History
                </h4>
              </div>

              {selectedCase.auditEvents && selectedCase.auditEvents.length > 0 ? (
                <div className="relative pl-6 space-y-4 before:content-[''] before:absolute before:left-2.5 before:top-2 before:bottom-2 before:w-0.5 before:bg-border">
                  {selectedCase.auditEvents.map((evt) => (
                    <div key={evt.id} className="relative text-xs space-y-0.5">
                      <div className="absolute -left-6 top-1 w-2.5 h-2.5 rounded-full bg-sage-ink border-2 border-surface" />
                      <div className="flex items-center justify-between font-mono">
                        <span className="font-semibold text-foreground">
                          {evt.fromStatus ? `${evt.fromStatus} → ${evt.toStatus}` : `INITIATED (${evt.toStatus})`}
                        </span>
                        <span className="text-[10px] text-muted-foreground">
                          {formatDateTime(evt.createdAt)}
                        </span>
                      </div>
                      <div className="text-muted-foreground text-[11px] font-sans flex items-center gap-2">
                        <span className="flex items-center gap-1">
                          <User className="w-3 h-3" />
                          <span>{evt.actor}</span>
                        </span>
                        {evt.note && <span>• {evt.note}</span>}
                      </div>
                    </div>
                  ))}
                </div>
              ) : (
                <p className="text-xs text-muted-foreground italic">No audit records recorded yet.</p>
              )}
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
