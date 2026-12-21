import React from 'react';

const STATUS_STYLES = {
  COMPLETED: 'bg-emerald-50 text-emerald-800 border-emerald-200',
  RETURNED: 'bg-emerald-50 text-emerald-800 border-emerald-200',
  RECORDED: 'bg-emerald-50 text-emerald-800 border-emerald-200',
  ACTIVE: 'bg-emerald-50 text-emerald-800 border-emerald-200',
  PENDING: 'bg-amber-50 text-amber-800 border-amber-200',
  APPROVED: 'bg-slate-100 text-[#17243A] border-slate-300',
  ASSIGNED: 'bg-amber-50 text-amber-800 border-amber-200',
  CANCELLED: 'bg-red-50 text-red-800 border-red-200',
  EXPENDED: 'bg-red-50 text-red-800 border-red-200',
  INACTIVE: 'bg-red-50 text-red-800 border-red-200',
};

export function StatusBadge({ status }) {
  const style = STATUS_STYLES[status] || 'bg-slate-100 text-[#475569] border-slate-200';
  return (
    <span className={`inline-flex items-center px-2 py-0.5 text-xs font-medium border rounded ${style}`}>
      {status}
    </span>
  );
}
