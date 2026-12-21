import React, { useState, useEffect } from 'react';
import { Plus, CheckCircle2, AlertCircle } from 'lucide-react';
import api from '../services/api';
import { useAuth } from '../context/AuthContext';

export function PurchasesPage() {
  const { user } = useAuth();
  const canCreate = user?.role === 'ADMIN' || user?.role === 'LOGISTICS_OFFICER';

  const [bases, setBases] = useState([]);
  const [equipmentTypes, setEquipmentTypes] = useState([]);
  const [purchases, setPurchases] = useState([]);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [loading, setLoading] = useState(true);

  const [filters, setFilters] = useState({
    baseId: user?.role === 'ADMIN' ? '' : (user?.baseId || ''),
    equipmentTypeId: '',
    startDate: '',
    endDate: '',
  });

  const [form, setForm] = useState({
    baseId: user?.baseId || '',
    equipmentTypeId: '',
    quantity: '',
    purchaseDate: new Date().toISOString().split('T')[0],
    supplierName: '',
    remarks: '',
  });

  const [submitting, setSubmitting] = useState(false);
  const [feedback, setFeedback] = useState({ type: '', message: '' });

  useEffect(() => {
    Promise.all([api.get('/bases'), api.get('/equipment-types')])
      .then(([bRes, eRes]) => {
        const bList = bRes.data.data || [];
        const eList = eRes.data.data || [];
        setBases(bList);
        setEquipmentTypes(eList);
        if (!form.baseId && bList.length > 0) {
          setForm((prev) => ({ ...prev, baseId: bList[0].id }));
        }
        if (eList.length > 0) {
          setForm((prev) => ({ ...prev, equipmentTypeId: eList[0].id }));
        }
      })
      .catch(() => {});
  }, []);

  const loadPurchases = async (targetPage = page) => {
    setLoading(true);
    try {
      const params = {
        page: targetPage,
        size: 10,
        ...(filters.baseId ? { baseId: filters.baseId } : {}),
        ...(filters.equipmentTypeId ? { equipmentTypeId: filters.equipmentTypeId } : {}),
        ...(filters.startDate ? { startDate: filters.startDate } : {}),
        ...(filters.endDate ? { endDate: filters.endDate } : {}),
      };
      const res = await api.get('/purchases', { params });
      setPurchases(res.data.data.content || []);
      setTotalPages(res.data.data.totalPages || 0);
    } catch (err) {
      setFeedback({ type: 'error', message: err.response?.data?.message || 'Failed to load purchases.' });
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadPurchases(0);
    setPage(0);
  }, [filters]);

  const handleCreate = async (e) => {
    e.preventDefault();
    setFeedback({ type: '', message: '' });

    const qty = parseInt(form.quantity, 10);
    if (!qty || qty <= 0) {
      setFeedback({ type: 'error', message: 'Quantity must be a positive number greater than zero.' });
      return;
    }
    if (!form.supplierName.trim()) {
      setFeedback({ type: 'error', message: 'Supplier name is required.' });
      return;
    }

    setSubmitting(true);
    try {
      const res = await api.post('/purchases', {
        baseId: Number(form.baseId),
        equipmentTypeId: Number(form.equipmentTypeId),
        quantity: qty,
        purchaseDate: form.purchaseDate,
        supplierName: form.supplierName.trim(),
        remarks: form.remarks.trim(),
      });
      setFeedback({ type: 'success', message: `Purchase ${res.data.data.purchaseReference} recorded.` });
      setForm((prev) => ({ ...prev, quantity: '', supplierName: '', remarks: '' }));
      loadPurchases(0);
    } catch (err) {
      setFeedback({ type: 'error', message: err.response?.data?.message || 'Failed to record purchase.' });
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-xl font-semibold text-[#17243A]">Purchases</h1>
        <p className="text-xs text-[#475569]">Record new equipment procurement and review historical purchase entries.</p>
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

      {canCreate && (
        <form onSubmit={handleCreate} className="bg-white border border-slate-200 rounded-md p-5 space-y-4">
          <div className="flex items-center gap-2 text-sm font-semibold text-[#17243A]">
            <Plus className="w-4 h-4" />
            <span>Record Purchase</span>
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
                {bases.map((b) => (
                  <option key={b.id} value={b.id}>{b.baseName}</option>
                ))}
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
                {equipmentTypes.map((eq) => (
                  <option key={eq.id} value={eq.id}>{eq.equipmentName} ({eq.equipmentCode})</option>
                ))}
              </select>
            </div>
            <div>
              <label className="block text-xs font-medium text-[#17243A] mb-1">Quantity *</label>
              <input
                type="number"
                min="1"
                value={form.quantity}
                onChange={(e) => setForm({ ...form, quantity: e.target.value })}
                placeholder="e.g. 10"
                className="w-full px-3 py-2 text-xs border border-slate-300 rounded"
                required
              />
            </div>
            <div>
              <label className="block text-xs font-medium text-[#17243A] mb-1">Purchase Date *</label>
              <input
                type="date"
                value={form.purchaseDate}
                onChange={(e) => setForm({ ...form, purchaseDate: e.target.value })}
                className="w-full px-3 py-2 text-xs border border-slate-300 rounded"
                required
              />
            </div>
            <div>
              <label className="block text-xs font-medium text-[#17243A] mb-1">Supplier Name *</label>
              <input
                type="text"
                value={form.supplierName}
                onChange={(e) => setForm({ ...form, supplierName: e.target.value })}
                placeholder="e.g. Apex Fleet Systems"
                className="w-full px-3 py-2 text-xs border border-slate-300 rounded"
                required
              />
            </div>
            <div>
              <label className="block text-xs font-medium text-[#17243A] mb-1">Remarks</label>
              <input
                type="text"
                value={form.remarks}
                onChange={(e) => setForm({ ...form, remarks: e.target.value })}
                placeholder="Optional procurement notes"
                className="w-full px-3 py-2 text-xs border border-slate-300 rounded"
              />
            </div>
          </div>
          <div className="flex justify-end">
            <button
              type="submit"
              disabled={submitting}
              className="px-4 py-2 bg-[#17243A] hover:bg-[#223452] disabled:opacity-60 text-white text-xs font-medium rounded cursor-pointer"
            >
              {submitting ? 'Saving...' : 'Save Purchase'}
            </button>
          </div>
        </form>
      )}

      {/* History Filters & Table */}
      <div className="bg-white border border-slate-200 rounded-md overflow-hidden">
        <div className="p-4 border-b border-slate-200 grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3">
          <select
            value={filters.baseId}
            disabled={user?.role !== 'ADMIN'}
            onChange={(e) => setFilters({ ...filters, baseId: e.target.value })}
            className="px-2.5 py-1.5 text-xs border border-slate-300 rounded bg-white disabled:bg-slate-100"
          >
            {user?.role === 'ADMIN' && <option value="">All Bases</option>}
            {bases.map((b) => <option key={b.id} value={b.id}>{b.baseName}</option>)}
          </select>
          <select
            value={filters.equipmentTypeId}
            onChange={(e) => setFilters({ ...filters, equipmentTypeId: e.target.value })}
            className="px-2.5 py-1.5 text-xs border border-slate-300 rounded bg-white"
          >
            <option value="">All Equipment</option>
            {equipmentTypes.map((eq) => <option key={eq.id} value={eq.id}>{eq.equipmentName}</option>)}
          </select>
          <input
            type="date"
            value={filters.startDate}
            onChange={(e) => setFilters({ ...filters, startDate: e.target.value })}
            className="px-2.5 py-1.5 text-xs border border-slate-300 rounded"
          />
          <input
            type="date"
            value={filters.endDate}
            onChange={(e) => setFilters({ ...filters, endDate: e.target.value })}
            className="px-2.5 py-1.5 text-xs border border-slate-300 rounded"
          />
        </div>

        <div className="overflow-x-auto">
          <table className="w-full text-left text-xs">
            <thead className="bg-[#F5F7FA] text-[#475569] border-b border-slate-200">
              <tr>
                <th className="px-3 py-2.5 font-semibold">Reference</th>
                <th className="px-3 py-2.5 font-semibold">Date</th>
                <th className="px-3 py-2.5 font-semibold">Base</th>
                <th className="px-3 py-2.5 font-semibold">Equipment</th>
                <th className="px-3 py-2.5 font-semibold text-right">Qty</th>
                <th className="px-3 py-2.5 font-semibold">Supplier</th>
                <th className="px-3 py-2.5 font-semibold">Recorded By</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-200">
              {loading ? (
                <tr><td colSpan={7} className="px-4 py-8 text-center text-[#475569]">Loading purchases...</td></tr>
              ) : purchases.length > 0 ? (
                purchases.map((p) => (
                  <tr key={p.id} className="hover:bg-slate-50">
                    <td className="px-3 py-2.5 font-mono text-[11px] text-[#17243A]">{p.purchaseReference}</td>
                    <td className="px-3 py-2.5 text-[#475569]">{p.purchaseDate}</td>
                    <td className="px-3 py-2.5 text-[#17243A]">{p.baseName}</td>
                    <td className="px-3 py-2.5 text-[#17243A]">{p.equipmentName}</td>
                    <td className="px-3 py-2.5 text-right font-semibold text-emerald-800">+{p.quantity}</td>
                    <td className="px-3 py-2.5 text-[#475569]">{p.supplierName}</td>
                    <td className="px-3 py-2.5 text-[#475569]">{p.createdByName}</td>
                  </tr>
                ))
              ) : (
                <tr><td colSpan={7} className="px-4 py-8 text-center text-[#475569]">No purchase records found.</td></tr>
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
                onClick={() => { setPage(page - 1); loadPurchases(page - 1); }}
                className="px-3 py-1 border border-slate-300 rounded disabled:opacity-50 cursor-pointer"
              >
                Previous
              </button>
              <button
                disabled={page + 1 >= totalPages}
                onClick={() => { setPage(page + 1); loadPurchases(page + 1); }}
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
