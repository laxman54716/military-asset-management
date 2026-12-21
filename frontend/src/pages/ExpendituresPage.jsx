import React, { useState, useEffect } from 'react';
import { Flame, CheckCircle2, AlertCircle } from 'lucide-react';
import api from '../services/api';
import { useAuth } from '../context/AuthContext';

export function ExpendituresPage() {
  const { user } = useAuth();
  const [bases, setBases] = useState([]);
  const [equipmentTypes, setEquipmentTypes] = useState([]);
  const [expenditures, setExpenditures] = useState([]);
  const [loading, setLoading] = useState(true);
  const [feedback, setFeedback] = useState({ type: '', message: '' });

  const [form, setForm] = useState({
    baseId: user?.baseId || '',
    equipmentTypeId: '',
    quantity: '',
    expenditureDate: new Date().toISOString().split('T')[0],
    reason: '',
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

  const loadExpenditures = async () => {
    setLoading(true);
    try {
      const res = await api.get('/expenditures', { params: { page: 0, size: 25 } });
      setExpenditures(res.data.data.content || []);
    } catch (err) {
      setFeedback({ type: 'error', message: err.response?.data?.message || 'Failed to load expenditures.' });
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadExpenditures();
  }, []);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setFeedback({ type: '', message: '' });
    const qty = parseInt(form.quantity, 10);
    if (!qty || qty <= 0) {
      setFeedback({ type: 'error', message: 'Expenditure quantity must be greater than zero.' });
      return;
    }

    try {
      const res = await api.post('/expenditures', {
        baseId: Number(form.baseId),
        equipmentTypeId: Number(form.equipmentTypeId),
        quantity: qty,
        expenditureDate: form.expenditureDate,
        reason: form.reason.trim(),
      });
      setFeedback({ type: 'success', message: `Expenditure ${res.data.data.expenditureReference} recorded.` });
      setForm((prev) => ({ ...prev, quantity: '', reason: '' }));
      loadExpenditures();
    } catch (err) {
      setFeedback({ type: 'error', message: err.response?.data?.message || 'Failed to record expenditure.' });
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-xl font-semibold text-[#17243A]">Asset Expenditures</h1>
        <p className="text-xs text-[#475569]">
          Record consumed or expended inventory. Expenditures permanently reduce the base&apos;s closing balance.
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

      <form onSubmit={handleSubmit} className="bg-white border border-slate-200 rounded-md p-5 space-y-4">
        <div className="flex items-center gap-2 text-sm font-semibold text-[#17243A]">
          <Flame className="w-4 h-4" />
          <span>Record Expenditure</span>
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
            <label className="block text-xs font-medium text-[#17243A] mb-1">Expenditure Date *</label>
            <input
              type="date"
              value={form.expenditureDate}
              onChange={(e) => setForm({ ...form, expenditureDate: e.target.value })}
              className="w-full px-3 py-2 text-xs border border-slate-300 rounded"
              required
            />
          </div>
          <div className="sm:col-span-2">
            <label className="block text-xs font-medium text-[#17243A] mb-1">Reason *</label>
            <input
              type="text"
              value={form.reason}
              onChange={(e) => setForm({ ...form, reason: e.target.value })}
              placeholder="e.g. Scheduled training drill consumption"
              className="w-full px-3 py-2 text-xs border border-slate-300 rounded"
              required
            />
          </div>
        </div>
        <div className="flex justify-end">
          <button type="submit" className="px-4 py-2 bg-[#17243A] hover:bg-[#223452] text-white text-xs font-medium rounded cursor-pointer">
            Save Expenditure
          </button>
        </div>
      </form>

      <div className="bg-white border border-slate-200 rounded-md overflow-x-auto">
        <table className="w-full text-left text-xs">
          <thead className="bg-[#F5F7FA] text-[#475569] border-b border-slate-200">
            <tr>
              <th className="px-3 py-2.5 font-semibold">Reference</th>
              <th className="px-3 py-2.5 font-semibold">Date</th>
              <th className="px-3 py-2.5 font-semibold">Base</th>
              <th className="px-3 py-2.5 font-semibold">Equipment</th>
              <th className="px-3 py-2.5 font-semibold text-right">Qty</th>
              <th className="px-3 py-2.5 font-semibold">Reason</th>
              <th className="px-3 py-2.5 font-semibold">Recorded By</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-200">
            {loading ? (
              <tr><td colSpan={7} className="px-4 py-8 text-center text-[#475569]">Loading expenditures...</td></tr>
            ) : expenditures.length > 0 ? (
              expenditures.map((ex) => (
                <tr key={ex.id} className="hover:bg-slate-50">
                  <td className="px-3 py-2.5 font-mono text-[11px]">{ex.expenditureReference}</td>
                  <td className="px-3 py-2.5 text-[#475569]">{ex.expenditureDate}</td>
                  <td className="px-3 py-2.5">{ex.baseName}</td>
                  <td className="px-3 py-2.5">{ex.equipmentName}</td>
                  <td className="px-3 py-2.5 text-right font-semibold text-red-800">-{ex.quantity}</td>
                  <td className="px-3 py-2.5 text-[#475569]">{ex.reason}</td>
                  <td className="px-3 py-2.5 text-[#475569]">{ex.recordedByName}</td>
                </tr>
              ))
            ) : (
              <tr><td colSpan={7} className="px-4 py-8 text-center text-[#475569]">No expenditure records found.</td></tr>
            )}
          </tbody>
        </table>
      </div>
    </div>
  );
}
