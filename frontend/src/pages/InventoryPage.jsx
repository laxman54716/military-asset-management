import React, { useState, useEffect } from 'react';
import { Search } from 'lucide-react';
import api from '../services/api';
import { useAuth } from '../context/AuthContext';

export function InventoryPage() {
  const { user } = useAuth();
  const [balances, setBalances] = useState([]);
  const [bases, setBases] = useState([]);
  const [baseFilter, setBaseFilter] = useState(user?.role === 'ADMIN' ? '' : (user?.baseId || ''));
  const [search, setSearch] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    api.get('/bases').then((r) => setBases(r.data.data || [])).catch(() => {});
  }, []);

  useEffect(() => {
    setLoading(true);
    setError('');
    api.get('/inventory/balances', { params: baseFilter ? { baseId: baseFilter } : {} })
      .then((res) => setBalances(res.data.data || []))
      .catch((err) => setError(err.response?.data?.message || 'Unable to load inventory balances.'))
      .finally(() => setLoading(false));
  }, [baseFilter]);

  const filtered = balances.filter((row) =>
    row.equipmentName.toLowerCase().includes(search.toLowerCase()) ||
    row.equipmentCode.toLowerCase().includes(search.toLowerCase()) ||
    row.baseName.toLowerCase().includes(search.toLowerCase()) ||
    row.category.toLowerCase().includes(search.toLowerCase())
  );

  return (
    <div className="space-y-5">
      <div>
        <h1 className="text-xl font-semibold text-[#17243A]">Inventory Balances</h1>
        <p className="text-xs text-[#475569]">
          Opening balance, net movement, active personnel assignments, expenditures, and closing physical balance.
        </p>
      </div>

      <div className="bg-white border border-slate-200 rounded-md p-4 flex flex-col sm:flex-row gap-3">
        <div className="relative flex-1">
          <Search className="w-4 h-4 text-[#475569] absolute left-3 top-2.5" />
          <input
            type="text"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Search equipment code, name, category, or base..."
            className="w-full pl-9 pr-3 py-1.5 text-xs border border-slate-300 rounded"
          />
        </div>
        <select
          value={baseFilter}
          disabled={user?.role !== 'ADMIN'}
          onChange={(e) => setBaseFilter(e.target.value)}
          className="px-3 py-1.5 text-xs border border-slate-300 rounded bg-white disabled:bg-slate-100"
        >
          {user?.role === 'ADMIN' && <option value="">All Bases</option>}
          {bases.map((b) => (
            <option key={b.id} value={b.id}>{b.baseName}</option>
          ))}
        </select>
      </div>

      {error && <div className="p-3 bg-red-50 border border-red-200 rounded text-xs text-red-800">{error}</div>}

      <div className="bg-white border border-slate-200 rounded-md overflow-x-auto">
        <table className="w-full text-left text-xs">
          <thead className="bg-[#F5F7FA] text-[#475569] border-b border-slate-200">
            <tr>
              <th className="px-3 py-2.5 font-semibold">Base</th>
              <th className="px-3 py-2.5 font-semibold">Code</th>
              <th className="px-3 py-2.5 font-semibold">Equipment</th>
              <th className="px-3 py-2.5 font-semibold">Category</th>
              <th className="px-3 py-2.5 font-semibold text-right">Opening</th>
              <th className="px-3 py-2.5 font-semibold text-right">Purchases</th>
              <th className="px-3 py-2.5 font-semibold text-right">Trf In</th>
              <th className="px-3 py-2.5 font-semibold text-right">Trf Out</th>
              <th className="px-3 py-2.5 font-semibold text-right">Net Mov.</th>
              <th className="px-3 py-2.5 font-semibold text-right">Assigned</th>
              <th className="px-3 py-2.5 font-semibold text-right">Expended</th>
              <th className="px-3 py-2.5 font-semibold text-right">Closing</th>
              <th className="px-3 py-2.5 font-semibold text-right">Assignable</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-200">
            {loading ? (
              <tr><td colSpan={13} className="px-4 py-8 text-center text-[#475569]">Loading inventory...</td></tr>
            ) : filtered.length > 0 ? (
              filtered.map((row) => (
                <tr key={`${row.baseId}-${row.equipmentTypeId}`} className="hover:bg-slate-50">
                  <td className="px-3 py-2.5 font-medium text-[#17243A] whitespace-nowrap">{row.baseName}</td>
                  <td className="px-3 py-2.5 font-mono text-[11px] text-[#475569]">{row.equipmentCode}</td>
                  <td className="px-3 py-2.5 text-[#17243A]">{row.equipmentName}</td>
                  <td className="px-3 py-2.5 text-[#475569]">{row.category}</td>
                  <td className="px-3 py-2.5 text-right">{row.openingBalance}</td>
                  <td className="px-3 py-2.5 text-right text-emerald-800">+{row.purchases}</td>
                  <td className="px-3 py-2.5 text-right text-emerald-800">+{row.transferIn}</td>
                  <td className="px-3 py-2.5 text-right text-amber-800">-{row.transferOut}</td>
                  <td className="px-3 py-2.5 text-right font-medium">{row.netMovement >= 0 ? `+${row.netMovement}` : row.netMovement}</td>
                  <td className="px-3 py-2.5 text-right text-amber-800">{row.assigned}</td>
                  <td className="px-3 py-2.5 text-right text-red-800">{row.expended}</td>
                  <td className="px-3 py-2.5 text-right font-semibold text-[#17243A]">{row.closingBalance}</td>
                  <td className="px-3 py-2.5 text-right font-medium text-emerald-800">{row.availableToAssign}</td>
                </tr>
              ))
            ) : (
              <tr><td colSpan={13} className="px-4 py-8 text-center text-[#475569]">No inventory records match your search.</td></tr>
            )}
          </tbody>
        </table>
      </div>
    </div>
  );
}
