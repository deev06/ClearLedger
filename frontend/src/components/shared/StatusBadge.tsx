import React from 'react';
import { cn } from '@/lib/utils';
import {
  CheckCircle2,
  AlertTriangle,
  XCircle,
  Clock,
  HelpCircle,
  RefreshCw,
  FileSpreadsheet
} from 'lucide-react';
import {
  ExceptionSeverity,
  ExceptionStatus,
  ImportBatchStatus,
  ReconciliationResultStatus,
  ReconciliationRunStatus
} from '@/lib/api/types';

interface StatusBadgeProps {
  status:
    | ReconciliationResultStatus
    | ReconciliationRunStatus
    | ImportBatchStatus
    | ExceptionStatus
    | ExceptionSeverity
    | string;
  className?: string;
  size?: 'sm' | 'md';
}

export const StatusBadge: React.FC<StatusBadgeProps> = ({ status, className, size = 'sm' }) => {
  let label = status.replace(/_/g, ' ');
  let style = 'bg-surface-subtle text-foreground border-border';
  let Icon = HelpCircle;

  switch (status) {
    case 'MATCHED':
    case 'COMPLETED':
    case 'RESOLVED':
    case 'LOW':
      style = 'bg-sage text-sage-ink border-[#C6DCcb]';
      Icon = CheckCircle2;
      break;

    case 'MISMATCH':
    case 'COMPLETED_WITH_ERRORS':
    case 'IN_REVIEW':
    case 'MEDIUM':
      style = 'bg-peach text-peach-ink border-[#F0D5C2]';
      Icon = AlertTriangle;
      break;

    case 'MISSING_INTERNAL':
    case 'MISSING_COUNTERPARTY':
    case 'OPEN':
    case 'HIGH':
      style = 'bg-powder text-powder-ink border-[#C8DCF0]';
      Icon = Clock;
      break;

    case 'DUPLICATE':
    case 'DUPLICATE_RECORD':
    case 'CRITICAL':
    case 'FAILED':
      style = 'bg-[#FBE8E8] text-status-danger border-[#F3CDCD]';
      Icon = XCircle;
      break;

    case 'REOPENED':
      style = 'bg-lavender text-lavender-ink border-[#D9CEEB]';
      Icon = RefreshCw;
      break;

    default:
      Icon = FileSpreadsheet;
  }

  const sizeClasses = size === 'sm' ? 'px-2 py-0.5 text-xs' : 'px-2.5 py-1 text-xs';

  return (
    <span
      className={cn(
        'inline-flex items-center gap-1.5 font-medium rounded-md border tracking-wide uppercase font-mono',
        sizeClasses,
        style,
        className
      )}
    >
      <Icon className={size === 'sm' ? 'w-3 h-3' : 'w-3.5 h-3.5'} aria-hidden="true" />
      <span>{label}</span>
    </span>
  );
};
