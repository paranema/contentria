'use client';

import { useEffect, useState } from 'react';
import { CheckCircle2, Clock, Loader2, Play, RefreshCw, XCircle } from 'lucide-react';
import {
  AdminCurationJobProgress,
  CurationRunStatus,
  fetchAdminCurationStatusesAction,
  triggerAdminCurationAction,
} from '../../_api/admin';
import { formatAdminDate } from '../../_components/adminFormatters';

interface AdminCurationClientProps {
  initialJobs: AdminCurationJobProgress[];
}

function statusBadge(status: CurationRunStatus) {
  switch (status) {
    case 'RUNNING':
      return (
        <span className="inline-flex items-center gap-1 rounded-full bg-indigo-50 px-2.5 py-0.5 text-xs font-semibold text-indigo-700">
          <Loader2 className="h-3 w-3 animate-spin" />
          <span>수집 중</span>
        </span>
      );
    case 'COMPLETED':
      return (
        <span className="inline-flex items-center gap-1 rounded-full bg-emerald-50 px-2.5 py-0.5 text-xs font-semibold text-emerald-700">
          <CheckCircle2 className="h-3 w-3" />
          <span>완료</span>
        </span>
      );
    case 'FAILED':
      return (
        <span className="inline-flex items-center gap-1 rounded-full bg-red-50 px-2.5 py-0.5 text-xs font-semibold text-red-700">
          <XCircle className="h-3 w-3" />
          <span>실패</span>
        </span>
      );
    default:
      return (
        <span className="inline-flex items-center gap-1 rounded-full bg-gray-100 px-2.5 py-0.5 text-xs font-medium text-gray-600">
          <Clock className="h-3 w-3" />
          <span>대기</span>
        </span>
      );
  }
}

export default function AdminCurationClient({ initialJobs }: AdminCurationClientProps) {
  const [jobs, setJobs] = useState<AdminCurationJobProgress[]>(initialJobs);
  const [submittingType, setSubmittingType] = useState<string | null>(null);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);

  const hasRunningJob = jobs.some((job) => job.status === 'RUNNING');

  useEffect(() => {
    if (!hasRunningJob) return;

    let cancelled = false;
    const poll = async () => {
      const res = await fetchAdminCurationStatusesAction();
      if (!cancelled && res.success) {
        setJobs(res.data);
      }
    };

    const timer = window.setInterval(poll, 2000);
    return () => {
      cancelled = true;
      window.clearInterval(timer);
    };
  }, [hasRunningJob]);

  const handleRefresh = async () => {
    setErrorMessage(null);
    const res = await fetchAdminCurationStatusesAction();
    if (res.success) {
      setJobs(res.data);
    } else {
      setErrorMessage(res.error.message);
    }
  };

  const handleTrigger = async (type: string) => {
    if (submittingType === type) return;
    setErrorMessage(null);
    setSubmittingType(type);
    try {
      const res = await triggerAdminCurationAction(type);
      if (res.success) {
        setJobs((prev) => prev.map((job) => (job.type === type ? res.data : job)));
      } else {
        setErrorMessage(res.error.message);
      }
    } finally {
      setSubmittingType(null);
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-end sm:justify-between">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-gray-900">큐레이션 수동 수집</h1>
          <p className="mt-1 text-sm text-gray-500">
            외부에서도 서버 접속 없이 각 큐레이션 데이터를 즉시 재수집하고 진행률을 확인할 수
            있습니다.
          </p>
        </div>

        <button
          type="button"
          onClick={handleRefresh}
          className="shadow-xs inline-flex items-center gap-1.5 self-start rounded-xl border border-gray-200/80 bg-white px-3.5 py-2 text-xs font-semibold text-gray-700 transition-colors hover:bg-gray-50 hover:text-indigo-600 sm:self-auto"
        >
          <RefreshCw className="h-3.5 w-3.5" />
          <span>상태 새로고침</span>
        </button>
      </div>

      {errorMessage && (
        <div className="rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-xs font-medium text-red-700">
          {errorMessage}
        </div>
      )}

      <div className="space-y-3">
        {jobs.map((job) => {
          const isRunning = job.status === 'RUNNING';
          const isDisabled = isRunning || submittingType === job.type;
          const showProgressBar = isRunning || job.status === 'COMPLETED';

          return (
            <div
              key={job.type}
              className="rounded-2xl border border-gray-200/80 bg-white p-5 shadow-sm"
            >
              <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
                <div className="min-w-0">
                  <div className="flex flex-wrap items-center gap-2">
                    <h2 className="text-base font-bold text-gray-900">{job.label}</h2>
                    {statusBadge(job.status)}
                    <span className="text-xs text-gray-400">정기 {job.schedule}</span>
                  </div>
                  <p className="mt-1.5 break-keep text-xs leading-relaxed text-gray-600">
                    {job.message}
                  </p>
                  {job.finishedAt && (
                    <p className="mt-1 text-[11px] text-gray-400">
                      마지막 완료: {formatAdminDate(job.finishedAt)}
                    </p>
                  )}
                </div>

                <button
                  type="button"
                  disabled={isDisabled}
                  onClick={() => handleTrigger(job.type)}
                  className={`inline-flex shrink-0 items-center justify-center gap-1.5 rounded-xl px-4 py-2 text-xs font-semibold transition-colors ${
                    isDisabled
                      ? 'cursor-not-allowed bg-gray-100 text-gray-400'
                      : 'bg-slate-900 text-white hover:bg-indigo-600'
                  }`}
                >
                  {isRunning || submittingType === job.type ? (
                    <>
                      <Loader2 className="h-3.5 w-3.5 animate-spin" />
                      <span>수집 중...</span>
                    </>
                  ) : (
                    <>
                      <Play className="h-3.5 w-3.5" />
                      <span>수집 실행</span>
                    </>
                  )}
                </button>
              </div>

              {showProgressBar && (
                <div className="mt-4">
                  <div className="mb-1 flex items-center justify-between text-[11px] font-medium text-gray-500">
                    <span>진행률</span>
                    <span className="font-semibold tabular-nums text-gray-700">{job.percent}%</span>
                  </div>
                  <div
                    role="progressbar"
                    aria-label={`${job.label} 수집 진행률`}
                    aria-valuemin={0}
                    aria-valuemax={100}
                    aria-valuenow={job.percent}
                    className="h-2 w-full overflow-hidden rounded-full bg-gray-100"
                  >
                    <div
                      style={{ width: `${job.percent}%` }}
                      className={`h-full rounded-full transition-all duration-300 ${
                        job.status === 'COMPLETED' ? 'bg-emerald-500' : 'bg-indigo-600'
                      }`}
                    />
                  </div>
                </div>
              )}
            </div>
          );
        })}
      </div>
    </div>
  );
}
