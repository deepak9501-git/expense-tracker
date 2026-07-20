import { useState } from 'react';
import { Link } from 'react-router-dom';
import api from '../api/client';
import { formatCurrency } from '../utils/currency';

export default function BudgetConfirmModal({ budgetInfo, onConfirm, onCancel, onLoanLimitSet, submitting }) {
  const [loanLimit, setLoanLimit] = useState('');
  const [saving, setSaving] = useState(false);
  const [localError, setLocalError] = useState('');

  if (!budgetInfo) return null;

  const {
    scenario,
    code,
    warnings = [],
    overageAmount,
    loanAvailable,
    loanCreditLimit,
    loanOutstanding,
  } = budgetInfo;

  const isLoanLimitRequired = code === 'LOAN_LIMIT_REQUIRED' || scenario === 'LOAN_LIMIT_REQUIRED';
  const isLoanInsufficient = code === 'LOAN_INSUFFICIENT' || scenario === 'LOAN_INSUFFICIENT';

  const handleSaveLimitAndContinue = async () => {
    setLocalError('');
    setSaving(true);
    try {
      await api.put('/loans/limit', { creditLimit: Number(loanLimit) });
      onLoanLimitSet?.();
    } catch (err) {
      setLocalError(err.message);
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="modal-overlay">
      <div className="modal-card">
        {isLoanLimitRequired && (
          <>
            <h3>Loan limit required</h3>
            <p>This expense exceeds your budget. Set a <strong>loan credit limit</strong> first so over-budget spending can be covered automatically.</p>
            <ul className="warning-list">
              {warnings.map((w, i) => <li key={i}>{w}</li>)}
            </ul>
            <label>Loan credit limit (max you can borrow)</label>
            <input
              type="number"
              step="0.01"
              min="0.01"
              value={loanLimit}
              onChange={(e) => setLoanLimit(e.target.value)}
              placeholder="e.g. 10000"
            />
            {localError && <p className="error">{localError}</p>}
            <div className="form-actions">
              <button type="button" className="btn btn-ghost" onClick={onCancel}>Cancel</button>
              <button
                type="button"
                className="btn btn-primary"
                disabled={saving || !loanLimit}
                onClick={handleSaveLimitAndContinue}
              >
                {saving ? 'Saving...' : 'Save limit & continue'}
              </button>
            </div>
            <p className="muted small">Or set it on the <Link to="/loans">Loans</Link> page.</p>
          </>
        )}

        {isLoanInsufficient && (
          <>
            <h3>Not eligible</h3>
            <p>
              This expense needs <strong>{formatCurrency(overageAmount)}</strong> from your loan
              (only the part of <em>this</em> expense that pushes you further over budget).
              Your available loan is <strong>{formatCurrency(loanAvailable)}</strong>.
            </p>
            <ul className="warning-list">
              {warnings.map((w, i) => <li key={i}>{w}</li>)}
            </ul>
            <p className="muted small">
              Loan limit {formatCurrency(loanCreditLimit)} − outstanding {formatCurrency(loanOutstanding ?? 0)} = available {formatCurrency(loanAvailable)}.
              Repay on <Link to="/loans">Loans</Link> or use a smaller amount.
            </p>
            <div className="form-actions">
              <button type="button" className="btn btn-primary" onClick={onCancel}>OK</button>
            </div>
          </>
        )}

        {!isLoanLimitRequired && !isLoanInsufficient && (
          <>
            <h3>Budget exceeded — use loan?</h3>
            <p>
              If you continue, <strong>{formatCurrency(overageAmount)}</strong> will be borrowed for this expense
              (available loan: {formatCurrency(loanAvailable)}).
            </p>
            <ul className="warning-list">
              {warnings.map((w, i) => <li key={i}>{w}</li>)}
            </ul>
            <div className="form-actions">
              <button type="button" className="btn btn-ghost" onClick={onCancel} disabled={submitting}>Cancel</button>
              <button
                type="button"
                className="btn btn-primary"
                disabled={submitting}
                onClick={onConfirm}
              >
                {submitting ? 'Saving…' : 'Confirm expense & add to loan'}
              </button>
            </div>
          </>
        )}
      </div>
    </div>
  );
}
