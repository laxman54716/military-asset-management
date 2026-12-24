import React from 'react';
import { CheckCircle2, AlertCircle } from 'lucide-react';

export function FeedbackBanner({ feedback }) {
  if (!feedback?.message) return null;

  const isSuccess = feedback.type === 'success';
  return (
    <div
      className={`p-3 border rounded text-xs flex items-center gap-2 ${
        isSuccess
          ? 'bg-emerald-50 border-emerald-200 text-emerald-800'
          : 'bg-red-50 border-red-200 text-red-800'
      }`}
    >
      {isSuccess ? (
        <CheckCircle2 className="w-4 h-4 shrink-0" />
      ) : (
        <AlertCircle className="w-4 h-4 shrink-0" />
      )}
      <span>{feedback.message}</span>
    </div>
  );
}
