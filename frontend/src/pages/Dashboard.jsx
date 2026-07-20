import { useEffect, useState } from 'react';
import api from '../api/client';
import { formatCurrency } from '../utils/currency';

const now = new Date();

export default function Dashboard() {
  const [year, setYear] = useState(now.getFullYear());
  const [month, setMonth] = useState(now.getMonth() + 1);
  const [summary, setSummary] = useState(null);
  const [error, setError] = useState('');

  useEffect(() => {
    api.get('/dashboard/summary', { params: { year, month } })
      .then((res) => setSummary(res.data))
      .catch((err) => setError(err.message));
  }, [year, month]);

  return (
    <div>
      <div className="page-header">
        <h2>Dashboard</h2>
        <div className="filters">
          <input type="number" value={month} min={1} max={12} onChange={(e) => setMonth(+e.target.value)} />
          <input type="number" value={year} onChange={(e) => setYear(+e.target.value)} />
        </div>
      </div>
      {error && <p className="error">{error}</p>}
      {summary && (
        <>
          <div className="cards">
            <div className="card">
              <span className="label">Total spent</span>
              <strong className={summary.budgetExceeded ? 'danger' : ''}>
                {formatCurrency(summary.totalSpent)}
              </strong>
            </div>
            <div className="card">
              <span className="label">Monthly budget</span>
              <strong>
                {summary.overallBudgetLimit != null
                  ? formatCurrency(summary.overallBudgetLimit)
                  : 'Not set'}
              </strong>
            </div>
            <div className="card">
              <span className="label">Unread alerts</span>
              <strong>{summary.unreadNotifications}</strong>
            </div>
            <div className="card">
              <span className="label">Loan outstanding</span>
              <strong className={Number(summary.loanOutstanding) > 0 ? 'danger' : ''}>
                {formatCurrency(summary.loanOutstanding || 0)}
              </strong>
            </div>
            <div className="card">
              <span className="label">Loan available</span>
              <strong>{formatCurrency(summary.loanAvailable || 0)}</strong>
            </div>
          </div>
          {summary.budgetExceeded && (
            <div className="alert alert-warn">You have exceeded your monthly budget!</div>
          )}
          {Number(summary.loanOutstanding) > 0 && (
            <div className="alert alert-warn">
              Loan outstanding: {formatCurrency(summary.loanOutstanding)}
              {Number(summary.loanCreditLimit) > 0 && (
                <> of {formatCurrency(summary.loanCreditLimit)} limit</>
              )}
              . Repay on the Loans page to free credit.
            </div>
          )}
          <section className="panel">
            <h3>Spending by category</h3>
            {summary.byCategory.length === 0 ? (
              <p className="muted">No expenses this month.</p>
            ) : (
              <table>
                <thead>
                  <tr><th>Category</th><th>Amount</th></tr>
                </thead>
                <tbody>
                  {summary.byCategory.map((c) => (
                    <tr key={c.categoryId}>
                      <td>{c.categoryName}</td>
                      <td>{formatCurrency(c.amount)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            )}
          </section>
        </>
      )}
    </div>
  );
}
