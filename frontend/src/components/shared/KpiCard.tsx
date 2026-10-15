import React from 'react';
import { cn } from '@/lib/utils';
import { motion } from 'motion/react';

interface KpiCardProps {
  label: string;
  value: string | number;
  subtext?: string;
  accent?: 'sage' | 'powder' | 'lavender' | 'peach' | 'neutral';
  icon?: React.ReactNode;
}

export const KpiCard: React.FC<KpiCardProps> = ({
  label,
  value,
  subtext,
  accent = 'neutral',
  icon,
}) => {
  const accentStyles = {
    neutral: 'bg-surface border-border',
    sage: 'bg-[#F4F9F5] border-[#D0E2D5]',
    powder: 'bg-[#F3F7FB] border-[#D3E3F2]',
    lavender: 'bg-[#F7F4FA] border-[#DED7EC]',
    peach: 'bg-[#FAF5F0] border-[#EEDFCE]',
  };

  return (
    <motion.div
      initial={{ opacity: 0, y: 6 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ duration: 0.18, ease: 'easeOut' }}
      className={cn(
        'p-5 rounded-lg border shadow-subtle flex flex-col justify-between transition-all hover:border-muted-foreground/30',
        accentStyles[accent]
      )}
    >
      <div className="flex items-center justify-between text-muted-foreground">
        <span className="text-xs font-medium uppercase tracking-wider">{label}</span>
        {icon && <div className="text-foreground/70">{icon}</div>}
      </div>
      <div className="mt-3">
        <div className="text-2xl font-semibold tracking-tight text-foreground font-mono tabular-nums">
          {value}
        </div>
        {subtext && (
          <p className="mt-1 text-xs text-muted-foreground font-sans">{subtext}</p>
        )}
      </div>
    </motion.div>
  );
};
