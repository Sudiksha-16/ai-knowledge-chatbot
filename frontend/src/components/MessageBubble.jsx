import React from 'react';
import SourceList from './SourceList';

export default function MessageBubble({ message }) {
  const isUser = message.role === 'USER';
  const usage = message.tokenUsage;

  return (
    <div className={`message-row ${isUser ? 'user-row' : 'assistant-row'}`}>
      <div className={`message-bubble ${isUser ? 'user-bubble' : 'assistant-bubble'}`}>
        <div className="message-role-label">{isUser ? 'You' : 'Knowledge Assistant'}</div>
        <div className="message-content">{message.content}</div>

        {!isUser && <SourceList sources={message.sources} />}

        {!isUser && usage && (
          <div className="message-usage">
            <span>Input: {usage.inputTokens}</span>
            <span>Context: {usage.contextTokens}</span>
            <span>History: {usage.historyTokens}</span>
            <span>Output: {usage.outputTokens}</span>
            <span>Total: {usage.totalTokens}</span>
            <span>
              Est. Cost: {usage.estimatedCost} {usage.currency}
              {usage.estimated ? ' (Estimated)' : ''}
            </span>
          </div>
        )}
      </div>
    </div>
  );
}
