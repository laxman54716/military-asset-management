import React, { useState, useEffect } from 'react';
import api from '../services/api';

export function AuditLogsPage() {
  const [logs, setLogs] = useState([]);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [entityType, setEntityType] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadLogs = async (targetPage = page) => {
    setLoading(true);
    setError('');
    try {
      const params = {
        page: targetPage,
        size: 15,
        ...(entityType ? { entityType } : {}),
      };
      const res = await api.get('/audit-logs', { params });
      setLogs(res.data.data.content || []);
      setTotalPages(res.data.data.totalPages || 0);
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to load audit logs.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadLogs(0);
    setPage(0);
  }, [entityType]);

  return (
    <div className="space-y-5">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2">
        <div>
          <h1 className="text-xl font-semibold text-[#17243A]">Audit Logs</h1>
          <p className="text-xs text-[#475569]">Immutable chronological ledger of authentication, inventory, and administrative events.</p>
        </div>
        <select
          value={entityType}
          onChange={(e) => setEntityType(e.target.value)}
          className="px-3 py-1.5 text-xs border border-slate-300 rounded bg-white"
        >
          <option value="">All Entity Types</option>
          <option value="AUTH">AUTH</option>
          <option value="PURCHASE">PURCHASE</option>
          <option value="TRANSFER">TRANSFER</option>
          <option value="ASSIGNMENT">ASSIGNMENT</option>
          <option value="EXPENDITURE">EXPENDITURE</option>
          <option value="USER">USER</option>
        </select>
      </div>

      {error && <div className="p-3 bg-red-50 border border-red-200 rounded text-xs text-red-800">{error}</div>}

      <div className="bg-white border border-slate-200 rounded-md overflow-hidden">
        <div className="overflow-x-auto">
          <table className="w-full text-left text-xs">
            <thead className="bg-[#F5F7FA] text-[#475569] border-b border-slate-200">
              <tr>
                <th className="px-3 py-2.5 font-semibold">Timestamp</th>
                <th className="px-3 py-2.5 font-semibold">User</th>
                <th className="px-3 py-2.5 font-semibold">Action</th>
                <th className="px-3 py-2.5 font-semibold">Entity</th>
                <th className="px-3 py-2.5 font-semibold">Base</th>
                <th className="px-3 py-2.5 font-semibold">Description</th>
                <th className="px-3 py-2.5 font-semibold">IP</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-200">
              {loading ? (
                <tr><td colSpan={7} className="px-4 py-8 text-center text-[#475569]">Loading audit trail...</td></tr>
              ) : logs.length > 0 ? (
                logs.map((l) => (
                  <tr key={l.id} className="hover:bg-slate-50">
                    <td className="px-3 py-2.5 text-[#475569] whitespace-nowrap">
                      {new Date(l.createdAt).toLocaleString()}
                    </td>
                    <td className="px-3 py-2.5 font-medium text-[#17243A]">{l.userName}</td>
                    <td className="px-3 py-2.5 font-mono text-[11px] text-[#17243A]">{l.action}</td>
                    <td className="px-3 py-2.5 text-[#475569]">{l.entityType}</td>
                    <td className="px-3 py-2.5 text-[#475569]">{l.baseName}</td>
                    <td className="px-3 py-2.5 text-[#17243A] max-w-md">{l.description}</td>
                    <td className="px-3 py-2.5 font-mono text-[11px] text-[#475569]">{l.ipAddress || '—'}</td>
                  </tr>
                ))
              ) : (
                <tr><td colSpan={7} className="px-4 py-8 text-center text-[#475569]">No audit entries found.</td></tr>
              )}
            </tbody>
          </table>
        </div>

        {totalPages > 1 && (
          <div className="px-4 py-3 border-t border-slate-200 flex items-center justify-between text-xs">
            <span className="text-[#475569]">Page {page + 1} of {totalPages}</span>
            <div className="flex gap-2">
              <button
                disabled={page === 0}
                onClick={() => { setPage(page - 1); loadLogs(page - 1); }}
                className="px-3 py-1 border border-slate-300 rounded disabled:opacity-50 cursor-pointer"
              >
                Previous
              </button>
              <button
                disabled={page + 1 >= totalPages}
                onClick={() => { setPage(page + 1); loadLogs(page + 1); }}
                className="px-3 py-1 border border-slate-300 rounded disabled:opacity-50 cursor-pointer"
              >
                Next
              </button>
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
