import React, { useEffect, useState } from 'react';
import { cn } from '@/lib/utils';
import {
  LayoutDashboard,
  GitCompare,
  AlertOctagon,
  UploadCloud,
  Layers,
  Menu,
  X,
  Database
} from 'lucide-react';
import { api } from '@/lib/api/client';

export type NavTab = 'overview' | 'reconciliation' | 'exceptions' | 'imports';

interface AppLayoutProps {
  currentTab: NavTab;
  onTabChange: (tab: NavTab) => void;
  children: React.ReactNode;
}

export const AppLayout: React.FC<AppLayoutProps> = ({
  currentTab,
  onTabChange,
  children,
}) => {
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);
  const [healthStatus, setHealthStatus] = useState<'UP' | 'DOWN' | 'CONNECTING'>('CONNECTING');

  useEffect(() => {
    let mounted = true;
    api.getHealth()
      .then((data) => {
        if (mounted) setHealthStatus(data.status === 'UP' ? 'UP' : 'DOWN');
      })
      .catch(() => {
        if (mounted) setHealthStatus('DOWN');
      });

    const interval = setInterval(() => {
      api.getHealth()
        .then((data) => {
          if (mounted) setHealthStatus(data.status === 'UP' ? 'UP' : 'DOWN');
        })
        .catch(() => {
          if (mounted) setHealthStatus('DOWN');
        });
    }, 15000);

    return () => {
      mounted = false;
      clearInterval(interval);
    };
  }, []);

  const navItems: { id: NavTab; label: string; icon: React.ReactNode }[] = [
    { id: 'overview', label: 'Overview', icon: <LayoutDashboard className="w-4 h-4" /> },
    { id: 'reconciliation', label: 'Reconciliation', icon: <GitCompare className="w-4 h-4" /> },
    { id: 'exceptions', label: 'Exceptions', icon: <AlertOctagon className="w-4 h-4" /> },
    { id: 'imports', label: 'Imports', icon: <UploadCloud className="w-4 h-4" /> },
  ];

  return (
    <div className="min-h-screen flex flex-col md:flex-row bg-background">
      {/* Mobile Topbar */}
      <header className="md:hidden flex items-center justify-between px-4 py-3 bg-surface border-b border-border">
        <div className="flex items-center gap-2">
          <div className="w-6 h-6 rounded bg-sage-ink flex items-center justify-center text-sage">
            <Layers className="w-3.5 h-3.5" />
          </div>
          <span className="font-serif text-lg tracking-tight font-semibold text-foreground">
            ClearLedger
          </span>
        </div>
        <button
          onClick={() => setMobileMenuOpen(!mobileMenuOpen)}
          className="p-1.5 rounded-md hover:bg-surface-subtle border border-border"
          aria-label="Toggle Navigation"
        >
          {mobileMenuOpen ? <X className="w-5 h-5" /> : <Menu className="w-5 h-5" />}
        </button>
      </header>

      {/* Sidebar Desktop */}
      <aside
        className={cn(
          'w-64 bg-surface border-r border-border flex flex-col justify-between p-5 z-20 shrink-0',
          'fixed inset-y-0 left-0 transition-transform md:relative md:translate-x-0',
          mobileMenuOpen ? 'translate-x-0' : '-translate-x-full md:translate-x-0'
        )}
      >
        <div>
          {/* Brand Wordmark */}
          <div className="flex items-center gap-2.5 px-2 py-1 mb-8">
            <div className="w-7 h-7 rounded-md bg-sage-ink flex items-center justify-center text-sage shadow-subtle">
              <Layers className="w-4 h-4" />
            </div>
            <div>
              <span className="font-serif text-xl tracking-tight font-semibold text-foreground block leading-tight">
                ClearLedger
              </span>
              <span className="text-[11px] font-mono tracking-wider text-muted-foreground uppercase">
                Reconciliation OS
              </span>
            </div>
          </div>

          {/* Navigation Links */}
          <nav className="space-y-1">
            {navItems.map((item) => {
              const active = currentTab === item.id;
              return (
                <button
                  key={item.id}
                  onClick={() => {
                    onTabChange(item.id);
                    setMobileMenuOpen(false);
                  }}
                  className={cn(
                    'w-full flex items-center gap-3 px-3 py-2.5 rounded-md text-sm font-medium transition-all text-left',
                    active
                      ? 'bg-sage/70 text-sage-ink font-semibold border border-[#CFDFD3]'
                      : 'text-muted-foreground hover:text-foreground hover:bg-surface-subtle'
                  )}
                >
                  <span className={active ? 'text-sage-ink' : 'text-muted-foreground'}>
                    {item.icon}
                  </span>
                  <span>{item.label}</span>
                </button>
              );
            })}
          </nav>
        </div>

        {/* System Health Status Footer */}
        <div className="pt-4 border-t border-border">
          <div className="bg-surface-subtle rounded-md p-3 border border-border flex items-center justify-between">
            <div className="flex items-center gap-2">
              <Database className="w-3.5 h-3.5 text-muted-foreground" />
              <span className="text-xs font-mono text-muted-foreground">PostgreSQL</span>
            </div>
            <div className="flex items-center gap-1.5">
              <span
                className={cn(
                  'w-2 h-2 rounded-full',
                  healthStatus === 'UP'
                    ? 'bg-status-success'
                    : healthStatus === 'CONNECTING'
                    ? 'bg-status-warning'
                    : 'bg-status-danger'
                )}
              />
              <span className="text-[11px] font-mono font-medium uppercase text-muted-foreground">
                {healthStatus}
              </span>
            </div>
          </div>
          <div className="mt-2 text-[10px] text-muted-foreground text-center font-mono">
            ClearLedger v1.0 • Synthetic Workspace
          </div>
        </div>
      </aside>

      {/* Main Workspace Canvas */}
      <main className="flex-1 min-w-0 overflow-y-auto px-4 sm:px-8 py-6 max-w-7xl mx-auto w-full">
        {children}
      </main>
    </div>
  );
};
