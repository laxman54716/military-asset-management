import React, { useState, useEffect } from 'react';
import { UserPlus, CheckCircle2, AlertCircle } from 'lucide-react';
import api from '../services/api';
import { StatusBadge } from '../components/StatusBadge';

export function UsersPage() {
  const [users, setUsers] = useState([]);
  const [bases, setBases] = useState([]);
  const [loading, setLoading] = useState(true);
  const [feedback, setFeedback] = useState({ type: '', message: '' });

  const [form, setForm] = useState({
    fullName: '',
    email: '',
    password: '',
    role: 'LOGISTICS_OFFICER',
    baseId: '',
  });

  const loadData = async () => {
    setLoading(true);
    try {
      const [uRes, bRes] = await Promise.all([api.get('/users'), api.get('/bases')]);
      setUsers(uRes.data.data || []);
      const bList = bRes.data.data || [];
      setBases(bList);
      if (!form.baseId && bList.length > 0) {
        setForm((prev) => ({ ...prev, baseId: bList[0].id }));
      }
    } catch (err) {
      setFeedback({ type: 'error', message: err.response?.data?.message || 'Failed to load users.' });
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, []);

  const handleCreateUser = async (e) => {
    e.preventDefault();
    setFeedback({ type: '', message: '' });
    try {
      await api.post('/users', {
        fullName: form.fullName.trim(),
        email: form.email.trim(),
        password: form.password,
        role: form.role,
        baseId: form.role === 'ADMIN' ? null : Number(form.baseId),
      });
      setFeedback({ type: 'success', message: `User ${form.email} created.` });
      setForm((prev) => ({ ...prev, fullName: '', email: '', password: '' }));
      loadData();
    } catch (err) {
      setFeedback({ type: 'error', message: err.response?.data?.message || 'Failed to create user.' });
    }
  };

  const toggleActive = async (u) => {
    try {
      await api.put(`/users/${u.id}`, { active: !u.active });
      setFeedback({ type: 'success', message: `Updated status for ${u.email}.` });
      loadData();
    } catch (err) {
      setFeedback({ type: 'error', message: err.response?.data?.message || 'Failed to update user.' });
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-xl font-semibold text-[#17243A]">User Management</h1>
        <p className="text-xs text-[#475569]">Provision role-scoped accounts and manage base assignments.</p>
      </div>

      {feedback.message && (
        <div className={`p-3 border rounded text-xs flex items-center gap-2 ${
          feedback.type === 'success'
            ? 'bg-emerald-50 border-emerald-200 text-emerald-800'
            : 'bg-red-50 border-red-200 text-red-800'
        }`}>
          {feedback.type === 'success' ? <CheckCircle2 className="w-4 h-4 shrink-0" /> : <AlertCircle className="w-4 h-4 shrink-0" />}
          <span>{feedback.message}</span>
        </div>
      )}

      <form onSubmit={handleCreateUser} className="bg-white border border-slate-200 rounded-md p-5 space-y-4">
        <div className="flex items-center gap-2 text-sm font-semibold text-[#17243A]">
          <UserPlus className="w-4 h-4" />
          <span>Create User Account</span>
        </div>
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-3">
          <input
            type="text"
            value={form.fullName}
            onChange={(e) => setForm({ ...form, fullName: e.target.value })}
            placeholder="Full Name *"
            className="px-3 py-2 text-xs border border-slate-300 rounded"
            required
          />
          <input
            type="email"
            value={form.email}
            onChange={(e) => setForm({ ...form, email: e.target.value })}
            placeholder={
              form.role === 'ADMIN'
                ? 'admin@assetmanager.demo'
                : form.role === 'BASE_COMMANDER'
                ? 'commander.<base>@assetmanager.demo'
                : 'officer-<name>.<base>@assetmanager.demo'
            }
            className="px-3 py-2 text-xs border border-slate-300 rounded"
            required
          />
          <input
            type="password"
            minLength={6}
            value={form.password}
            onChange={(e) => setForm({ ...form, password: e.target.value })}
            placeholder="Temp Password (min 6) *"
            className="px-3 py-2 text-xs border border-slate-300 rounded"
            required
          />
          <select
            value={form.role}
            onChange={(e) => setForm({ ...form, role: e.target.value })}
            className="px-3 py-2 text-xs border border-slate-300 rounded bg-white"
          >
            <option value="ADMIN">ADMIN</option>
            <option value="BASE_COMMANDER">BASE COMMANDER</option>
            <option value="LOGISTICS_OFFICER">LOGISTICS OFFICER</option>
          </select>
          <select
            value={form.baseId}
            disabled={form.role === 'ADMIN'}
            onChange={(e) => setForm({ ...form, baseId: e.target.value })}
            className="px-3 py-2 text-xs border border-slate-300 rounded bg-white disabled:bg-slate-100"
          >
            {form.role === 'ADMIN' && <option value="">Global (All Bases)</option>}
            {bases.map((b) => <option key={b.id} value={b.id}>{b.baseName}</option>)}
          </select>
        </div>
        <div className="flex justify-end">
          <button type="submit" className="px-4 py-2 bg-[#17243A] hover:bg-[#223452] text-white text-xs font-medium rounded cursor-pointer">
            Create User
          </button>
        </div>
      </form>

      <div className="bg-white border border-slate-200 rounded-md overflow-x-auto">
        <table className="w-full text-left text-xs">
          <thead className="bg-[#F5F7FA] text-[#475569] border-b border-slate-200">
            <tr>
              <th className="px-3 py-2.5 font-semibold">Name</th>
              <th className="px-3 py-2.5 font-semibold">Email</th>
              <th className="px-3 py-2.5 font-semibold">Role</th>
              <th className="px-3 py-2.5 font-semibold">Assigned Base</th>
              <th className="px-3 py-2.5 font-semibold">Status</th>
              <th className="px-3 py-2.5 font-semibold text-right">Action</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-200">
            {loading ? (
              <tr><td colSpan={6} className="px-4 py-8 text-center text-[#475569]">Loading users...</td></tr>
            ) : users.map((u) => (
              <tr key={u.id} className="hover:bg-slate-50">
                <td className="px-3 py-2.5 font-medium text-[#17243A]">{u.fullName}</td>
                <td className="px-3 py-2.5 text-[#475569]">{u.email}</td>
                <td className="px-3 py-2.5 font-mono text-[11px]">{u.role}</td>
                <td className="px-3 py-2.5 text-[#475569]">{u.baseName || 'All Bases'}</td>
                <td className="px-3 py-2.5"><StatusBadge status={u.active ? 'ACTIVE' : 'INACTIVE'} /></td>
                <td className="px-3 py-2.5 text-right">
                  <button
                    onClick={() => toggleActive(u)}
                    className="px-2.5 py-1 text-[11px] border border-slate-300 rounded hover:bg-slate-100 cursor-pointer"
                  >
                    {u.active ? 'Deactivate' : 'Activate'}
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
