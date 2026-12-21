import React from 'react';
import { AlertTriangle, X } from 'lucide-react';

export function ConfirmModal({ open, title, message, confirmLabel = 'Confirm', danger = false, onConfirm, onCancel }) {
  if (!open) return null;

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-[#17243A]/40 p-4">
      <div className="bg-white border border-slate-200 rounded-md w-full max-w-md shadow-sm">
        <div className="flex items-center justify-between px-5 py-3.5 border-b border-slate-200">
          <div className="flex items-center gap-2">
            <AlertTriangle className={`w-4 h-4 ${danger ? 'text-red-700' : 'text-amber-700'}`} />
            <h3 className="text-sm font-semibold text-[#17243A]">{title}</h3>
          </div>
          <button onClick={onCancel} className="text-[#475569] hover:text-[#17243A] cursor-pointer">
            <X className="w-4 h-4" />
          </button>
        </div>
        <div className="px-5 py-4 text-sm text-[#475569] leading-relaxed">
          {message}
        </div>
        <div className="px-5 py-3 bg-[#F5F7FA] border-t border-slate-200 flex justify-end gap-2 rounded-b-md">
          <button
            type="button"
            onClick={onCancel}
            className="px-3.5 py-1.5 text-xs font-medium text-[#475569] bg-white border border-slate-300 rounded hover:bg-slate-50 cursor-pointer"
          >
            Cancel
          </button>
          <button
            type="button"
            onClick={onConfirm}
            className={`px-3.5 py-1.5 text-xs font-medium text-white rounded cursor-pointer ${
              danger ? 'bg-red-700 hover:bg-red-800' : 'bg-[#17243A] hover:bg-[#233657]'
            }`}
          >
            {confirmLabel}
          </button>
        </div>
      </div>
    </div>
  );
}
