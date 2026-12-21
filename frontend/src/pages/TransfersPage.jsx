import React, { useState, useEffect } from 'react';
import { ArrowLeftRight, CheckCircle2, AlertCircle } from 'lucide-react';
import api from '../services/api';
import { useAuth } from '../context/AuthContext';
import { StatusBadge } from '../components/StatusBadge';
import { ConfirmModal } from '../components/ConfirmModal';

export function TransfersPage() {
  const { user } = useAuth();
  const canInitiate = user?.role === 'ADMIN' || user?.role === 'LOGISTICS_OFFICER';
  const isAdmin = user?.role === 'ADMIN';

  const [bases, setBases] = useState([]);
  const [equipmentTypes, setEquipmentTypes] = useState([]);
  const [transfers, setTransfers] = useState([]);
  const [statusFilter, setStatusFilter] = useState('');
  const [loading, setLoading] = useState(true);
  const [feedback, setFeedback] = useState({ type: '', message: '' });

  const [form, setForm] = useState({
    sourceBaseId: user?.baseId || '',
    destinationBaseId: '',
    equipmentTypeId: '',
    quantity: '',
    remarks: '',
  });

  const [confirmState, setConfirmState] = useState({ open: false, action: null, transfer: null });

  useEffect(() => {
    Promise.all([api.get('/bases'), api.get('/equipment-types')])
      .then(([bRes, eRes]) => {
        const bList = bRes.data.data || [];
        const eList = eRes.data.data || [];
        setBases(bList);
        setEquipmentTypes(eList);
        const defaultSrc = user?.baseId || (bList[0]?.id || '');
        const defaultDst = bList.find((b) => String(b.id) !== String(defaultSrc))?.id || '';
        setForm((prev) => ({
          ...prev,
          sourceBaseId: defaultSrc,
          destinationBaseId: defaultDst,
          equipmentTypeId: eList[0]?.id || '',
        }));
      })
      .catch(() => {});
  }, []);

  const loadTransfers = async () => {
    setLoading(true);
    try {
      const params = {
        page: 0,
        size: 25,
        ...(statusFilter ? { status: statusFilter } : {}),
      };
      const res = await api.get('/transfers', { params });
      setTransfers(res.data.data.content || []);
    } catch (err) {
      setFeedback({ type: 'error', message: err.response?.data?.message || 'Failed to load transfers.' });
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadTransfers();
  }, [statusFilter]);

  const handleInitiate = async (e) => {
    e.preventDefault();
    setFeedback({ type: '', message: '' });

    if (String(form.sourceBaseId) === String(form.destinationBaseId)) {
      setFeedback({ type: 'error', message: 'Source base and destination base cannot be identical.' });
      return;
    }
    const qty = parseInt(form.quantity, 10);
    if (!qty || qty <= 0) {
      setFeedback({ type: 'error', message: 'Transfer quantity must be greater than zero.' });
      return;
    }

    try {
      const res = await api.post('/transfers', {
        sourceBaseId: Number(form.sourceBaseId),
        destinationBaseId: Number(form.destinationBaseId),
        equipmentTypeId: Number(form.equipmentTypeId),
        quantity: qty,
        remarks: form.remarks.trim(),
      });
      setFeedback({ type: 'success', message: `Transfer ${res.data.data.transferReference} initiated (PENDING).` });
      setForm((prev) => ({ ...prev, quantity: '', remarks: '' }));
      loadTransfers();
    } catch (err) {
      setFeedback({ type: 'error', message: err.response?.data?.message || 'Failed to initiate transfer.' });
    }
  };

  const executeStatusAction = async () => {
    const { action, transfer } = confirmState;
    setConfirmState({ open: false, action: null, transfer: null });
    setFeedback({ type: '', message: '' });
    try {
      await api.put(`/transfers/${transfer.id}/${action}`);
      setFeedback({ type: 'success', message: `Transfer ${transfer.transferReference} updated (${action}).` });
      loadTransfers();
    } catch (err) {
      setFeedback({ type: 'error', message: err.response?.data?.message || `Failed to ${action} transfer.` });
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-xl font-semibold text-[#17243A]">Inter-Base Transfers</h1>
        <p className="text-xs text-[#475569]">
          Only COMPLETED transfers move physical inventory between bases. PENDING and CANCELLED transfers do not alter balances.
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

      {canInitiate && (
        <form onSubmit={handleInitiate} className="bg-white border border-slate-200 rounded-md p-5 space-y-4">
          <div className="flex items-center gap-2 text-sm font-semibold text-[#17243A]">
            <ArrowLeftRight className="w-4 h-4" />
            <span>Initiate Transfer</span>
          </div>
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
            <div>
              <label className="block text-xs font-medium text-[#17243A] mb-1">Source Base *</label>
              <select
                value={form.sourceBaseId}
                disabled={user?.role !== 'ADMIN'}
                onChange={(e) => setForm({ ...form, sourceBaseId: e.target.value })}
                className="w-full px-3 py-2 text-xs border border-slate-300 rounded bg-white disabled:bg-slate-100"
                required
              >
                {bases.map((b) => <option key={b.id} value={b.id}>{b.baseName}</option>)}
              </select>
            </div>
            <div>
              <label className="block text-xs font-medium text-[#17243A] mb-1">Destination Base *</label>
              <select
                value={form.destinationBaseId}
                onChange={(e) => setForm({ ...form, destinationBaseId: e.target.value })}
                className="w-full px-3 py-2 text-xs border border-slate-300 rounded bg-white"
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
                placeholder="e.g. 5"
                className="w-full px-3 py-2 text-xs border border-slate-300 rounded"
                required
              />
            </div>
            <div className="sm:col-span-2">
              <label className="block text-xs font-medium text-[#17243A] mb-1">Remarks</label>
              <input
                type="text"
                value={form.remarks}
                onChange={(e) => setForm({ ...form, remarks: e.target.value })}
                placeholder="Reason or dispatch instructions"
                className="w-full px-3 py-2 text-xs border border-slate-300 rounded"
              />
            </div>
          </div>
          <div className="flex justify-end">
            <button
              type="submit"
              className="px-4 py-2 bg-[#17243A] hover:bg-[#223452] text-white text-xs font-medium rounded cursor-pointer"
            >
              Submit Transfer Request
            </button>
          </div>
        </form>
      )}

      <div className="bg-white border border-slate-200 rounded-md overflow-hidden">
        <div className="p-4 border-b border-slate-200 flex items-center justify-between">
          <span className="text-sm font-semibold text-[#17243A]">Transfer History</span>
          <select
            value={statusFilter}
            onChange={(e) => setStatusFilter(e.target.value)}
            className="px-2.5 py-1.5 text-xs border border-slate-300 rounded bg-white"
          >
            <option value="">All Statuses</option>
            <option value="PENDING">PENDING</option>
            <option value="APPROVED">APPROVED</option>
            <option value="COMPLETED">COMPLETED</option>
            <option value="CANCELLED">CANCELLED</option>
          </select>
        </div>

        <div className="overflow-x-auto">
          <table className="w-full text-left text-xs">
            <thead className="bg-[#F5F7FA] text-[#475569] border-b border-slate-200">
              <tr>
                <th className="px-3 py-2.5 font-semibold">Reference</th>
                <th className="px-3 py-2.5 font-semibold">Route</th>
                <th className="px-3 py-2.5 font-semibold">Equipment</th>
                <th className="px-3 py-2.5 font-semibold text-right">Qty</th>
                <th className="px-3 py-2.5 font-semibold">Status</th>
                <th className="px-3 py-2.5 font-semibold">Initiated By</th>
                {canInitiate && <th className="px-3 py-2.5 font-semibold text-right">Actions</th>}
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-200">
              {loading ? (
                <tr><td colSpan={7} className="px-4 py-8 text-center text-[#475569]">Loading transfers...</td></tr>
              ) : transfers.length > 0 ? (
                transfers.map((t) => (
                  <tr key={t.id} className="hover:bg-slate-50">
                    <td className="px-3 py-2.5 font-mono text-[11px] text-[#17243A]">{t.transferReference}</td>
                    <td className="px-3 py-2.5 text-[#17243A]">
                      {t.sourceBaseName} → {t.destinationBaseName}
                    </td>
                    <td className="px-3 py-2.5 text-[#17243A]">{t.equipmentName}</td>
                    <td className="px-3 py-2.5 text-right font-semibold">{t.quantity}</td>
                    <td className="px-3 py-2.5"><StatusBadge status={t.status} /></td>
                    <td className="px-3 py-2.5 text-[#475569]">{t.initiatedByName}</td>
                    {canInitiate && (
                      <td className="px-3 py-2.5 text-right space-x-1.5 whitespace-nowrap">
                        {t.status === 'PENDING' && isAdmin && (
                          <button
                            onClick={() => setConfirmState({ open: true, action: 'approve', transfer: t })}
                            className="px-2 py-1 text-[11px] font-medium bg-slate-100 hover:bg-slate-200 text-[#17243A] border border-slate-300 rounded cursor-pointer"
                          >
                            Approve
                          </button>
                        )}
                        {(t.status === 'PENDING' || t.status === 'APPROVED') && (
                          <>
                            <button
                              onClick={() => setConfirmState({ open: true, action: 'complete', transfer: t })}
                              className="px-2 py-1 text-[11px] font-medium bg-emerald-700 hover:bg-emerald-800 text-white rounded cursor-pointer"
                            >
                              Complete
                            </button>
                            <button
                              onClick={() => setConfirmState({ open: true, action: 'cancel', transfer: t })}
                              className="px-2 py-1 text-[11px] font-medium bg-white hover:bg-red-50 text-red-700 border border-red-200 rounded cursor-pointer"
                            >
                              Cancel
                            </button>
                          </>
                        )}
                      </td>
                    )}
                  </tr>
                ))
              ) : (
                <tr><td colSpan={7} className="px-4 py-8 text-center text-[#475569]">No transfer records found.</td></tr>
              )}
            </tbody>
          </table>
        </div>
      </div>

      <ConfirmModal
        open={confirmState.open}
        title={`Confirm Transfer ${confirmState.action?.toUpperCase()}`}
        message={
          confirmState.action === 'complete'
            ? `Complete transfer ${confirmState.transfer?.transferReference}? This will atomically deduct ${confirmState.transfer?.quantity} units from ${confirmState.transfer?.sourceBaseName} and credit ${confirmState.transfer?.destinationBaseName}.`
            : `Are you sure you want to ${confirmState.action} transfer ${confirmState.transfer?.transferReference}?`
        }
        danger={confirmState.action === 'cancel'}
        confirmLabel={`Yes, ${confirmState.action}`}
        onConfirm={executeStatusAction}
        onCancel={() => setConfirmState({ open: false, action: null, transfer: null })}
      />
    </div>
  );
}
