import React from 'react';
import { X, ArrowDownLeft, ArrowUpRight, ShoppingBag } from 'lucide-react';

export function NetMovementModal({ open, onClose, data, loading }) {
  if (!open) return null;

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-[#17243A]/40 p-4">
      <div className="bg-white border border-slate-200 rounded-md w-full max-w-3xl max-h-[85vh] flex flex-col shadow-sm">
        <div className="flex items-center justify-between px-5 py-4 border-b border-slate-200">
          <div>
            <h3 className="text-base font-semibold text-[#17243A]">Net Movement Breakdown</h3>
            <p className="text-xs text-[#475569]">
              Formula: Net Movement = Purchases + Transfer In − Transfer Out
            </p>
          </div>
          <button onClick={onClose} className="p-1 text-[#475569] hover:text-[#17243A] cursor-pointer">
            <X className="w-5 h-5" />
          </button>
        </div>

        <div className="p-5 overflow-y-auto space-y-5">
          {loading ? (
            <div className="py-10 text-center text-sm text-[#475569]">Loading movement transactions...</div>
          ) : data ? (
            <>
              <div className="grid grid-cols-2 sm:grid-cols-4 gap-3">
                <div className="p-3 bg-[#F5F7FA] border border-slate-200 rounded">
                  <div className="flex items-center gap-1.5 text-xs text-[#475569]">
                    <ShoppingBag className="w-3.5 h-3.5 text-emerald-700" />
                    <span>Purchases</span>
                  </div>
                  <div className="text-lg font-semibold text-[#17243A] mt-1">+{data.totalPurchases}</div>
                </div>
                <div className="p-3 bg-[#F5F7FA] border border-slate-200 rounded">
                  <div className="flex items-center gap-1.5 text-xs text-[#475569]">
                    <ArrowDownLeft className="w-3.5 h-3.5 text-emerald-700" />
                    <span>Transfer In</span>
                  </div>
                  <div className="text-lg font-semibold text-emerald-800 mt-1">+{data.totalTransferIn}</div>
                </div>
                <div className="p-3 bg-[#F5F7FA] border border-slate-200 rounded">
                  <div className="flex items-center gap-1.5 text-xs text-[#475569]">
                    <ArrowUpRight className="w-3.5 h-3.5 text-amber-700" />
                    <span>Transfer Out</span>
                  </div>
                  <div className="text-lg font-semibold text-amber-800 mt-1">-{data.totalTransferOut}</div>
                </div>
                <div className="p-3 bg-[#17243A] text-white rounded">
                  <div className="text-xs text-slate-300">Net Movement</div>
                  <div className="text-lg font-semibold mt-1">
                    {data.netMovement >= 0 ? `+${data.netMovement}` : data.netMovement}
                  </div>
                </div>
              </div>

              <div className="border border-slate-200 rounded overflow-x-auto">
                <table className="w-full text-left text-xs">
                  <thead className="bg-[#F5F7FA] text-[#475569] border-b border-slate-200">
                    <tr>
                      <th className="px-3 py-2.5 font-semibold">Date</th>
                      <th className="px-3 py-2.5 font-semibold">Type</th>
                      <th className="px-3 py-2.5 font-semibold">Reference</th>
                      <th className="px-3 py-2.5 font-semibold">Base</th>
                      <th className="px-3 py-2.5 font-semibold">Counterparty / Source</th>
                      <th className="px-3 py-2.5 font-semibold">Equipment</th>
                      <th className="px-3 py-2.5 font-semibold text-right">Qty</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-200">
                    {data.transactions && data.transactions.length > 0 ? (
                      data.transactions.map((tx, idx) => (
                        <tr key={`${tx.reference}-${idx}`} className="hover:bg-slate-50">
                          <td className="px-3 py-2 text-[#475569] whitespace-nowrap">{tx.date}</td>
                          <td className="px-3 py-2 font-medium text-[#17243A]">{tx.type.replace('_', ' ')}</td>
                          <td className="px-3 py-2 font-mono text-[11px] text-[#475569]">{tx.reference}</td>
                          <td className="px-3 py-2 text-[#17243A]">{tx.baseName}</td>
                          <td className="px-3 py-2 text-[#475569]">{tx.counterpartyBaseName}</td>
                          <td className="px-3 py-2 text-[#17243A]">{tx.equipmentName}</td>
                          <td className={`px-3 py-2 text-right font-semibold ${tx.type === 'TRANSFER_OUT' ? 'text-amber-800' : 'text-emerald-800'}`}>
                            {tx.type === 'TRANSFER_OUT' ? `-${tx.quantity}` : `+${tx.quantity}`}
                          </td>
                        </tr>
                      ))
                    ) : (
                      <tr>
                        <td colSpan={7} className="px-3 py-6 text-center text-[#475569]">
                          No movement transactions recorded for the selected filters.
                        </td>
                      </tr>
                    )}
                  </tbody>
                </table>
              </div>
            </>
          ) : null}
        </div>
      </div>
    </div>
  );
}
