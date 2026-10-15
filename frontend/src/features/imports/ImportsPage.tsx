import React, { useEffect, useRef, useState } from 'react';
import { PageHeader } from '@/components/shared/PageHeader';
import { StatusBadge } from '@/components/shared/StatusBadge';
import { EmptyState } from '@/components/shared/EmptyState';
import { ErrorState } from '@/components/shared/ErrorState';
import { api } from '@/lib/api/client';
import { ImportBatchDto, ImportRowErrorDto, SourceSystem } from '@/lib/api/types';
import { formatDateTime } from '@/lib/format/formatters';
import {
  UploadCloud,
  FileSpreadsheet,
  AlertTriangle,
  CheckCircle2,
  AlertCircle,
  FileCheck2,
  RefreshCw
} from 'lucide-react';

export const ImportsPage: React.FC = () => {
  const [sourceSystem, setSourceSystem] = useState<SourceSystem>('COUNTERPARTY');
  const [file, setFile] = useState<File | null>(null);
  const [uploading, setUploading] = useState(false);
  const [uploadResult, setUploadResult] = useState<ImportBatchDto | null>(null);
  const [uploadError, setUploadError] = useState<string | null>(null);

  const [batches, setBatches] = useState<ImportBatchDto[]>([]);
  const [loadingBatches, setLoadingBatches] = useState(true);
  const [filterSource, setFilterSource] = useState<SourceSystem | ''>('');
  const [selectedBatchErrors, setSelectedBatchErrors] = useState<{
    batchId: string;
    errors: ImportRowErrorDto[];
  } | null>(null);

  const fileInputRef = useRef<HTMLInputElement>(null);

  const loadBatches = async () => {
    setLoadingBatches(true);
    try {
      const res = await api.getBatches(filterSource || undefined, 0, 50);
      setBatches(res.content);
    } catch (e: any) {
      console.error('Failed to load batches', e);
    } finally {
      setLoadingBatches(false);
    }
  };

  useEffect(() => {
    loadBatches();
  }, [filterSource]);

  const handleFileChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    if (e.target.files && e.target.files[0]) {
      setFile(e.target.files[0]);
      setUploadResult(null);
      setUploadError(null);
    }
  };

  const handleUpload = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!file) return;

    setUploading(true);
    setUploadError(null);
    setUploadResult(null);

    try {
      const result = await api.uploadCsv(file, sourceSystem);
      setUploadResult(result);
      setFile(null);
      if (fileInputRef.current) fileInputRef.current.value = '';
      loadBatches();
    } catch (err: any) {
      setUploadError(err?.message || 'Failed to upload CSV file.');
    } finally {
      setUploading(false);
    }
  };

  const inspectErrors = async (batchId: string) => {
    try {
      const batch = await api.getBatch(batchId);
      setSelectedBatchErrors({ batchId, errors: batch.errors || [] });
    } catch (e) {
      console.error(e);
    }
  };

  return (
    <div className="space-y-8">
      <PageHeader
        title="CSV Trade Imports"
        description="Upload raw trade records from external counterparties or internal books. Headers and rows are strictly validated."
      />

      {/* Upload Box */}
      <div className="bg-surface rounded-lg border border-border p-6 shadow-subtle">
        <h2 className="text-base font-semibold text-foreground mb-1">Upload New File</h2>
        <p className="text-xs text-muted-foreground mb-6">
          Expected CSV headers:{' '}
          <code className="font-mono text-sage-ink bg-sage/50 px-1.5 py-0.5 rounded">
            trade_ref, account_code, instrument, side, quantity, price, currency, trade_date, settlement_date, counterparty
          </code>
        </p>

        <form onSubmit={handleUpload} className="space-y-5">
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div>
              <label className="block text-xs font-semibold uppercase tracking-wider text-muted-foreground mb-1.5">
                Target Source System
              </label>
              <div className="flex gap-3">
                <button
                  type="button"
                  onClick={() => setSourceSystem('COUNTERPARTY')}
                  className={`flex-1 py-2 px-3 text-xs font-medium rounded-md border text-center transition-all ${
                    sourceSystem === 'COUNTERPARTY'
                      ? 'bg-powder text-powder-ink border-[#BBD5EE] font-semibold'
                      : 'bg-surface border-border text-muted-foreground hover:bg-surface-subtle'
                  }`}
                >
                  Counterparty Statement
                </button>
                <button
                  type="button"
                  onClick={() => setSourceSystem('INTERNAL_LEDGER')}
                  className={`flex-1 py-2 px-3 text-xs font-medium rounded-md border text-center transition-all ${
                    sourceSystem === 'INTERNAL_LEDGER'
                      ? 'bg-lavender text-lavender-ink border-[#D3C7E8] font-semibold'
                      : 'bg-surface border-border text-muted-foreground hover:bg-surface-subtle'
                  }`}
                >
                  Internal Ledger
                </button>
              </div>
            </div>

            <div>
              <label className="block text-xs font-semibold uppercase tracking-wider text-muted-foreground mb-1.5">
                Select CSV File
              </label>
              <div className="flex items-center gap-3">
                <input
                  ref={fileInputRef}
                  type="file"
                  accept=".csv,text/csv"
                  onChange={handleFileChange}
                  className="block w-full text-xs text-muted-foreground file:mr-3 file:py-2 file:px-3 file:rounded-md file:border file:border-border file:text-xs file:font-semibold file:bg-surface-subtle file:text-foreground hover:file:bg-surface-muted cursor-pointer"
                />
                <button
                  type="submit"
                  disabled={!file || uploading}
                  className="px-4 py-2 text-xs font-semibold rounded-md bg-sage-ink text-white hover:bg-sage-ink/90 disabled:opacity-50 disabled:cursor-not-allowed transition-all shrink-0 flex items-center gap-1.5 shadow-subtle"
                >
                  {uploading ? (
                    <>
                      <RefreshCw className="w-3.5 h-3.5 animate-spin" />
                      <span>Validating...</span>
                    </>
                  ) : (
                    <>
                      <UploadCloud className="w-3.5 h-3.5" />
                      <span>Upload & Parse</span>
                    </>
                  )}
                </button>
              </div>
            </div>
          </div>
        </form>

        {/* Upload Success or Reused Notice */}
        {uploadResult && (
          <div
            className={`mt-6 p-4 rounded-md border text-xs ${
              uploadResult.duplicate
                ? 'bg-[#F9F6EE] border-[#E8DEC0] text-[#70581B]'
                : uploadResult.status === 'COMPLETED'
                ? 'bg-sage/40 border-[#BCD5C3] text-sage-ink'
                : 'bg-peach/40 border-[#E8D1BE] text-peach-ink'
            }`}
          >
            <div className="flex items-start gap-2.5">
              {uploadResult.duplicate ? (
                <AlertCircle className="w-4 h-4 shrink-0 mt-0.5" />
              ) : (
                <CheckCircle2 className="w-4 h-4 shrink-0 mt-0.5" />
              )}
              <div className="space-y-1">
                <div className="font-semibold text-sm">
                  {uploadResult.duplicate
                    ? 'Identical File Reused (Repeat-Safe Protection)'
                    : `Batch Created: ${uploadResult.originalFilename}`}
                </div>
                <p>
                  {uploadResult.duplicate
                    ? `This exact file (SHA-256: ${uploadResult.sha256Digest.substring(
                        0,
                        12
                      )}...) has already been imported for ${uploadResult.sourceSystem}. Returning existing batch ${uploadResult.id} without inserting redundant rows.`
                    : `Validated and persisted ${uploadResult.acceptedRows} rows (${uploadResult.rejectedRows} rejected).`}
                </p>
                <div className="font-mono text-[11px] pt-1">
                  Batch ID: {uploadResult.id} • Status: {uploadResult.status}
                </div>
              </div>
            </div>
          </div>
        )}

        {uploadError && (
          <div className="mt-6">
            <ErrorState message={uploadError} />
          </div>
        )}
      </div>

      {/* Row Errors Inspection Modal/Section */}
      {selectedBatchErrors && (
        <div className="bg-surface rounded-lg border border-border p-6 shadow-subtle space-y-4">
          <div className="flex items-center justify-between pb-3 border-b border-border">
            <div>
              <h3 className="text-sm font-semibold text-foreground flex items-center gap-2">
                <AlertTriangle className="w-4 h-4 text-status-warning" />
                <span>Row Validation Errors for Batch {selectedBatchErrors.batchId.substring(0, 8)}...</span>
              </h3>
              <p className="text-xs text-muted-foreground">
                Line numbers correspond directly to original CSV source positions.
              </p>
            </div>
            <button
              onClick={() => setSelectedBatchErrors(null)}
              className="text-xs px-2.5 py-1 rounded border border-border hover:bg-surface-subtle text-muted-foreground"
            >
              Close
            </button>
          </div>

          {selectedBatchErrors.errors.length > 0 ? (
            <div className="overflow-x-auto">
              <table className="w-full text-left text-xs border-collapse">
                <thead>
                  <tr className="border-b border-border text-muted-foreground font-mono uppercase tracking-wider">
                    <th className="py-2 px-3">Row #</th>
                    <th className="py-2 px-3">Field</th>
                    <th className="py-2 px-3">Validation Message</th>
                    <th className="py-2 px-3">Raw Content</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-border/60">
                  {selectedBatchErrors.errors.map((err) => (
                    <tr key={err.id} className="font-mono hover:bg-surface-subtle/50">
                      <td className="py-2 px-3 font-semibold text-status-danger">{err.rowNumber}</td>
                      <td className="py-2 px-3 text-muted-foreground">{err.fieldName || 'row'}</td>
                      <td className="py-2 px-3 text-foreground font-sans">{err.errorMessage}</td>
                      <td className="py-2 px-3 text-muted-foreground truncate max-w-xs">{err.rawData}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          ) : (
            <p className="text-xs text-muted-foreground py-4 text-center">
              No row validation errors recorded for this batch. All rows were accepted.
            </p>
          )}
        </div>
      )}

      {/* Previous Batches Table */}
      <div className="bg-surface rounded-lg border border-border p-6 shadow-subtle">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 mb-4 pb-3 border-b border-border">
          <div>
            <h2 className="text-base font-semibold text-foreground">Persisted Import Batches</h2>
            <p className="text-xs text-muted-foreground">Historical CSV imports with SHA-256 digests and row outcomes</p>
          </div>
          <div className="flex items-center gap-2">
            <select
              value={filterSource}
              onChange={(e) => setFilterSource(e.target.value as SourceSystem | '')}
              className="text-xs bg-surface border border-border rounded-md px-2.5 py-1.5 text-foreground focus:outline-none"
            >
              <option value="">All Sources</option>
              <option value="COUNTERPARTY">Counterparty</option>
              <option value="INTERNAL_LEDGER">Internal Ledger</option>
            </select>
            <button
              onClick={loadBatches}
              className="p-1.5 rounded-md border border-border hover:bg-surface-subtle text-muted-foreground"
              title="Refresh batches"
            >
              <RefreshCw className="w-3.5 h-3.5" />
            </button>
          </div>
        </div>

        {loadingBatches ? (
          <div className="py-12 text-center text-xs text-muted-foreground animate-pulse">
            Loading batches...
          </div>
        ) : batches.length === 0 ? (
          <EmptyState
            title="No batches recorded"
            description="Use the upload area above to import trade data from CSV files."
            icon={<FileSpreadsheet className="w-6 h-6 text-muted-foreground" />}
          />
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs border-collapse">
              <thead>
                <tr className="border-b border-border text-muted-foreground font-mono uppercase tracking-wider">
                  <th className="py-2.5 px-3">Batch ID</th>
                  <th className="py-2.5 px-3">Source</th>
                  <th className="py-2.5 px-3">Filename</th>
                  <th className="py-2.5 px-3">SHA-256</th>
                  <th className="py-2.5 px-3 tabular-nums">Accepted</th>
                  <th className="py-2.5 px-3 tabular-nums">Rejected</th>
                  <th className="py-2.5 px-3">Status</th>
                  <th className="py-2.5 px-3">Imported</th>
                  <th className="py-2.5 px-3 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-border/60">
                {batches.map((b) => (
                  <tr key={b.id} className="hover:bg-surface-subtle/50 transition-colors font-mono">
                    <td className="py-2.5 px-3 font-semibold text-foreground">{b.id.substring(0, 8)}...</td>
                    <td className="py-2.5 px-3">
                      <span
                        className={`px-2 py-0.5 text-[10px] rounded font-semibold uppercase ${
                          b.sourceSystem === 'COUNTERPARTY'
                            ? 'bg-powder text-powder-ink'
                            : 'bg-lavender text-lavender-ink'
                        }`}
                      >
                        {b.sourceSystem === 'COUNTERPARTY' ? 'Counterparty' : 'Internal'}
                      </span>
                    </td>
                    <td className="py-2.5 px-3 text-foreground font-sans">{b.originalFilename}</td>
                    <td className="py-2.5 px-3 text-muted-foreground">{b.sha256Digest.substring(0, 10)}...</td>
                    <td className="py-2.5 px-3 tabular-nums text-sage-ink font-semibold">{b.acceptedRows}</td>
                    <td className="py-2.5 px-3 tabular-nums text-status-danger font-semibold">{b.rejectedRows}</td>
                    <td className="py-2.5 px-3">
                      <StatusBadge status={b.status} />
                    </td>
                    <td className="py-2.5 px-3 text-muted-foreground font-sans">{formatDateTime(b.createdAt)}</td>
                    <td className="py-2.5 px-3 text-right">
                      {b.rejectedRows > 0 ? (
                        <button
                          onClick={() => inspectErrors(b.id)}
                          className="text-[11px] font-sans text-status-warning hover:underline font-semibold"
                        >
                          View Errors ({b.rejectedRows})
                        </button>
                      ) : (
                        <span className="text-[11px] text-muted-foreground font-sans flex items-center justify-end gap-1">
                          <FileCheck2 className="w-3 h-3 text-sage-ink" />
                          <span>Clean</span>
                        </span>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
};
