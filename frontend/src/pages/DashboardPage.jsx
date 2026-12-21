import React, { useState, useEffect } from 'react';
import {
  BarChart, Bar, XAxis, YAxis, Tooltip, ResponsiveContainer, CartesianGrid, Legend,
  PieChart, Pie, Cell
} from 'recharts';
import { Filter, ExternalLink } from 'lucide-react';
import api from '../services/api';
import { useAuth } from '../context/AuthContext';
import { NetMovementModal } from '../components/NetMovementModal';
import { StatusBadge } from '../components/StatusBadge';

const CHART_COLORS = ['#17243A', '#475569', '#0F766E', '#B45309', '#64748B'];

function defaultStartDate() {
  const d = new Date();
  d.setDate(d.getDate() - 30);
  return d.toISOString().split('T')[0];
}

function defaultEndDate() {
  return new Date().toISOString().split('T')[0];
}

export function DashboardPage() {
  const { user } = useAuth();
  const [bases, setBases] = useState([]);
  const [equipmentTypes, setEquipmentTypes] = useState([]);
  const [filters, setFilters] = useState({
    baseId: user?.role === 'ADMIN' ? '' : (user?.baseId || ''),
    equipmentTypeId: '',
    startDate: defaultStartDate(),
    endDate: defaultEndDate(),
  });

  const [summary, setSummary] = useState(null);
  const [recentTx, setRecentTx] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const [movementModalOpen, setMovementModalOpen] = useState(false);
  const [movementData, setMovementData] = useState(null);
  const [movementLoading, setMovementLoading] = useState(false);

  useEffect(() => {
    Promise.all([api.get('/bases'), api.get('/equipment-types')])
      .then(([bRes, eRes]) => {
        setBases(bRes.data.data || []);
        setEquipmentTypes(eRes.data.data || []);
      })
      .catch(() => {});
  }, []);

  useEffect(() => {
    const fetchDashboard = async () => {
      setLoading(true);
      setError('');
      try {
        const params = {
          ...(filters.baseId ? { baseId: filters.baseId } : {}),
          ...(filters.equipmentTypeId ? { equipmentTypeId: filters.equipmentTypeId } : {}),
          startDate: filters.startDate,
          endDate: filters.endDate,
        };
        const [sumRes, txRes] = await Promise.all([
          api.get('/dashboard/summary', { params }),
          api.get('/dashboard/recent-transactions', {
            params: { ...(filters.baseId ? { baseId: filters.baseId } : {}), limit: 8 },
          }),
        ]);
        setSummary(sumRes.data.data);
        setRecentTx(txRes.data.data || []);
      } catch (err) {
        setError(err.response?.data?.message || 'Failed to load dashboard metrics.');
      } finally {
        setLoading(false);
      }
    };
    fetchDashboard();
  }, [filters]);

  const handleOpenNetMovement = async () => {
    setMovementModalOpen(true);
    setMovementLoading(true);
    try {
      const params = {
        ...(filters.baseId ? { baseId: filters.baseId } : {}),
        ...(filters.equipmentTypeId ? { equipmentTypeId: filters.equipmentTypeId } : {}),
        startDate: filters.startDate,
        endDate: filters.endDate,
      };
      const res = await api.get('/dashboard/movements', { params });
      setMovementData(res.data.data);
    } catch {
      setMovementData(null);
    } finally {
      setMovementLoading(false);
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2">
        <div>
          <h1 className="text-xl font-semibold text-[#17243A]">Inventory &amp; Operations Dashboard</h1>
          <p className="text-xs text-[#475569]">
            Period-accurate asset accounting across bases, movements, assignments, and expenditures.
          </p>
        </div>
        {summary && (
          <div className="text-xs text-[#475569] bg-white border border-slate-200 px-3 py-1.5 rounded">
            Active Bases: <strong className="text-[#17243A]">{summary.totalBases}</strong> • Equipment Types:{' '}
            <strong className="text-[#17243A]">{summary.totalEquipmentTypes}</strong>
          </div>
        )}
      </div>

      {/* Filters Bar */}
      <div className="bg-white border border-slate-200 rounded-md p-4">
        <div className="flex items-center gap-2 text-xs font-semibold text-[#17243A] mb-3">
          <Filter className="w-3.5 h-3.5" />
          <span>Reporting Filters</span>
        </div>
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3">
          <div>
            <label className="block text-[11px] font-medium text-[#475569] mb-1">Base</label>
            <select
              value={filters.baseId}
              disabled={user?.role !== 'ADMIN'}
              onChange={(e) => setFilters({ ...filters, baseId: e.target.value })}
              className="w-full px-2.5 py-1.5 text-xs border border-slate-300 rounded bg-white disabled:bg-slate-100"
            >
              {user?.role === 'ADMIN' && <option value="">All Bases</option>}
              {bases.map((b) => (
                <option key={b.id} value={b.id}>
                  {b.baseName} ({b.baseCode})
                </option>
              ))}
            </select>
          </div>
          <div>
            <label className="block text-[11px] font-medium text-[#475569] mb-1">Equipment Type</label>
            <select
              value={filters.equipmentTypeId}
              onChange={(e) => setFilters({ ...filters, equipmentTypeId: e.target.value })}
              className="w-full px-2.5 py-1.5 text-xs border border-slate-300 rounded bg-white"
            >
              <option value="">All Equipment Types</option>
              {equipmentTypes.map((eq) => (
                <option key={eq.id} value={eq.id}>
                  {eq.equipmentName}
                </option>
              ))}
            </select>
          </div>
          <div>
            <label className="block text-[11px] font-medium text-[#475569] mb-1">From Date</label>
            <input
              type="date"
              value={filters.startDate}
              onChange={(e) => setFilters({ ...filters, startDate: e.target.value })}
              className="w-full px-2.5 py-1.5 text-xs border border-slate-300 rounded bg-white"
            />
          </div>
          <div>
            <label className="block text-[11px] font-medium text-[#475569] mb-1">To Date</label>
            <input
              type="date"
              value={filters.endDate}
              onChange={(e) => setFilters({ ...filters, endDate: e.target.value })}
              className="w-full px-2.5 py-1.5 text-xs border border-slate-300 rounded bg-white"
            />
          </div>
        </div>
      </div>

      {error && (
        <div className="p-3 bg-red-50 border border-red-200 rounded text-xs text-red-800">{error}</div>
      )}

      {loading ? (
        <div className="p-10 bg-white border border-slate-200 rounded-md text-center text-sm text-[#475569]">
          Calculating inventory balances...
        </div>
      ) : summary ? (
        <>
          {/* 5 Summary Cards */}
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-4">
            <div className="bg-white border border-slate-200 rounded-md p-4">
              <div className="text-xs font-medium text-[#475569]">Opening Balance</div>
              <div className="text-2xl font-semibold text-[#17243A] mt-1">{summary.openingBalance}</div>
              <div className="text-[11px] text-[#475569] mt-1">Start of selected period</div>
            </div>

            <button
              type="button"
              onClick={handleOpenNetMovement}
              className="bg-white border border-slate-200 hover:border-[#17243A] rounded-md p-4 text-left transition-colors cursor-pointer"
            >
              <div className="flex items-center justify-between">
                <span className="text-xs font-medium text-[#475569]">Net Movement</span>
                <ExternalLink className="w-3.5 h-3.5 text-[#17243A]" />
              </div>
              <div className={`text-2xl font-semibold mt-1 ${summary.netMovement >= 0 ? 'text-emerald-800' : 'text-amber-800'}`}>
                {summary.netMovement >= 0 ? `+${summary.netMovement}` : summary.netMovement}
              </div>
              <div className="text-[11px] text-[#17243A] font-medium mt-1 underline">
                Click for breakdown
              </div>
            </button>

            <div className="bg-white border border-slate-200 rounded-md p-4">
              <div className="text-xs font-medium text-[#475569]">Closing Balance</div>
              <div className="text-2xl font-semibold text-[#17243A] mt-1">{summary.closingBalance}</div>
              <div className="text-[11px] text-[#475569] mt-1">Opening + Net − Expended</div>
            </div>

            <div className="bg-white border border-slate-200 rounded-md p-4">
              <div className="text-xs font-medium text-[#475569]">Assigned Assets</div>
              <div className="text-2xl font-semibold text-amber-800 mt-1">{summary.assignedAssets}</div>
              <div className="text-[11px] text-[#475569] mt-1">Issued to personnel (tracked separately)</div>
            </div>

            <div className="bg-white border border-slate-200 rounded-md p-4">
              <div className="text-xs font-medium text-[#475569]">Expended Assets</div>
              <div className="text-2xl font-semibold text-red-800 mt-1">{summary.expendedAssets}</div>
              <div className="text-[11px] text-[#475569] mt-1">Consumed during period</div>
            </div>
          </div>

          {/* Charts Row */}
          <div className="grid grid-cols-1 lg:grid-cols-3 gap-4">
            <div className="lg:col-span-2 bg-white border border-slate-200 rounded-md p-4">
              <h2 className="text-sm font-semibold text-[#17243A] mb-3">Inventory Movement Over Period</h2>
              {summary.movementChart && summary.movementChart.length > 0 ? (
                <div className="h-64">
                  <ResponsiveContainer width="100%" height="100%">
                    <BarChart data={summary.movementChart}>
                      <CartesianGrid strokeDasharray="3 3" stroke="#E2E8F0" />
                      <XAxis dataKey="label" tick={{ fontSize: 11, fill: '#475569' }} />
                      <YAxis tick={{ fontSize: 11, fill: '#475569' }} />
                      <Tooltip />
                      <Legend wrapperStyle={{ fontSize: 11 }} />
                      <Bar dataKey="purchases" name="Purchases" fill="#17243A" />
                      <Bar dataKey="transferIn" name="Transfer In" fill="#0F766E" />
                      <Bar dataKey="transferOut" name="Transfer Out" fill="#B45309" />
                      <Bar dataKey="expenditures" name="Expended" fill="#991B1B" />
                    </BarChart>
                  </ResponsiveContainer>
                </div>
              ) : (
                <div className="h-64 flex items-center justify-center text-xs text-[#475569]">
                  No movement events recorded in this date range.
                </div>
              )}
            </div>

            <div className="bg-white border border-slate-200 rounded-md p-4">
              <h2 className="text-sm font-semibold text-[#17243A] mb-3">Closing Balance by Category</h2>
              {summary.categoryDistribution && summary.categoryDistribution.length > 0 ? (
                <div className="h-64">
                  <ResponsiveContainer width="100%" height="100%">
                    <PieChart>
                      <Pie
                        data={summary.categoryDistribution}
                        dataKey="closingBalance"
                        nameKey="category"
                        cx="50%"
                        cy="45%"
                        outerRadius={75}
                        label={{ fontSize: 11 }}
                      >
                        {summary.categoryDistribution.map((_, idx) => (
                          <Cell key={idx} fill={CHART_COLORS[idx % CHART_COLORS.length]} />
                        ))}
                      </Pie>
                      <Tooltip />
                      <Legend wrapperStyle={{ fontSize: 11 }} />
                    </PieChart>
                  </ResponsiveContainer>
                </div>
              ) : (
                <div className="h-64 flex items-center justify-center text-xs text-[#475569]">
                  No category data available.
                </div>
              )}
            </div>
          </div>

          {/* Base-wise Overview + Recent Transactions */}
          <div className="grid grid-cols-1 lg:grid-cols-2 gap-4">
            <div className="bg-white border border-slate-200 rounded-md overflow-hidden">
              <div className="px-4 py-3 border-b border-slate-200">
                <h2 className="text-sm font-semibold text-[#17243A]">Base-Wise Inventory Overview</h2>
              </div>
              <div className="overflow-x-auto">
                <table className="w-full text-left text-xs">
                  <thead className="bg-[#F5F7FA] text-[#475569] border-b border-slate-200">
                    <tr>
                      <th className="px-3 py-2 font-semibold">Base</th>
                      <th className="px-3 py-2 font-semibold text-right">Opening</th>
                      <th className="px-3 py-2 font-semibold text-right">Net Mov.</th>
                      <th className="px-3 py-2 font-semibold text-right">Assigned</th>
                      <th className="px-3 py-2 font-semibold text-right">Expended</th>
                      <th className="px-3 py-2 font-semibold text-right">Closing</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-200">
                    {summary.baseOverview.map((b) => (
                      <tr key={b.baseId} className="hover:bg-slate-50">
                        <td className="px-3 py-2 font-medium text-[#17243A]">{b.baseName}</td>
                        <td className="px-3 py-2 text-right">{b.openingBalance}</td>
                        <td className="px-3 py-2 text-right">{b.netMovement >= 0 ? `+${b.netMovement}` : b.netMovement}</td>
                        <td className="px-3 py-2 text-right text-amber-800">{b.assigned}</td>
                        <td className="px-3 py-2 text-right text-red-800">{b.expended}</td>
                        <td className="px-3 py-2 text-right font-semibold text-[#17243A]">{b.closingBalance}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>

            <div className="bg-white border border-slate-200 rounded-md overflow-hidden">
              <div className="px-4 py-3 border-b border-slate-200">
                <h2 className="text-sm font-semibold text-[#17243A]">Recent Transactions</h2>
              </div>
              <div className="overflow-x-auto">
                <table className="w-full text-left text-xs">
                  <thead className="bg-[#F5F7FA] text-[#475569] border-b border-slate-200">
                    <tr>
                      <th className="px-3 py-2 font-semibold">Type</th>
                      <th className="px-3 py-2 font-semibold">Reference</th>
                      <th className="px-3 py-2 font-semibold">Equipment</th>
                      <th className="px-3 py-2 font-semibold text-right">Qty</th>
                      <th className="px-3 py-2 font-semibold">Status</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-200">
                    {recentTx.length > 0 ? (
                      recentTx.map((tx, idx) => (
                        <tr key={`${tx.reference}-${idx}`} className="hover:bg-slate-50">
                          <td className="px-3 py-2 font-medium text-[#17243A]">{tx.type}</td>
                          <td className="px-3 py-2 font-mono text-[11px] text-[#475569]">{tx.reference}</td>
                          <td className="px-3 py-2 text-[#17243A] truncate max-w-[160px]">{tx.equipmentName}</td>
                          <td className="px-3 py-2 text-right font-medium">{tx.quantity}</td>
                          <td className="px-3 py-2"><StatusBadge status={tx.status} /></td>
                        </tr>
                      ))
                    ) : (
                      <tr>
                        <td colSpan={5} className="px-3 py-6 text-center text-[#475569]">
                          No recent transactions found.
                        </td>
                      </tr>
                    )}
                  </tbody>
                </table>
              </div>
            </div>
          </div>
        </>
      ) : null}

      <NetMovementModal
        open={movementModalOpen}
        onClose={() => setMovementModalOpen(false)}
        data={movementData}
        loading={movementLoading}
      />
    </div>
  );
}
