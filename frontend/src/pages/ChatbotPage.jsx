import React, { useState } from 'react';
import Sidebar from '../components/Sidebar';
import ChatArea from '../components/ChatArea';
import UsageDashboard from '../components/UsageDashboard';
import { useChatbot } from '../hooks/useChatbot';

export default function ChatbotPage() {
  const [sidebarOpen, setSidebarOpen] = useState(false);
  const {
    conversations,
    activeConversationId,
    messages,
    usage,
    health,
    mode,
    setMode,
    activeView,
    setActiveView,
    sending,
    loadingUsage,
    errorMessage,
    setErrorMessage,
    experimentResult,
    runningExperiment,
    startNewChat,
    openConversation,
    deleteConversation,
    sendMessage,
    refreshUsage,
    runExperiment
  } = useChatbot();

  const handleSelectView = (view) => {
    setActiveView(view);
    setSidebarOpen(false);
    if (view === 'usage') {
      refreshUsage();
    }
  };

  return (
    <div className="app-shell">
      <Sidebar
        conversations={conversations}
        activeConversationId={activeConversationId}
        activeView={activeView}
        onSelectView={handleSelectView}
        onNewChat={() => {
          startNewChat();
          setSidebarOpen(false);
        }}
        onOpenConversation={(id) => {
          openConversation(id);
          setSidebarOpen(false);
        }}
        onDeleteConversation={deleteConversation}
        health={health}
        isOpen={sidebarOpen}
        onClose={() => setSidebarOpen(false)}
      />

      <main className="main-panel">
        {activeView === 'chat' ? (
          <ChatArea
            messages={messages}
            sending={sending}
            mode={mode}
            onModeChange={setMode}
            onSendMessage={sendMessage}
            activeConversationId={activeConversationId}
            onDeleteConversation={deleteConversation}
            usage={usage}
            errorMessage={errorMessage}
            onDismissError={() => setErrorMessage('')}
            onOpenSidebar={() => setSidebarOpen(true)}
          />
        ) : (
          <UsageDashboard
            usage={usage}
            loading={loadingUsage}
            onRefresh={refreshUsage}
            experimentResult={experimentResult}
            runningExperiment={runningExperiment}
            onRunExperiment={runExperiment}
            errorMessage={errorMessage}
            onDismissError={() => setErrorMessage('')}
            onOpenSidebar={() => setSidebarOpen(true)}
          />
        )}
      </main>
    </div>
  );
}
