import {
  ApiError,
  DashboardSummaryDto,
  ExceptionCaseDto,
  ExceptionStatus,
  ExceptionType,
  ImportBatchDto,
  PageResponse,
  ReconciliationResultDto,
  ReconciliationResultStatus,
  ReconciliationRunDto,
  SourceSystem,
} from './types';

const API_BASE = '/api/v1';

async function handleResponse<T>(res: Response): Promise<T> {
  if (!res.ok) {
    let errorObj: ApiError;
    try {
      errorObj = await res.json();
    } catch {
      errorObj = {
        code: `HTTP_${res.status}`,
        message: res.statusText || 'An unexpected error occurred.',
      };
    }
    throw errorObj;
  }
  return res.json();
}

export const api = {
  async getHealth(): Promise<{ status: string; application: string; database?: string }> {
    const res = await fetch(`${API_BASE}/health`);
    return handleResponse(res);
  },

  async getDashboardSummary(): Promise<DashboardSummaryDto> {
    const res = await fetch(`${API_BASE}/dashboard/summary`);
    return handleResponse(res);
  },

  async uploadCsv(file: File, sourceSystem: SourceSystem): Promise<ImportBatchDto> {
    const formData = new FormData();
    formData.append('file', file);
    formData.append('sourceSystem', sourceSystem);

    const res = await fetch(`${API_BASE}/imports`, {
      method: 'POST',
      body: formData,
    });
    return handleResponse(res);
  },

  async getBatches(sourceSystem?: SourceSystem, page = 0, size = 20): Promise<PageResponse<ImportBatchDto>> {
    const params = new URLSearchParams({ page: String(page), size: String(size) });
    if (sourceSystem) params.append('sourceSystem', sourceSystem);

    const res = await fetch(`${API_BASE}/imports?${params.toString()}`);
    return handleResponse(res);
  },

  async getBatch(batchId: string): Promise<ImportBatchDto> {
    const res = await fetch(`${API_BASE}/imports/${batchId}`);
    return handleResponse(res);
  },

  async createReconciliationRun(counterpartyBatchId: string, internalBatchId: string): Promise<ReconciliationRunDto> {
    const res = await fetch(`${API_BASE}/reconciliation-runs`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ counterpartyBatchId, internalBatchId }),
    });
    return handleResponse(res);
  },

  async getRuns(page = 0, size = 20): Promise<PageResponse<ReconciliationRunDto>> {
    const params = new URLSearchParams({ page: String(page), size: String(size) });
    const res = await fetch(`${API_BASE}/reconciliation-runs?${params.toString()}`);
    return handleResponse(res);
  },

  async getRun(runId: string): Promise<ReconciliationRunDto> {
    const res = await fetch(`${API_BASE}/reconciliation-runs/${runId}`);
    return handleResponse(res);
  },

  async getRunResults(
    runId: string,
    status?: ReconciliationResultStatus,
    query?: string,
    page = 0,
    size = 50
  ): Promise<PageResponse<ReconciliationResultDto>> {
    const params = new URLSearchParams({ page: String(page), size: String(size) });
    if (status) params.append('status', status);
    if (query) params.append('query', query);

    const res = await fetch(`${API_BASE}/reconciliation-runs/${runId}/results?${params.toString()}`);
    return handleResponse(res);
  },

  async getExceptions(
    status?: ExceptionStatus,
    type?: ExceptionType,
    runId?: string,
    query?: string,
    page = 0,
    size = 20
  ): Promise<PageResponse<ExceptionCaseDto>> {
    const params = new URLSearchParams({ page: String(page), size: String(size) });
    if (status) params.append('status', status);
    if (type) params.append('type', type);
    if (runId) params.append('runId', runId);
    if (query) params.append('query', query);

    const res = await fetch(`${API_BASE}/exceptions?${params.toString()}`);
    return handleResponse(res);
  },

  async getException(exceptionId: string): Promise<ExceptionCaseDto> {
    const res = await fetch(`${API_BASE}/exceptions/${exceptionId}`);
    return handleResponse(res);
  },

  async updateExceptionStatus(
    exceptionId: string,
    status: ExceptionStatus,
    note?: string,
    assignedTo?: string
  ): Promise<ExceptionCaseDto> {
    const res = await fetch(`${API_BASE}/exceptions/${exceptionId}/status`, {
      method: 'PATCH',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ status, note, assignedTo }),
    });
    return handleResponse(res);
  },
};
