import { PATHS } from '@/shared/constants/paths';
import { ArrowRight, Coffee, Film, Layers } from 'lucide-react';
import Link from 'next/link';

/**
 * 비로그인 방문자에게 홈 우측에서 Contentria의 핵심 차별점과 블로그 개설 진입점을 안내하는 사이드바입니다.
 */
export default function GuestHomeSidebar() {
  return (
    <aside className="space-y-5 lg:sticky lg:top-24 lg:self-start">
      <div className="rounded-2xl border border-gray-200/80 bg-white p-5 shadow-sm">
        <h3 className="text-xs font-semibold text-gray-400">Contentria 특징</h3>
        <ul className="mt-3.5 space-y-3.5 text-xs text-gray-700">
          <li className="flex items-start gap-2.5">
            <Film className="mt-0.5 h-4 w-4 shrink-0 text-indigo-600" />
            <div className="space-y-0.5">
              <p className="font-semibold text-gray-900">글과 고화질 영상의 결합</p>
              <p className="break-keep leading-relaxed text-gray-500">
                글 상단에 고화질 동영상을 바로 올려 글과 함께 생생하게 전달합니다.
              </p>
            </div>
          </li>
          <li className="flex items-start gap-2.5">
            <Coffee className="mt-0.5 h-4 w-4 shrink-0 text-indigo-600" />
            <div className="space-y-0.5">
              <p className="font-semibold text-gray-900">글에서 이어지는 1:1 커피챗</p>
              <p className="break-keep leading-relaxed text-gray-500">
                외부 폼이나 오픈채팅 링크 없이 읽던 블로그에서 바로 대화를 신청하고 나눕니다.
              </p>
            </div>
          </li>
          <li className="flex items-start gap-2.5">
            <Layers className="mt-0.5 h-4 w-4 shrink-0 text-indigo-600" />
            <div className="space-y-0.5">
              <p className="font-semibold text-gray-900">주제별 멀티 블로그 운영</p>
              <p className="break-keep leading-relaxed text-gray-500">
                계정 하나로 커리어·일상·사이드 프로젝트 등 독립된 블로그(
                <span className="font-mono text-gray-700">/@slug</span>)를 분리해 운영합니다.
              </p>
            </div>
          </li>
        </ul>
      </div>

      <div className="rounded-2xl border border-gray-200/80 bg-white p-5 shadow-sm">
        <h2 className="text-base font-bold tracking-tight text-gray-900">나만의 블로그 시작하기</h2>
        <p className="mt-1.5 break-keep text-xs leading-relaxed text-gray-600">
          고유한 주소(<span className="font-mono text-indigo-600">/@slug</span>)로 블로그를 만들고
          글과 영상, 1:1 커피챗으로 독자와 연결되어 보세요.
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
    </aside>
  );
}
