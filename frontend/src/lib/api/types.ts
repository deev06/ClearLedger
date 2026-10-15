export type SourceSystem = 'COUNTERPARTY' | 'INTERNAL_LEDGER';

export type ImportBatchStatus = 'COMPLETED' | 'COMPLETED_WITH_ERRORS' | 'FAILED';

export interface ImportRowErrorDto {
  id: string;
  importBatchId: string;
  rowNumber: number;
  fieldName?: string;
  errorMessage: string;
  rawData?: string;
  createdAt: string;
}

export interface ImportBatchDto {
  id: string;
  sourceSystem: SourceSystem;
  originalFilename: string;
  sha256Digest: string;
  status: ImportBatchStatus;
  totalRows: number;
  acceptedRows: number;
  rejectedRows: number;
  duplicate: boolean;
  createdAt: string;
  errors?: ImportRowErrorDto[];
}

export type ReconciliationRunStatus = 'COMPLETED' | 'FAILED';

export interface ReconciliationRunDto {
  id: string;
  counterpartyBatchId: string;
  internalBatchId: string;
  status: ReconciliationRunStatus;
  startedAt: string;
  completedAt?: string;
  totalRecords: number;
  matchedCount: number;
  mismatchCount: number;
  missingInternalCount: number;
  missingCounterpartyCount: number;
  duplicateCount: number;
  exceptionCount: number;
  matchRate?: number | null;
  createdBy: string;
}

export type ReconciliationResultStatus =
  | 'MATCHED'
  | 'MISMATCH'
  | 'MISSING_INTERNAL'
  | 'MISSING_COUNTERPARTY'
  | 'DUPLICATE';

export interface MismatchField {
  field: string;
  counterpartyValue?: string;
  internalValue?: string;
  message?: string;
}

export interface TradeRecordDto {
  id: string;
  importBatchId: string;
  sourceSystem: SourceSystem;
  rowNumber: number;
  tradeRef: string;
  accountCode: string;
  instrument: string;
  side: 'BUY' | 'SELL';
  quantity: number;
  price: number;
  currency: string;
  tradeDate: string;
  settlementDate: string;
  counterparty: string;
  createdAt: string;
}

export interface ReconciliationResultDto {
  id: string;
  runId: string;
  tradeRef: string;
  counterpartyTradeId?: string;
  internalTradeId?: string;
  status: ReconciliationResultStatus;
  mismatchFields: MismatchField[];
  counterpartyTrade?: TradeRecordDto;
  internalTrade?: TradeRecordDto;
  linkedExceptionId?: string;
  createdAt: string;
}

export type ExceptionStatus = 'OPEN' | 'IN_REVIEW' | 'RESOLVED' | 'REOPENED';

export type ExceptionType =
  | 'MISSING_INTERNAL'
  | 'MISSING_COUNTERPARTY'
  | 'AMOUNT_MISMATCH'
  | 'QUANTITY_MISMATCH'
  | 'PRICE_MISMATCH'
  | 'CURRENCY_MISMATCH'
  | 'DATE_MISMATCH'
  | 'ACCOUNT_MISMATCH'
  | 'INSTRUMENT_MISMATCH'
  | 'DUPLICATE_RECORD'
  | 'INVALID_RECORD';

export type ExceptionSeverity = 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';

export interface AuditEventDto {
  id: string;
  exceptionCaseId: string;
  actor: string;
  action: string;
  fromStatus?: string;
  toStatus: string;
  note?: string;
  createdAt: string;
}

export interface ExceptionCaseDto {
  id: string;
  runId: string;
  resultId: string;
  tradeRef: string;
  type: ExceptionType;
  status: ExceptionStatus;
  severity: ExceptionSeverity;
  assignedTo?: string;
  resolutionNote?: string;
  createdAt: string;
  updatedAt: string;
  auditEvents?: AuditEventDto[];
  result?: ReconciliationResultDto;
}

export interface DashboardSummaryDto {
  totalBatches: number;
  totalCounterpartyTrades: number;
  totalInternalTrades: number;
  totalRuns: number;
  totalRecordsReconciled: number;
  totalMatchedRecords: number;
  openExceptionsCount: number;
  resolvedExceptionsCount: number;
  latestMatchRate?: number | null;
  latestRun?: ReconciliationRunDto | null;
  recentRuns: ReconciliationRunDto[];
}

export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  isFirst: boolean;
  isLast: boolean;
}

export interface ApiError {
  code: string;
  message: string;
  details?: { field?: string; message: string; row?: number }[];
  requestId?: string;
}
