import React from 'react';

export default function UsageDashboard({
  usage,
  loading,
  onRefresh,
  experimentResult,
  runningExperiment,
  onRunExperiment,
  errorMessage,
  onDismissError,
  onOpenSidebar
}) {
  const dailyTokenPct = usage && usage.dailyTokenLimit > 0
    ? Math.min(100, Math.round((usage.dailyTokensUsed / usage.dailyTokenLimit) * 100))
    : 0;

  const dailyCostLimitNum = usage ? Number(usage.dailyCostLimit || 0) : 0;
  const dailyCostUsedNum = usage ? Number(usage.dailyCostUsed || 0) : 0;
  const dailyCostPct = dailyCostLimitNum > 0
    ? Math.min(100, Math.round((dailyCostUsedNum / dailyCostLimitNum) * 100))
    : 0;

  return (
    <div className="dashboard-container">
      <header className="top-header">
        <div className="header-left">
          <button className="mobile-menu-btn" onClick={onOpenSidebar} aria-label="Open menu">
            ☰
          </button>
          <div>
            <h1>Usage & Cost Dashboard</h1>
            <p className="header-subtitle">
              Real-time token consumption, estimated LLM cost, budget limits, and optimization metrics.
            </p>
          </div>
        </div>
        <div className="header-actions">
          <button className="secondary-btn" onClick={onRefresh} disabled={loading}>
            {loading ? 'Refreshing...' : 'Refresh Metrics'}
          </button>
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

      {!usage ? (
        <div className="loading-indicator">Loading usage metrics...</div>
      ) : (
        <div className="dashboard-content">
          <div className="metrics-grid">
            <div className="metric-card">
              <div className="metric-label">Total Successful Requests</div>
              <div className="metric-value">{usage.requests}</div>
            </div>
            <div className="metric-card">
              <div className="metric-label">Total Input Tokens</div>
              <div className="metric-value">{usage.inputTokens}</div>
            </div>
            <div className="metric-card">
              <div className="metric-label">Retrieved-Context Tokens</div>
              <div className="metric-value">{usage.contextTokens}</div>
            </div>
            <div className="metric-card">
              <div className="metric-label">History Tokens</div>
              <div className="metric-value">{usage.historyTokens}</div>
            </div>
            <div className="metric-card">
              <div className="metric-label">Total Output Tokens</div>
              <div className="metric-value">{usage.outputTokens}</div>
            </div>
            <div className="metric-card">
              <div className="metric-label">Total Tokens</div>
              <div className="metric-value">{usage.totalTokens}</div>
            </div>
            <div className="metric-card">
              <div className="metric-label">Estimated Chat Cost</div>
              <div className="metric-value">
                {usage.estimatedCost} {usage.currency}
              </div>
            </div>
            <div className="metric-card">
              <div className="metric-label">Blocked Requests (Rate/Budget)</div>
              <div className="metric-value">{usage.blockedRequests}</div>
            </div>
          </div>

          <div className="budget-section">
            <div className="budget-card">
              <div className="budget-header">
                <span>Daily Token Budget</span>
                <span>
                  {usage.dailyTokensUsed} / {usage.dailyTokenLimit} ({dailyTokenPct}%)
                </span>
              </div>
              <div className="progress-track">
                <div className="progress-fill" style={{ width: `${dailyTokenPct}%` }} />
              </div>
            </div>

            <div className="budget-card">
              <div className="budget-header">
                <span>Daily Cost Budget ({usage.currency})</span>
                <span>
                  {usage.dailyCostUsed} / {usage.dailyCostLimit} ({dailyCostPct}%)
                </span>
              </div>
              <div className="progress-track">
                <div className="progress-fill" style={{ width: `${dailyCostPct}%` }} />
              </div>
            </div>
          </div>

          <div className="experiment-card">
            <div className="experiment-header">
              <div>
                <h3>Baseline vs Optimized Experiment</h3>
                <p>
                  Execute the 5-question benchmark suite in both Baseline and Optimized modes to measure actual token and cost savings.
                </p>
              </div>
              <button
                className="primary-btn"
                onClick={onRunExperiment}
                disabled={runningExperiment}
              >
                {runningExperiment ? 'Running Experiment...' : 'Run Comparison'}
              </button>
            </div>

            {experimentResult && (
              <table className="comparison-table">
                <thead>
                  <tr>
                    <th>Metric ({experimentResult.questionsEvaluated} questions)</th>
                    <th>Baseline</th>
                    <th>Optimized</th>
                    <th>Reduction</th>
                  </tr>
                </thead>
                <tbody>
                  <tr>
                    <td>Average Input Tokens</td>
                    <td>{experimentResult.baseline.averageInputTokens}</td>
                    <td>{experimentResult.optimized.averageInputTokens}</td>
                    <td>{experimentResult.inputTokenReductionPercent}%</td>
                  </tr>
                  <tr>
                    <td>Average Output Tokens</td>
                    <td>{experimentResult.baseline.averageOutputTokens}</td>
                    <td>{experimentResult.optimized.averageOutputTokens}</td>
                    <td>{experimentResult.outputTokenReductionPercent}%</td>
                  </tr>
                  <tr>
                    <td>Average Total Tokens</td>
                    <td>{experimentResult.baseline.averageTotalTokens}</td>
                    <td>{experimentResult.optimized.averageTotalTokens}</td>
                    <td>{experimentResult.totalTokenReductionPercent}%</td>
                  </tr>
                  <tr>
                    <td>Average Cost / Request ({experimentResult.currency})</td>
                    <td>{experimentResult.baseline.averageCostPerRequest}</td>
                    <td>{experimentResult.optimized.averageCostPerRequest}</td>
                    <td>{experimentResult.costReductionPercent}%</td>
                  </tr>
                </tbody>
              </table>
            )}
          </div>
        </div>
      )}
    </div>
  );
}
