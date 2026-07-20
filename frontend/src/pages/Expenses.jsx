import { useEffect, useState } from 'react';
import api from '../api/client';
import BudgetConfirmModal from '../components/BudgetConfirmModal';
import { formatCurrency } from '../utils/currency';

const paymentMethods = ['CASH', 'CARD', 'UPI', 'BANK_TRANSFER', 'OTHER'];

export default function Expenses() {
  const [categories, setCategories] = useState([]);
  const [expenses, setExpenses] = useState([]);
  const [form, setForm] = useState({
    categoryId: '',
    amount: '',
    expenseDate: new Date().toISOString().slice(0, 10),
    description: '',
    paymentMethod: 'CASH',
  });
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [editingId, setEditingId] = useState(null);
  const [budgetInfo, setBudgetInfo] = useState(null);
  const [pendingPayload, setPendingPayload] = useState(null);
  const [submitting, setSubmitting] = useState(false);

  const load = () => {
    api.get('/categories').then((r) => {
      setCategories(r.data);
      if (!form.categoryId && r.data.length) {
        setForm((f) => ({ ...f, categoryId: String(r.data[0].id) }));
      }
    });
    api.get('/expenses', { params: { page: 0, size: 50 } })
      .then((r) => setExpenses(r.data.content || r.data))
      .catch((err) => setError(err.message));
  };

  useEffect(() => { load(); }, []);

  const handleChange = (e) => setForm({ ...form, [e.target.name]: e.target.value });

  const resetForm = () => {
    setEditingId(null);
    setForm({
      categoryId: categories[0] ? String(categories[0].id) : '',
      amount: '',
      expenseDate: new Date().toISOString().slice(0, 10),
      description: '',
      paymentMethod: 'CASH',
    });
  };

  const submitExpense = async (payload, confirmExceed = false) => {
    const body = { ...payload, confirmExceed };
    let res;
    if (editingId) {
      res = await api.put(`/expenses/${editingId}`, body);
    } else {
      res = await api.post('/expenses', body);
    }
    resetForm();
    setBudgetInfo(null);
    setPendingPayload(null);
    if (res.data.loanBorrowed && Number(res.data.loanBorrowed) > 0) {
      setSuccess(`Expense saved. ${formatCurrency(res.data.loanBorrowed)} was added to your loan automatically.`);
    } else {
      setSuccess('Expense saved.');
    }
    load();
  };

  const trySubmit = async (payload, confirmExceed = false) => {
    if (submitting) return;
    setError('');
    setSuccess('');
    setSubmitting(true);
    try {
      await submitExpense(payload, confirmExceed);
    } catch (err) {
      if (err.budgetInfo) {
        setBudgetInfo(err.budgetInfo);
        setPendingPayload(payload);
        return;
      }
      setError(err.message);
    } finally {
      setSubmitting(false);
    }
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (submitting) return;
    const payload = {
      ...form,
      categoryId: Number(form.categoryId),
      amount: Number(form.amount),
    };
    await trySubmit(payload, false);
  };

  const handleBudgetConfirm = async () => {
    if (!pendingPayload || submitting) return;
    setBudgetInfo(null);
    await trySubmit(pendingPayload, true);
  };

  const handleLoanLimitSet = async () => {
    if (submitting) return;
    setBudgetInfo(null);
    if (pendingPayload) {
      await trySubmit(pendingPayload, false);
    }
  };

  const handleEdit = (exp) => {
    setEditingId(exp.id);
    setForm({
      categoryId: String(exp.categoryId),
      amount: String(exp.amount),
      expenseDate: exp.expenseDate,
      description: exp.description || '',
      paymentMethod: exp.paymentMethod,
    });
  };

  const handleDelete = async (id) => {
    if (!window.confirm('Delete this expense? Any linked loan amount will be reversed.')) return;
    setError('');
    try {
      await api.delete(`/expenses/${id}`);
      setSuccess('Expense deleted. Linked loan amount was adjusted if applicable.');
      load();
    } catch (err) {
      setError(err.message);
    }
  };

  return (
    <div>
      <h2>Expenses</h2>
      <BudgetConfirmModal
        budgetInfo={budgetInfo}
        submitting={submitting}
        onConfirm={handleBudgetConfirm}
        onCancel={() => { if (!submitting) { setBudgetInfo(null); setPendingPayload(null); } }}
        onLoanLimitSet={handleLoanLimitSet}
      />
      {success && <p className="success">{success}</p>}
      <div className="grid-2">
        <form className="panel form-panel" onSubmit={handleSubmit}>
          <h3>{editingId ? 'Edit expense' : 'Add expense'}</h3>
          <label>Category</label>
          <select name="categoryId" value={form.categoryId} onChange={handleChange} required disabled={submitting}>
            {categories.map((c) => (
              <option key={c.id} value={c.id}>{c.name}</option>
            ))}
          </select>
          <label>Amount</label>
          <input name="amount" type="number" step="0.01" min="0.01" value={form.amount} onChange={handleChange} required disabled={submitting} />
          <label>Date</label>
          <input name="expenseDate" type="date" value={form.expenseDate} onChange={handleChange} required disabled={submitting} />
          <label>Payment method</label>
          <select name="paymentMethod" value={form.paymentMethod} onChange={handleChange} disabled={submitting}>
            {paymentMethods.map((m) => <option key={m} value={m}>{m}</option>)}
          </select>
          <label>Description</label>
          <input name="description" value={form.description} onChange={handleChange} disabled={submitting} />
          {error && <p className="error">{error}</p>}
          <div className="form-actions">
            <button type="submit" className="btn btn-primary" disabled={submitting}>
              {submitting ? 'Saving…' : (editingId ? 'Update' : 'Add')}
            </button>
            {editingId && (
              <button type="button" className="btn btn-ghost" onClick={resetForm} disabled={submitting}>Cancel</button>
            )}
          </div>
        </form>
        <div className="panel">
          <h3>History</h3>
          <table>
            <thead>
              <tr><th>Date</th><th>Category</th><th>Amount</th><th>Loan</th><th></th></tr>
            </thead>
            <tbody>
              {expenses.map((exp) => (
                <tr key={exp.id}>
                  <td>{exp.expenseDate}</td>
                  <td>{exp.categoryName}</td>
                  <td>{formatCurrency(exp.amount)}</td>
                  <td>{exp.loanBorrowed && Number(exp.loanBorrowed) > 0
                    ? formatCurrency(exp.loanBorrowed) : '—'}</td>
                  <td className="actions">
                    <button type="button" className="link" onClick={() => handleEdit(exp)}>Edit</button>
                    <button type="button" className="link danger" onClick={() => handleDelete(exp.id)}>Del</button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}
