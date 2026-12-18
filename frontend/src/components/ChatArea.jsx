import React, { useEffect, useRef, useState } from 'react';
import MessageBubble from './MessageBubble';
import WelcomeScreen from './WelcomeScreen';

export default function ChatArea({
  messages,
  sending,
  mode,
  onModeChange,
  onSendMessage,
  activeConversationId,
  onDeleteConversation,
  usage,
  errorMessage,
  onDismissError,
  onOpenSidebar
}) {
  const [draft, setDraft] = useState('');
  const bottomRef = useRef(null);

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages, sending]);

  const handleSubmit = (e) => {
    e.preventDefault();
    if (!draft.trim() || sending) {
      return;
    }
    const text = draft;
    setDraft('');
    onSendMessage(text);
  };

  const handleKeyDown = (e) => {
    if (e.key === 'Enter' && !e.shiftKey) {
      e.preventDefault();
      handleSubmit(e);
    }
  };

  return (
    <div className="chat-container">
      <header className="top-header">
        <div className="header-left">
          <button className="mobile-menu-btn" onClick={onOpenSidebar} aria-label="Open menu">
            ☰
          </button>
          <div>
            <h1>Knowledge Assistant</h1>
            <p className="header-subtitle">
              Your internal assistant for company policies and employee guidelines.
            </p>
          </div>
        </div>

        <div className="header-actions">
          <label className="mode-selector">
            <span>Mode:</span>
            <select
              value={mode}
              onChange={(e) => onModeChange(e.target.value)}
              disabled={sending}
            >
              <option value="OPTIMIZED">Optimized</option>
              <option value="BASELINE">Baseline</option>
            </select>
          </label>

          {usage && (
            <div className="header-usage-pill">
              Daily: {usage.dailyTokensUsed} / {usage.dailyTokenLimit} tokens
            </div>
          )}

          {activeConversationId && (
            <button
              className="clear-chat-btn"
              onClick={() => onDeleteConversation(activeConversationId)}
              disabled={sending}
            >
              Clear Chat
            </button>
          )}
        </div>
      </header>

      {errorMessage && (
        <div className="error-banner" role="alert">
          <span>{errorMessage}</span>
          <button onClick={onDismissError} aria-label="Dismiss error">
            ✕
          </button>
        </div>
      )}

      <div className="messages-area">
        {messages.length === 0 ? (
          <WelcomeScreen onSelectQuestion={onSendMessage} disabled={sending} />
        ) : (
          <div className="messages-list">
            {messages.map((msg) => (
              <MessageBubble key={msg.messageId} message={msg} />
            ))}
            {sending && (
              <div className="loading-indicator">
                Searching company policy knowledge base and generating answer...
              </div>
            )}
            <div ref={bottomRef} />
          </div>
        )}
      </div>

      <form className="chat-input-form" onSubmit={handleSubmit}>
        <textarea
          rows={2}
          placeholder="Ask about leave, benefits, travel, expenses, IT support, or WFH policies... (Enter to send, Shift+Enter for new line)"
          value={draft}
          onChange={(e) => setDraft(e.target.value)}
          onKeyDown={handleKeyDown}
          disabled={sending}
        />
        <button type="submit" className="send-btn" disabled={sending || !draft.trim()}>
          {sending ? 'Sending...' : 'Send'}
        </button>
      </form>
    </div>
  );
}
