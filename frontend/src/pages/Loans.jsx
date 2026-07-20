import { useEffect, useState } from 'react';
import api from '../api/client';
import { formatCurrency } from '../utils/currency';

export default function Loans() {
  const [summary, setSummary] = useState(null);
  const [limit, setLimit] = useState('');
  const [borrow, setBorrow] = useState({ amount: '', description: '' });
  const [repay, setRepay] = useState({ amount: '', description: '' });
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');

  const load = () => {
    api.get('/loans').then((r) => {
      setSummary(r.data);
      setLimit(String(r.data.creditLimit || ''));
    }).catch((err) => setError(err.message));
  };

  useEffect(() => { load(); }, []);

  const saveLimit = async (e) => {
    e.preventDefault();
    setError('');
    setMessage('');
    try {
      await api.put('/loans/limit', { creditLimit: Number(limit) });
      setMessage('Loan credit limit saved.');
      load();
    } catch (err) {
      setError(err.message);
    }
  };

  const doBorrow = async (e) => {
    e.preventDefault();
    setError('');
    setMessage('');
    try {
      await api.post('/loans/borrow', {
        amount: Number(borrow.amount),
        description: borrow.description,
      });
      setBorrow({ amount: '', description: '' });
      setMessage('Loan recorded.');
      load();
    } catch (err) {
      setError(err.message);
    }
  };

  const doRepay = async (e) => {
    e.preventDefault();
    setError('');
    setMessage('');
    try {
      await api.post('/loans/repay', {
        amount: Number(repay.amount),
        description: repay.description,
      });
      setRepay({ amount: '', description: '' });
      setMessage('Repayment recorded.');
      load();
    } catch (err) {
      setError(err.message);
    }
  };

  if (!summary) return <p className="muted">Loading...</p>;

  return (
    <div>
      <h2>Loans</h2>
      <p className="muted">Set a personal loan limit. You cannot borrow beyond available credit.</p>
      {message && <p className="success">{message}</p>}
      {error && <p className="error">{error}</p>}

      <div className="cards">
        <div className="card">
          <span className="label">Credit limit</span>
          <strong>{formatCurrency(summary.creditLimit)}</strong>
        </div>
        <div className="card">
          <span className="label">Outstanding</span>
          <strong>{formatCurrency(summary.outstanding)}</strong>
        </div>
        <div className="card">
          <span className="label">Available</span>
          <strong className={summary.eligible ? '' : 'danger'}>
            {formatCurrency(summary.available)}
          </strong>
        </div>
        <div className="card">
          <span className="label">Status</span>
          <strong>{summary.eligible ? 'Eligible' : 'Not eligible'}</strong>
        </div>
      </div>

      {!summary.eligible && Number(summary.creditLimit) > 0 && (
        <div className="alert alert-warn">You have reached your loan limit. Repay to borrow again.</div>
      )}

      <div className="grid-2">
        <form className="panel form-panel" onSubmit={saveLimit}>
          <h3>Loan credit limit</h3>
          <label>Maximum you can borrow (total)</label>
          <input type="number" step="0.01" min="0" value={limit} onChange={(e) => setLimit(e.target.value)} required />
          <button type="submit" className="btn btn-primary">Save limit</button>
        </form>

        <form className="panel form-panel" onSubmit={doBorrow}>
          <h3>Borrow</h3>
          <label>Amount</label>
          <input type="number" step="0.01" min="0.01" value={borrow.amount}
            onChange={(e) => setBorrow({ ...borrow, amount: e.target.value })} required />
          <label>Description</label>
          <input value={borrow.description} onChange={(e) => setBorrow({ ...borrow, description: e.target.value })} />
          <button type="submit" className="btn btn-primary" disabled={!summary.eligible}>Borrow</button>
        </form>
      </div>

      <form className="panel form-panel" onSubmit={doRepay} style={{ maxWidth: 420 }}>
        <h3>Repay loan</h3>
        <label>Amount</label>
        <input type="number" step="0.01" min="0.01" value={repay.amount}
          onChange={(e) => setRepay({ ...repay, amount: e.target.value })} required />
        <label>Description</label>
        <input value={repay.description} onChange={(e) => setRepay({ ...repay, description: e.target.value })} />
        <button type="submit" className="btn btn-primary">Repay</button>
      </form>

      <div className="panel">
        <h3>Loan history</h3>
        {summary.transactions.length === 0 ? (
          <p className="muted">No loan transactions yet.</p>
        ) : (
          <table>
            <thead>
              <tr><th>Date</th><th>Type</th><th>Amount</th><th>Note</th></tr>
            </thead>
            <tbody>
              {summary.transactions.map((t) => (
                <tr key={t.id}>
                  <td>{new Date(t.createdAt).toLocaleString()}</td>
                  <td>{t.type}</td>
                  <td>{formatCurrency(t.amount)}</td>
                  <td>{t.description || '—'}</td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>
    </div>
  );
}
