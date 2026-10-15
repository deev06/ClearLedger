import React from 'react';
import { MismatchField } from '@/lib/api/types';

interface FieldDiffProps {
  diffs: MismatchField[];
}

export const FieldDiff: React.FC<FieldDiffProps> = ({ diffs }) => {
  if (!diffs || diffs.length === 0) {
    return <span className="text-xs text-muted-foreground italic">No discrepancies</span>;
  }

  return (
    <div className="space-y-1.5">
      {diffs.map((d, i) => (
        <div
          key={i}
          className="text-xs font-mono bg-peach/40 border border-[#EDDEC8] rounded px-2 py-1 text-foreground flex items-center justify-between gap-2"
        >
          <span className="font-semibold text-peach-ink uppercase">{d.field}:</span>
          <div className="flex items-center gap-2">
            <span className="text-muted-foreground line-through">{d.counterpartyValue || 'MISSING'}</span>
            <span className="text-foreground/50">→</span>
            <span className="text-foreground font-semibold">{d.internalValue || 'MISSING'}</span>
          </div>
        </div>
      ))}
    </div>
  );
};
