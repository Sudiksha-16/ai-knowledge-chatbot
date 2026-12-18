import React from 'react';

export default function SourceList({ sources }) {
  if (!sources || sources.length === 0) {
    return null;
  }

  return (
    <div className="source-box">
      <span className="source-label">Sources:</span>
      <div className="source-tags">
        {sources.map((source) => (
          <span key={source} className="source-tag">
            {source}
          </span>
        ))}
      </div>
    </div>
  );
}
