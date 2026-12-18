import React from 'react';

const SUGGESTED_QUESTIONS = [
  'How many annual leave days do I get?',
  'What is the work-from-home policy?',
  'What is the domestic hotel reimbursement limit?',
  'How quickly does IT acknowledge a ticket?'
];

export default function WelcomeScreen({ onSelectQuestion, disabled }) {
  return (
    <div className="welcome-screen">
      <div className="welcome-card">
        <h2>Company Knowledge Assistant</h2>
        <p>
          Hello! I&apos;m your Company Knowledge Assistant. Ask me anything about employee
          benefits, leave policies, IT support, expenses, business travel or
          work-from-home guidelines.
        </p>
      </div>

      <div className="suggested-grid">
        {SUGGESTED_QUESTIONS.map((question) => (
          <button
            key={question}
            className="suggested-chip"
            onClick={() => onSelectQuestion(question)}
            disabled={disabled}
          >
            {question}
          </button>
        ))}
      </div>
    </div>
  );
}
