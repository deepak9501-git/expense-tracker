import { useEffect, useState } from 'react';
import api from '../api/client';

export default function Admin() {
  const [users, setUsers] = useState([]);

  const load = () => api.get('/admin/users').then((r) => setUsers(r.data));

  useEffect(() => { load(); }, []);

  const toggle = async (id, enabled) => {
    await api.patch(`/admin/users/${id}/enabled`, { enabled: !enabled });
    load();
  };

  return (
    <div>
      <h2>Admin — Users</h2>
      <div className="panel">
        <table>
          <thead>
            <tr><th>Name</th><th>Email</th><th>Role</th><th>Status</th><th></th></tr>
          </thead>
          <tbody>
            {users.map((u) => (
              <tr key={u.id}>
                <td>{u.name}</td>
                <td>{u.email}</td>
                <td>{u.role}</td>
                <td>{u.enabled ? 'Active' : 'Disabled'}</td>
                <td>
                  <button type="button" className="btn btn-ghost" onClick={() => toggle(u.id, u.enabled)}>
                    {u.enabled ? 'Disable' : 'Enable'}
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
