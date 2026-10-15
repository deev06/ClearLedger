import React, { useState } from 'react';
import { AppLayout, NavTab } from '@/components/layout/AppLayout';
import { OverviewPage } from '@/features/overview/OverviewPage';
import { ReconciliationPage } from '@/features/reconciliation/ReconciliationPage';
import { ExceptionsPage } from '@/features/exceptions/ExceptionsPage';
import { ImportsPage } from '@/features/imports/ImportsPage';

export const App: React.FC = () => {
  const [currentTab, setCurrentTab] = useState<NavTab>('overview');
  const [selectedExceptionId, setSelectedExceptionId] = useState<string | null>(null);

  const handleSelectException = (exceptionId: string) => {
    setSelectedExceptionId(exceptionId);
    setCurrentTab('exceptions');
  };

  return (
    <AppLayout currentTab={currentTab} onTabChange={setCurrentTab}>
      {currentTab === 'overview' && (
        <OverviewPage onNavigate={(tab) => setCurrentTab(tab)} />
      )}
      {currentTab === 'reconciliation' && (
        <ReconciliationPage onSelectException={handleSelectException} />
      )}
      {currentTab === 'exceptions' && (
        <ExceptionsPage
          initialExceptionId={selectedExceptionId}
          onClearInitialException={() => setSelectedExceptionId(null)}
        />
      )}
      {currentTab === 'imports' && <ImportsPage />}
    </AppLayout>
  );
};

export default App;
