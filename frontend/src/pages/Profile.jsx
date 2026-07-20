import { useEffect, useState } from 'react';
import api from '../api/client';
import { useAuth } from '../context/AuthContext';

export default function Profile() {
  const { refreshUser } = useAuth();
  const [profile, setProfile] = useState(null);
  const [form, setForm] = useState({ name: '', lastName: '', phone: '', email: '' });
  const [passwordForm, setPasswordForm] = useState({ currentPassword: '', newPassword: '', confirmPassword: '' });
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  const load = () => {
    api.get('/profile').then((r) => {
      setProfile(r.data);
      setForm({
        name: r.data.name || '',
        lastName: r.data.lastName || '',
        phone: r.data.phone || '',
        email: r.data.email || '',
      });
    });
  };

  useEffect(() => { load(); }, []);

  const handleProfileSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setMessage('');
    try {
      const res = await api.put('/profile', {
        name: form.name,
        lastName: form.lastName,
        phone: form.phone,
      });
      setProfile(res.data);
      refreshUser(res.data);
      setMessage('Profile updated. Alerts will use this phone and your email.');
    } catch (err) {
      setError(err.message);
    }
  };

  const handlePasswordSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setMessage('');
    if (passwordForm.newPassword !== passwordForm.confirmPassword) {
      setError('New passwords do not match');
      return;
    }
    try {
      await api.put('/profile/password', {
        currentPassword: passwordForm.currentPassword,
        newPassword: passwordForm.newPassword,
      });
      setPasswordForm({ currentPassword: '', newPassword: '', confirmPassword: '' });
      setMessage('Password changed successfully.');
    } catch (err) {
      setError(err.message);
    }
  };

  if (!profile) return <p className="muted">Loading profile...</p>;

  return (
    <div>
      <h2>My profile</h2>
      <p className="muted">Email and mobile are used for budget alerts and monthly reports.</p>
      {message && <p className="success">{message}</p>}
      {error && <p className="error">{error}</p>}

      <div className="grid-2">
        <form className="panel form-panel" onSubmit={handleProfileSubmit}>
          <h3>Personal details</h3>
          <label>First name</label>
          <input value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} required />
          <label>Last name</label>
          <input value={form.lastName} onChange={(e) => setForm({ ...form, lastName: e.target.value })} />
          <label>Email (read-only)</label>
          <input value={form.email} disabled />
          <label>Mobile (for SMS alerts)</label>
          <input value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} placeholder="+63..." />
          <button type="submit" className="btn btn-primary">Save profile</button>
        </form>

        <form className="panel form-panel" onSubmit={handlePasswordSubmit}>
          <h3>Change password</h3>
          <label>Current password</label>
          <input type="password" value={passwordForm.currentPassword}
            onChange={(e) => setPasswordForm({ ...passwordForm, currentPassword: e.target.value })} required />
          <label>New password</label>
          <input type="password" value={passwordForm.newPassword} minLength={6}
            onChange={(e) => setPasswordForm({ ...passwordForm, newPassword: e.target.value })} required />
          <label>Confirm new password</label>
          <input type="password" value={passwordForm.confirmPassword}
            onChange={(e) => setPasswordForm({ ...passwordForm, confirmPassword: e.target.value })} required />
          <button type="submit" className="btn btn-primary">Update password</button>
        </form>
      </div>
    </div>
  );
}
