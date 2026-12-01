'use client';

import { AlertCircle, CheckCircle2, X } from 'lucide-react';

export interface AdminFeedback {
  type: 'success' | 'error';
  message: string;
}

interface AdminFeedbackBannerProps {
  feedback: AdminFeedback | null;
  onDismiss: () => void;
}

/** 관리자 조치(권한 변경, 계정 정지, 비공개 전환 등) 결과를 페이지 상단에 일관되게 표시하는 배너입니다. */
export default function AdminFeedbackBanner({ feedback, onDismiss }: AdminFeedbackBannerProps) {
  if (!feedback) return null;

  const isSuccess = feedback.type === 'success';

  return (
    <div
      role={isSuccess ? 'status' : 'alert'}
      className={`shadow-xs flex items-start justify-between gap-3 rounded-2xl border px-4 py-3 text-sm animate-in fade-in-0 slide-in-from-top-1 ${
        isSuccess
          ? 'border-emerald-200 bg-emerald-50/90 text-emerald-900'
          : 'border-red-200 bg-red-50/90 text-red-900'
      }`}
    >
      <div className="flex items-start gap-2.5">
        {isSuccess ? (
          <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-emerald-600" />
        ) : (
          <AlertCircle className="mt-0.5 h-4 w-4 shrink-0 text-red-600" />
        )}
        <p className="font-medium leading-relaxed">{feedback.message}</p>
      </div>

      <button
        type="button"
        onClick={onDismiss}
        aria-label="알림 닫기"
        className={`rounded-lg p-1 transition-colors ${
          isSuccess ? 'text-emerald-600 hover:bg-emerald-100' : 'text-red-600 hover:bg-red-100'
        }`}
      >
        <X className="h-4 w-4" />
      </button>
    </div>
  );
}
