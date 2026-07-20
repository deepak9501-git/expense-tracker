import { useEffect, useState } from 'react';
import api, { downloadFile } from '../api/client';
import { formatCurrency } from '../utils/currency';

const now = new Date();
const lastMonth = new Date(now.getFullYear(), now.getMonth() - 1, 1);

export default function Reports() {
  const [reports, setReports] = useState([]);
  const [year, setYear] = useState(lastMonth.getFullYear());
  const [month, setMonth] = useState(lastMonth.getMonth() + 1);
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');
  const [downloading, setDownloading] = useState(false);

  const load = () => api.get('/reports').then((r) => setReports(r.data));

  useEffect(() => { load(); }, []);

  const csvFilename = (y, m) => `expense-report-${y}-${String(m).padStart(2, '0')}.csv`;

  const downloadCsvForPeriod = async (y, m) => {
    setError('');
    setDownloading(true);
    try {
      await downloadFile(`/reports/export/csv?year=${y}&month=${m}`, csvFilename(y, m));
      setMessage(`CSV downloaded for ${m}/${y}.`);
    } catch (err) {
      setError(err.message);
    } finally {
      setDownloading(false);
    }
  };

  const generate = async () => {
    setError('');
    setMessage('');
    try {
      await api.post('/reports/generate', null, { params: { year, month } });
      setMessage('Report generated! Check notifications (and your inbox if email is enabled).');
      load();
    } catch (err) {
      setError(err.message);
    }
  };

  return (
    <div>
      <h2>Monthly reports</h2>
      <div className="panel form-panel">
        <h3>Generate report</h3>
        <div className="row">
          <input type="number" value={month} min={1} max={12} onChange={(e) => setMonth(+e.target.value)} title="Month" />
          <input type="number" value={year} onChange={(e) => setYear(+e.target.value)} title="Year" />
          <button type="button" className="btn btn-primary" onClick={generate}>
            Generate &amp; notify
          </button>
          <button
            type="button"
            className="btn btn-ghost"
            disabled={downloading}
            onClick={() => downloadCsvForPeriod(year, month)}
          >
            {downloading ? 'Downloading…' : 'Download CSV'}
          </button>
        </div>
        <p className="muted">
          <strong>Generate &amp; notify</strong> saves the report and sends in-app + email/SMS alerts.
          <strong> Download CSV</strong> exports all expenses for that month as a spreadsheet file (no notification).
        </p>
        {message && <p className="success">{message}</p>}
        {error && <p className="error">{error}</p>}
      </div>
      <div className="panel">
        <h3>Report history</h3>
        {reports.length === 0 ? (
          <p className="muted">No reports yet.</p>
        ) : (
          reports.map((r) => (
            <details key={r.id} className="report-item">
              <summary>
                {r.month}/{r.year} — {formatCurrency(r.totalAmount)} — {new Date(r.generatedAt).toLocaleString()}
                {' '}
                <button
                  type="button"
                  className="link"
                  onClick={(e) => {
                    e.preventDefault();
                    downloadCsvForPeriod(r.year, r.month);
                  }}
                >
                  CSV
                </button>
              </summary>
              <pre>{JSON.stringify(JSON.parse(r.summaryJson), null, 2)}</pre>
            </details>
          ))
        )}
      </div>
    </div>
  );
}
