import React from 'react';

export default function Sidebar({
  conversations,
  activeConversationId,
  activeView,
  onSelectView,
  onNewChat,
  onOpenConversation,
  onDeleteConversation,
  health,
  isOpen,
  onClose
}) {
  return (
    <aside className={`sidebar ${isOpen ? 'sidebar-open' : ''}`}>
      <div className="sidebar-header">
        <div className="brand">
          <div className="brand-badge">KA</div>
          <div>
            <div className="brand-title">Knowledge Assistant</div>
            <div className="brand-subtitle">Internal Policy RAG</div>
          </div>
        </div>
        <button className="mobile-close-btn" onClick={onClose} aria-label="Close sidebar">
          ✕
        </button>
      </div>

      <button className="new-chat-btn" onClick={onNewChat}>
        + New Chat
      </button>

      <nav className="sidebar-nav">
        <button
          className={`nav-btn ${activeView === 'chat' ? 'active' : ''}`}
          onClick={() => onSelectView('chat')}
        >
          Chat Assistant
        </button>
        <button
          className={`nav-btn ${activeView === 'usage' ? 'active' : ''}`}
          onClick={() => onSelectView('usage')}
        >
          Usage Dashboard
        </button>
      </nav>

      <div className="history-section">
        <div className="section-label">Conversation History</div>
        {conversations.length === 0 ? (
          <div className="empty-history">No conversations yet.</div>
        ) : (
          <ul className="history-list">
            {conversations.map((conv) => (
              <li
                key={conv.conversationId}
                className={`history-item ${conv.conversationId === activeConversationId ? 'selected' : ''}`}
              >
                <button
                  className="history-open-btn"
                  onClick={() => onOpenConversation(conv.conversationId)}
                  title={conv.title}
                >
                  <span className="history-title">{conv.title || 'New Conversation'}</span>
                  <span className="history-date">
                    {conv.updatedAt ? new Date(conv.updatedAt).toLocaleString() : ''}
                  </span>
                </button>
                <button
                  className="history-delete-btn"
                  onClick={() => onDeleteConversation(conv.conversationId)}
                  title="Clear conversation"
                  aria-label="Clear conversation"
                >
                  🗑
                </button>
              </li>
            ))}
          </ul>
        )}
      </div>

      <div className="sidebar-footer">
        <div className="health-pill">
          <span className={`health-dot ${health?.status === 'UP' ? 'up' : 'down'}`} />
          <span>
            System: {health?.status || 'Checking...'}
            {typeof health?.knowledgeBaseChunks === 'number'
              ? ` · ${health.knowledgeBaseChunks} chunks`
              : ''}
          </span>
        </div>
      </div>
    </aside>
  );
}
