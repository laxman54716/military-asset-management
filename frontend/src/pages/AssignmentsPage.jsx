import React, { useState, useEffect } from 'react';
import { UserCheck, CheckCircle2, AlertCircle } from 'lucide-react';
import api from '../services/api';
import { useAuth } from '../context/AuthContext';
import { StatusBadge } from '../components/StatusBadge';

export function AssignmentsPage() {
  const { user } = useAuth();
  const [bases, setBases] = useState([]);
  const [equipmentTypes, setEquipmentTypes] = useState([]);
  const [basePersonnel, setBasePersonnel] = useState([]);
  const [assignments, setAssignments] = useState([]);
  const [loading, setLoading] = useState(true);
  const [feedback, setFeedback] = useState({ type: '', message: '' });

  const [form, setForm] = useState({
    baseId: user?.baseId || '',
    equipmentTypeId: '',
    personnelName: '',
    quantity: '',
    assignmentDate: new Date().toISOString().split('T')[0],
  });

  useEffect(() => {
    Promise.all([api.get('/bases'), api.get('/equipment-types')])
      .then(([bRes, eRes]) => {
        const bList = bRes.data.data || [];
        const eList = eRes.data.data || [];
        setBases(bList);
        setEquipmentTypes(eList);
        setForm((prev) => ({
          ...prev,
          baseId: prev.baseId || bList[0]?.id || '',
          equipmentTypeId: eList[0]?.id || '',
        }));
      })
      .catch(() => {});
  }, []);

  const loadAssignments = async () => {
    setLoading(true);
    try {
      const res = await api.get('/assignments', { params: { page: 0, size: 25 } });
      setAssignments(res.data.data.content || []);
    } catch (err) {
      setFeedback({ type: 'error', message: err.response?.data?.message || 'Failed to load assignments.' });
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    if (!form.baseId) return;
    api.get('/users/by-base', { params: { baseId: form.baseId } })
      .then((res) => {
        const list = res.data.data || [];
        setBasePersonnel(list);
        setForm((prev) => ({
          ...prev,
          personnelName: list.some((u) => u.fullName === prev.personnelName)
            ? prev.personnelName
            : (list[0]?.fullName || ''),
        }));
      })
      .catch(() => setBasePersonnel([]));
  }, [form.baseId]);

  useEffect(() => {
    loadAssignments();
  }, []);

  const handleAssign = async (e) => {
    e.preventDefault();
    setFeedback({ type: '', message: '' });

    const qty = parseInt(form.quantity, 10);
    if (!qty || qty <= 0) {
      setFeedback({ type: 'error', message: 'Quantity must be greater than zero.' });
      return;
    }

    try {
      const res = await api.post('/assignments', {
        baseId: Number(form.baseId),
        equipmentTypeId: Number(form.equipmentTypeId),
        personnelName: form.personnelName.trim(),
        quantity: qty,
        assignmentDate: form.assignmentDate,
      });
      setFeedback({ type: 'success', message: `Assignment ${res.data.data.assignmentReference} recorded.` });
      setForm((prev) => ({ ...prev, personnelName: '', quantity: '' }));
      loadAssignments();
    } catch (err) {
      setFeedback({ type: 'error', message: err.response?.data?.message || 'Failed to create assignment.' });
    }
  };

  const handleMarkReturned = async (id) => {
    setFeedback({ type: '', message: '' });
    try {
      await api.put(`/assignments/${id}`, {
        status: 'RETURNED',
        returnDate: new Date().toISOString().split('T')[0],
      });
      setFeedback({ type: 'success', message: 'Asset marked as RETURNED.' });
      loadAssignments();
    } catch (err) {
      setFeedback({ type: 'error', message: err.response?.data?.message || 'Failed to update assignment.' });
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-xl font-semibold text-[#17243A]">Personnel Assignments</h1>
        <p className="text-xs text-[#475569]">
          Track assets temporarily issued to personnel. Active assignments are tracked separately from physical expenditures.
        </p>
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

      <form onSubmit={handleAssign} className="bg-white border border-slate-200 rounded-md p-5 space-y-4">
        <div className="flex items-center gap-2 text-sm font-semibold text-[#17243A]">
          <UserCheck className="w-4 h-4" />
          <span>Assign Asset to Personnel</span>
        </div>
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
          <div>
            <label className="block text-xs font-medium text-[#17243A] mb-1">Base *</label>
            <select
              value={form.baseId}
              disabled={user?.role !== 'ADMIN'}
              onChange={(e) => setForm({ ...form, baseId: e.target.value })}
              className="w-full px-3 py-2 text-xs border border-slate-300 rounded bg-white disabled:bg-slate-100"
              required
            >
              {bases.map((b) => <option key={b.id} value={b.id}>{b.baseName}</option>)}
            </select>
          </div>
          <div>
            <label className="block text-xs font-medium text-[#17243A] mb-1">Equipment Type *</label>
            <select
              value={form.equipmentTypeId}
              onChange={(e) => setForm({ ...form, equipmentTypeId: e.target.value })}
              className="w-full px-3 py-2 text-xs border border-slate-300 rounded bg-white"
              required
            >
              {equipmentTypes.map((eq) => <option key={eq.id} value={eq.id}>{eq.equipmentName}</option>)}
            </select>
          </div>
          <div>
            <label className="block text-xs font-medium text-[#17243A] mb-1">Personnel Name *</label>
            <select
              value={form.personnelName}
              onChange={(e) => setForm({ ...form, personnelName: e.target.value })}
              className="w-full px-3 py-2 text-xs border border-slate-300 rounded bg-white"
              required
            >
              {basePersonnel.length === 0 ? (
                <option value="">No active personnel in selected base</option>
              ) : (
                basePersonnel.map((person) => (
                  <option key={person.id} value={person.fullName}>
                    {person.fullName} ({person.role.replace('_', ' ')})
                  </option>
                ))
              )}
            </select>
          </div>
          <div>
            <label className="block text-xs font-medium text-[#17243A] mb-1">Quantity *</label>
            <input
              type="number"
              min="1"
              value={form.quantity}
              onChange={(e) => setForm({ ...form, quantity: e.target.value })}
              className="w-full px-3 py-2 text-xs border border-slate-300 rounded"
              required
            />
          </div>
          <div>
            <label className="block text-xs font-medium text-[#17243A] mb-1">Assignment Date *</label>
            <input
              type="date"
              value={form.assignmentDate}
              onChange={(e) => setForm({ ...form, assignmentDate: e.target.value })}
              className="w-full px-3 py-2 text-xs border border-slate-300 rounded"
              required
            />
          </div>
        </div>
        <div className="flex justify-end">
          <button type="submit" className="px-4 py-2 bg-[#17243A] hover:bg-[#223452] text-white text-xs font-medium rounded cursor-pointer">
            Record Assignment
          </button>
        </div>
      </form>

      <div className="bg-white border border-slate-200 rounded-md overflow-x-auto">
        <table className="w-full text-left text-xs">
          <thead className="bg-[#F5F7FA] text-[#475569] border-b border-slate-200">
            <tr>
              <th className="px-3 py-2.5 font-semibold">Reference</th>
              <th className="px-3 py-2.5 font-semibold">Base</th>
              <th className="px-3 py-2.5 font-semibold">Personnel</th>
              <th className="px-3 py-2.5 font-semibold">Equipment</th>
              <th className="px-3 py-2.5 font-semibold text-right">Qty</th>
              <th className="px-3 py-2.5 font-semibold">Assigned Date</th>
              <th className="px-3 py-2.5 font-semibold">Return Date</th>
              <th className="px-3 py-2.5 font-semibold">Status</th>
              <th className="px-3 py-2.5 font-semibold text-right">Action</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-200">
            {loading ? (
              <tr><td colSpan={9} className="px-4 py-8 text-center text-[#475569]">Loading assignments...</td></tr>
            ) : assignments.length > 0 ? (
              assignments.map((a) => (
                <tr key={a.id} className="hover:bg-slate-50">
                  <td className="px-3 py-2.5 font-mono text-[11px]">{a.assignmentReference}</td>
                  <td className="px-3 py-2.5">{a.baseName}</td>
                  <td className="px-3 py-2.5 font-medium text-[#17243A]">{a.personnelName}</td>
                  <td className="px-3 py-2.5">{a.equipmentName}</td>
                  <td className="px-3 py-2.5 text-right font-semibold">{a.quantity}</td>
                  <td className="px-3 py-2.5 text-[#475569]">{a.assignmentDate}</td>
                  <td className="px-3 py-2.5 text-[#475569]">{a.returnDate || '—'}</td>
                  <td className="px-3 py-2.5"><StatusBadge status={a.status} /></td>
                  <td className="px-3 py-2.5 text-right">
                    {a.status === 'ASSIGNED' && (
                      <button
                        onClick={() => handleMarkReturned(a.id)}
                        className="px-2.5 py-1 text-[11px] font-medium bg-emerald-700 hover:bg-emerald-800 text-white rounded cursor-pointer"
                      >
                        Mark Returned
                      </button>
                    )}
                  </td>
                </tr>
              ))
            ) : (
              <tr><td colSpan={9} className="px-4 py-8 text-center text-[#475569]">No assignment records found.</td></tr>
            )}
          </tbody>
        </table>
      </div>
    </div>
  );
}
