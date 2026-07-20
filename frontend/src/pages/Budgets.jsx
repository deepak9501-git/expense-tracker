import { useEffect, useState } from 'react';
import api from '../api/client';
import { formatCurrency } from '../utils/currency';

const now = new Date();

export default function Budgets() {
  const [year, setYear] = useState(now.getFullYear());
  const [month, setMonth] = useState(now.getMonth() + 1);
  const [budgets, setBudgets] = useState([]);
  const [categories, setCategories] = useState([]);
  const [form, setForm] = useState({
    year: now.getFullYear(),
    month: now.getMonth() + 1,
    categoryId: '',
    limitAmount: '',
  });
  const [error, setError] = useState('');

  const load = () => {
    api.get('/budgets', { params: { year, month } }).then((r) => setBudgets(r.data));
    api.get('/categories').then((r) => setCategories(r.data));
  };

  useEffect(() => { load(); }, [year, month]);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    try {
      await api.post('/budgets', {
        year: form.year,
        month: form.month,
        categoryId: form.categoryId ? Number(form.categoryId) : null,
        limitAmount: Number(form.limitAmount),
      });
      setForm({ ...form, limitAmount: '' });
      load();
    } catch (err) {
      setError(err.message);
    }
  };

  return (
    <div>
      <h2>Budgets</h2>
      <div className="filters">
        <input type="number" value={month} min={1} max={12} onChange={(e) => setMonth(+e.target.value)} />
        <input type="number" value={year} onChange={(e) => setYear(+e.target.value)} />
      </div>
      <form className="panel form-panel" onSubmit={handleSubmit}>
        <h3>Set budget limit</h3>
        <div className="row">
          <div>
            <label>Year</label>
            <input type="number" value={form.year} onChange={(e) => setForm({ ...form, year: +e.target.value })} />
          </div>
          <div>
            <label>Month</label>
            <input type="number" value={form.month} min={1} max={12} onChange={(e) => setForm({ ...form, month: +e.target.value })} />
          </div>
        </div>
        <label>Category (empty = overall monthly)</label>
        <select value={form.categoryId} onChange={(e) => setForm({ ...form, categoryId: e.target.value })}>
          <option value="">Overall</option>
          {categories.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
        </select>
        <label>Limit amount</label>
        <input type="number" step="0.01" value={form.limitAmount} onChange={(e) => setForm({ ...form, limitAmount: e.target.value })} required />
        {error && <p className="error">{error}</p>}
        <button type="submit" className="btn btn-primary">Save budget</button>
      </form>
      <div className="panel">
        <table>
          <thead>
            <tr><th>Category</th><th>Limit</th><th>Spent</th><th>Status</th></tr>
          </thead>
          <tbody>
            {budgets.map((b) => (
              <tr key={b.id}>
                <td>{b.categoryName}</td>
                <td>{formatCurrency(b.limitAmount)}</td>
                <td>{formatCurrency(b.spentAmount)}</td>
                <td>{b.exceeded ? <span className="badge danger">Exceeded</span> : <span className="badge ok">OK</span>}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
