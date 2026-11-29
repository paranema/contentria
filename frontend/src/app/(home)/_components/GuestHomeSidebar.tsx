import { PATHS } from '@/shared/constants/paths';
import { ArrowRight, BarChart3, Code2, Film } from 'lucide-react';
import Link from 'next/link';

/**
 * 비로그인 방문자에게 홈 우측에서 간결하게 블로그 개설을 안내하는 사이드바입니다.
 * 로그인 회원의 사이드바와 동일한 폭·위치에 배치하여 홈 화면 전체 레이아웃의 일관성을 유지합니다.
 */
export default function GuestHomeSidebar() {
  return (
    <aside className="space-y-5 lg:sticky lg:top-24 lg:self-start">
      <div className="rounded-2xl border border-gray-200/80 bg-white p-5 shadow-sm">
        <h2 className="text-base font-bold tracking-tight text-gray-900">나만의 블로그 시작하기</h2>
        <p className="mt-1.5 break-keep text-xs leading-relaxed text-gray-600">
          글과 고화질 동영상, 코드를 한곳에 기록하고 고유한 주소(
          <span className="font-mono text-indigo-600">/@slug</span>)로 발행해 보세요.
        </p>

        <div className="mt-4 flex flex-col gap-2">
          <Link
            href={PATHS.SIGNUP}
            className="inline-flex items-center justify-center gap-1.5 rounded-xl bg-indigo-600 px-4 py-2.5 text-xs font-semibold text-white transition hover:bg-indigo-700"
          >
            블로그 개설하기
            <ArrowRight className="h-3.5 w-3.5" />
          </Link>
          <Link
            href={PATHS.LOGIN}
            className="inline-flex items-center justify-center rounded-xl border border-gray-200 bg-white px-4 py-2 text-xs font-medium text-gray-700 transition hover:bg-gray-50"
          >
            기존 계정으로 로그인
          </Link>
        </div>
      </div>

      <div className="rounded-2xl border border-gray-200/80 bg-white p-5 shadow-sm">
        <h3 className="text-xs font-semibold text-gray-400">Contentria 특징</h3>
        <ul className="mt-3 space-y-3 text-xs text-gray-700">
          <li className="flex items-start gap-2.5">
            <Film className="mt-0.5 h-4 w-4 shrink-0 text-indigo-600" />
            <span className="break-keep leading-relaxed">
              글 상단에 최대 5분 길이의 적응형 HLS 동영상 첨부 지원
            </span>
          </li>
          <li className="flex items-start gap-2.5">
            <Code2 className="mt-0.5 h-4 w-4 shrink-0 text-indigo-600" />
            <span className="break-keep leading-relaxed">
              마크다운 단축키와 코드 하이라이팅, 표·콜아웃 에디터 제공
            </span>
          </li>
          <li className="flex items-start gap-2.5">
            <BarChart3 className="mt-0.5 h-4 w-4 shrink-0 text-indigo-600" />
            <span className="break-keep leading-relaxed">
              일별 독자 유입 추이와 인기 글을 확인하는 통계 대시보드
            </span>
          </li>
        </ul>
      </div>
    </aside>
  );
}
