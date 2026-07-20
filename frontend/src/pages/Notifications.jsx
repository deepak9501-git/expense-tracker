import { useEffect, useState } from 'react';
import api from '../api/client';

export default function Notifications() {
  const [items, setItems] = useState([]);

  const load = () => api.get('/notifications').then((r) => setItems(r.data));

  useEffect(() => { load(); }, []);

  const markRead = async (id) => {
    await api.patch(`/notifications/${id}/read`);
    load();
  };

  return (
    <div>
      <h2>Notifications</h2>
      <div className="panel">
        {items.length === 0 ? (
          <p className="muted">No notifications yet. Exceed a budget or generate a report to see alerts.</p>
        ) : (
          <ul className="notif-list">
            {items.map((n) => (
              <li key={n.id} className={n.read ? 'read' : ''}>
                <div>
                  <span className="badge">{n.type}</span>
                  <p>{n.message}</p>
                  <small>{new Date(n.createdAt).toLocaleString()}</small>
                </div>
                {!n.read && (
                  <button type="button" className="btn btn-ghost" onClick={() => markRead(n.id)}>Mark read</button>
                )}
              </li>
            ))}
          </ul>
        )}
      </div>
    </div>
  );
}
