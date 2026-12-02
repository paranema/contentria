import Link from 'next/link';
import { ArrowRight, Sparkles } from 'lucide-react';
import { PATHS } from '@/shared/constants/paths';

/**
 * 비로그인 방문자가 첫 화면을 특정 개인의 블로그가 아닌 플랫폼 탐색 홈으로 즉시 인지하도록 돕는 상단 소개 배너입니다.
 */
export default function GuestPlatformBanner() {
  return (
    <div className="shadow-2xs mb-8 flex flex-col justify-between gap-4 rounded-2xl border border-indigo-100/90 bg-gradient-to-r from-indigo-50/75 via-white to-slate-50/70 px-6 py-5 sm:flex-row sm:items-center sm:px-7 sm:py-6">
      <div className="space-y-1.5">
        <span className="inline-flex items-center gap-1.5 rounded-full border border-indigo-200/70 bg-white px-2.5 py-0.5 text-[11px] font-semibold text-indigo-700">
          <Sparkles className="h-3 w-3" />
          <span>글 · 동영상 · 1:1 커피챗 블로그 플랫폼</span>
        </span>
        <h2 className="break-keep text-lg font-bold tracking-tight text-gray-900 sm:text-xl">
          깊이 있는 글과 영상을 남기고, 독자와 바로 대화를 이어가세요
        </h2>
        <p className="break-keep text-xs leading-relaxed text-gray-600 sm:text-sm">
          다양한 크리에이터가 각자의 블로그(<span className="font-mono text-indigo-600">@slug</span>
          )에서 발행한 최신 이야기를 한곳에서 탐색할 수 있습니다.
        </p>
      </div>

      <div className="flex shrink-0 items-center gap-2">
        <Link
          href={PATHS.SIGNUP}
          className="shadow-xs inline-flex items-center justify-center gap-1.5 rounded-xl bg-indigo-600 px-4 py-2.5 text-xs font-semibold text-white transition hover:bg-indigo-700 sm:text-sm"
        >
          <span>블로그 시작하기</span>
          <ArrowRight className="h-4 w-4" />
        </Link>
      </div>
    </div>
  );
}
