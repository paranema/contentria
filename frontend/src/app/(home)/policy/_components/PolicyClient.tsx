'use client';

import { FileText, Globe, Lock, Mail, ShieldCheck } from 'lucide-react';
import { usePathname, useRouter, useSearchParams } from 'next/navigation';
import { ReactNode, useEffect, useState } from 'react';

type PolicyTab = 'privacy' | 'terms';

interface SectionTocItem {
  id: string;
  label: string;
}

const PRIVACY_TOC: SectionTocItem[] = [
  { id: 'privacy-1', label: '1. 개인정보의 처리 목적' },
  { id: 'privacy-2', label: '2. 처리하는 개인정보 항목 및 근거' },
  { id: 'privacy-3', label: '3. 개인정보의 처리 및 보유 기간' },
  { id: 'privacy-4', label: '4. 개인정보의 제3자 제공' },
  { id: 'privacy-5', label: '5. 개인정보 처리업무의 위탁' },
  { id: 'privacy-6', label: '6. 개인정보의 국외 이전' },
  { id: 'privacy-7', label: '7. 개인정보의 파기 절차 및 방법' },
  { id: 'privacy-8', label: '8. 정보주체의 권리·의무 및 행사 방법' },
  { id: 'privacy-9', label: '9. 개인정보의 안전성 확보조치' },
  { id: 'privacy-10', label: '10. 자동 수집 장치(쿠키) 운영 및 거부' },
  { id: 'privacy-11', label: '11. 개인정보 보호책임자 및 고충처리' },
  { id: 'privacy-12', label: '12. 권익침해 구제방법' },
  { id: 'privacy-13', label: '13. 개인정보 처리방침의 변경' },
];

const TERMS_TOC: SectionTocItem[] = [
  { id: 'terms-1', label: '제1조 (목적)' },
  { id: 'terms-2', label: '제2조 (정의)' },
  { id: 'terms-3', label: '제3조 (약관의 게시와 개정)' },
  { id: 'terms-4', label: '제4조 (이용계약 체결 및 가입 제한)' },
  { id: 'terms-5', label: '제5조 (계정 관리 및 보안)' },
  { id: 'terms-6', label: '제6조 (서비스의 제공 및 변경)' },
  { id: 'terms-7', label: '제7조 (서비스의 일시 중단)' },
  { id: 'terms-8', label: '제8조 (회원의 의무 및 금지행위)' },
  { id: 'terms-9', label: '제9조 (회사의 의무)' },
  { id: 'terms-10', label: '제10조 (게시물의 저작권 및 관리)' },
  { id: 'terms-11', label: '제11조 (회원 탈퇴 및 게시물 유지)' },
  { id: 'terms-12', label: '제12조 (이용제한 및 계약 해지)' },
  { id: 'terms-13', label: '제13조 (책임제한)' },
  { id: 'terms-14', label: '제14조 (준거법 및 관할법원)' },
];

export default function PolicyClient() {
  const router = useRouter();
  const pathname = usePathname();
  const searchParams = useSearchParams();
  const tabParam = searchParams.get('tab');
  const [activeTab, setActiveTab] = useState<PolicyTab>(tabParam === 'terms' ? 'terms' : 'privacy');

  useEffect(() => {
    setActiveTab(tabParam === 'terms' ? 'terms' : 'privacy');
  }, [tabParam]);

  const handleTabClick = (tab: PolicyTab) => {
    setActiveTab(tab);
    const params = new URLSearchParams(searchParams.toString());
    params.set('tab', tab);
    router.replace(`${pathname}?${params.toString()}`, { scroll: false });
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  const isPrivacy = activeTab === 'privacy';
  const tocItems = isPrivacy ? PRIVACY_TOC : TERMS_TOC;

  return (
    <div className="min-h-full bg-gray-50/50">
      {/* 상단 정책 헤더 및 탭 전환 영역 */}
      <div className="border-b border-gray-200/80 bg-white">
        <div className="mx-auto max-w-6xl px-6 pb-6 pt-10 sm:pt-12">
          <div className="inline-flex items-center gap-1.5 rounded-full bg-indigo-50 px-3 py-1 text-xs font-semibold text-indigo-600">
            {isPrivacy ? (
              <ShieldCheck className="h-3.5 w-3.5" />
            ) : (
              <FileText className="h-3.5 w-3.5" />
            )}
            <span>약관 및 정책</span>
          </div>

          <h1 className="mt-3 text-2xl font-extrabold tracking-tight text-gray-900 sm:text-3xl">
            {isPrivacy ? '개인정보처리방침' : '서비스 이용약관'}
          </h1>

          <p className="mt-2 max-w-2xl break-keep text-sm leading-relaxed text-gray-600">
            {isPrivacy
              ? 'Contentria는 「개인정보 보호법」 등 관계 법령을 준수하며, 회원의 개인정보를 최소한으로 수집하고 안전하게 처리합니다.'
              : 'Contentria가 제공하는 블로그 플랫폼 서비스의 이용 조건과 회원 및 회사의 권리·의무를 안내합니다.'}
          </p>

          <div className="mt-4 flex flex-wrap items-center gap-x-4 gap-y-1 text-xs text-gray-400">
            <span>공고일: 2026년 12월 1일</span>
            <span>·</span>
            <span>시행일: 2026년 12월 1일</span>
          </div>

          <div
            role="tablist"
            aria-label="정책 문서 선택"
            className="mt-6 inline-flex rounded-xl bg-gray-100 p-1"
          >
            <button
              type="button"
              role="tab"
              aria-selected={isPrivacy}
              onClick={() => handleTabClick('privacy')}
              className={`rounded-lg px-4 py-2 text-sm font-semibold transition-colors ${
                isPrivacy
                  ? 'bg-white text-indigo-600 shadow-sm'
                  : 'text-gray-600 hover:text-gray-900'
              }`}
            >
              개인정보처리방침
            </button>
            <button
              type="button"
              role="tab"
              aria-selected={!isPrivacy}
              onClick={() => handleTabClick('terms')}
              className={`rounded-lg px-4 py-2 text-sm font-semibold transition-colors ${
                !isPrivacy
                  ? 'bg-white text-indigo-600 shadow-sm'
                  : 'text-gray-600 hover:text-gray-900'
              }`}
            >
              서비스 이용약관
            </button>
          </div>
        </div>
      </div>

      {/* 본문 및 우측 조항 바로가기 목차 */}
      <div className="mx-auto max-w-6xl px-4 py-8 sm:px-6 lg:grid lg:grid-cols-[minmax(0,1fr)_250px] lg:items-start lg:gap-10 lg:py-12">
        <div className="rounded-2xl border border-gray-200/80 bg-white p-6 shadow-sm sm:p-10">
          {isPrivacy ? <PrivacyPolicyContent /> : <TermsOfServiceContent />}
        </div>

        <aside className="hidden lg:sticky lg:top-24 lg:block lg:max-h-[calc(100vh-8rem)] lg:overflow-y-auto">
          <nav
            aria-label="조항 목차"
            className="rounded-2xl border border-gray-200/80 bg-white p-5 shadow-sm"
          >
            <p className="mb-3 text-xs font-bold tracking-wider text-gray-900">조항 바로가기</p>
            <ul className="space-y-1.5 text-xs">
              {tocItems.map((item) => (
                <li key={item.id}>
                  <a
                    href={`#${item.id}`}
                    className="block rounded-md px-2 py-1 text-gray-500 transition-colors hover:bg-gray-50 hover:text-indigo-600"
                  >
                    {item.label}
                  </a>
                </li>
              ))}
            </ul>
          </nav>
        </aside>
      </div>
    </div>
  );
}

function PolicySection({
  id,
  title,
  children,
}: {
  id: string;
  title: string;
  children: ReactNode;
}) {
  return (
    <section
      id={id}
      className="scroll-mt-24 border-b border-gray-100 py-7 first:pt-0 last:border-b-0 last:pb-0"
    >
      <h2 className="text-lg font-bold tracking-tight text-gray-900 sm:text-xl">{title}</h2>
      <div className="mt-3 space-y-3 break-keep text-sm leading-relaxed text-gray-700">
        {children}
      </div>
    </section>
  );
}

function PrivacyPolicyContent() {
  return (
    <div>
      {/* 주요 개인정보 처리 표시 요약 카드 */}
      <div className="mb-8 rounded-2xl border border-indigo-100 bg-indigo-50/40 p-5">
        <p className="mb-3 text-xs font-bold tracking-wider text-indigo-700">
          주요 개인정보 처리 요약
        </p>
        <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
          <div className="rounded-xl bg-white p-3.5 shadow-sm">
            <div className="flex items-center gap-1.5 text-xs font-semibold text-gray-900">
              <Lock className="h-3.5 w-3.5 text-indigo-600" />
              최소 수집 및 익명 통계
            </div>
            <p className="mt-1 break-keep text-xs leading-relaxed text-gray-600">
              이메일·인증 정보와 공개 프로필만 처리하며, 방문 통계는 IP 원문을 저장하지 않고 일방향
              익명 키만 사용합니다.
            </p>
          </div>
          <div className="rounded-xl bg-white p-3.5 shadow-sm">
            <div className="flex items-center gap-1.5 text-xs font-semibold text-gray-900">
              <Globe className="h-3.5 w-3.5 text-indigo-600" />
              처리 위탁 및 국외 이전
            </div>
            <p className="mt-1 break-keep text-xs leading-relaxed text-gray-600">
              인증 메일(NHN Cloud), 소셜 로그인·봇 방지(Google), 미디어 저장·전송(Cloudflare) 업무만
              위탁합니다.
            </p>
          </div>
          <div className="rounded-xl bg-white p-3.5 shadow-sm">
            <div className="flex items-center gap-1.5 text-xs font-semibold text-gray-900">
              <Mail className="h-3.5 w-3.5 text-indigo-600" />
              열람·정정·탈퇴 및 문의
            </div>
            <p className="mt-1 break-keep text-xs leading-relaxed text-gray-600">
              대시보드 설정에서 즉시 수정·탈퇴할 수 있으며, 문의는 help@contentria.com으로
              접수합니다.
            </p>
          </div>
        </div>
      </div>

      <p className="mb-6 break-keep text-sm leading-relaxed text-gray-600">
        Contentria(이하 &quot;회사&quot;)는 「개인정보 보호법」 제30조에 따라 정보주체의 개인정보를
        보호하고 이와 관련한 고충을 신속하고 원활하게 처리할 수 있도록 다음과 같이 개인정보
        처리방침을 수립·공개합니다.
      </p>

      <PolicySection id="privacy-1" title="1. 개인정보의 처리 목적">
        <p>
          회사는 다음의 목적을 위하여 최소한의 개인정보를 처리합니다. 처리하고 있는 개인정보는
          다음의 목적 이외의 용도로는 이용되지 않으며, 이용 목적이 변경되는 경우에는 「개인정보
          보호법」 제18조에 따라 별도의 동의를 받는 등 필요한 조치를 이행합니다.
        </p>
        <ul className="list-disc space-y-1.5 pl-5">
          <li>
            <strong>회원 가입 및 계정 관리:</strong> 회원 가입 의사 및 이메일 소유권 확인, 로그인
            인증, 소셜 계정 연동·해제, 회원자격 유지·관리, 서비스 부정이용 방지, 중요 보안 안내 및
            고지·통지, 민원·고충 처리
          </li>
          <li>
            <strong>서비스 제공:</strong> 블로그 개설·운영, 게시글·이미지·동영상 작성·변환·스트리밍
            제공, 구독·댓글·좋아요·알림 기능 제공, 블로그 및 게시글 방문 통계 산출
          </li>
          <li>
            <strong>보안 및 부정 이용 방지:</strong> 자동화 스크립트 및 봇을 통한 대량 가입·무차별
            대입 공격 차단(Google reCAPTCHA), 비정상 접근 탐지 및 시스템 안전성 확보
          </li>
        </ul>
      </PolicySection>

      <PolicySection id="privacy-2" title="2. 처리하는 개인정보의 항목 및 수집 근거">
        <p>
          회사는 「개인정보 보호법」 제15조 제1항 제4호(정보주체와의 계약 체결 및 이행) 및 법령상
          의무 준수를 위하여 아래와 같은 개인정보 항목을 처리합니다.
        </p>
        <div className="overflow-x-auto rounded-xl border border-gray-200">
          <table className="w-full text-left text-xs sm:text-sm">
            <thead className="border-b border-gray-200 bg-gray-50 text-gray-700">
              <tr>
                <th className="px-4 py-2.5 font-semibold">구분</th>
                <th className="px-4 py-2.5 font-semibold">처리 항목</th>
                <th className="px-4 py-2.5 font-semibold">처리 근거 및 비고</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-100">
              <tr>
                <td className="whitespace-nowrap px-4 py-3 font-medium text-gray-900">
                  이메일 회원가입
                </td>
                <td className="px-4 py-3">이메일 주소, 비밀번호(단방향 암호화 해시)</td>
                <td className="px-4 py-3 text-gray-600">이용계약 체결 및 이행 (필수)</td>
              </tr>
              <tr>
                <td className="whitespace-nowrap px-4 py-3 font-medium text-gray-900">
                  Google 소셜 로그인
                </td>
                <td className="px-4 py-3">
                  Google 계정 고유 식별자(sub), 이메일 주소, 프로필 사진 URL(미설정 시 초기 반영)
                </td>
                <td className="px-4 py-3 text-gray-600">
                  이용계약 체결 및 이행 (소셜 공급자의 실명 정보는 수집·사용하지 않음)
                </td>
              </tr>
              <tr>
                <td className="whitespace-nowrap px-4 py-3 font-medium text-gray-900">
                  공개 프로필
                </td>
                <td className="px-4 py-3">
                  표시 이름(가입 시 임의 생성 후 변경 가능), 프로필 이미지
                </td>
                <td className="px-4 py-3 text-gray-600">블로그·게시글·댓글 작성자 표시</td>
              </tr>
              <tr>
                <td className="whitespace-nowrap px-4 py-3 font-medium text-gray-900">
                  방문 통계 집계
                </td>
                <td className="px-4 py-3">
                  당일 날짜·접속 IP·User-Agent를 일방향 해시한 일일 익명 방문자 키, 유입 도메인
                  (Referer 호스트명), 열람 일시
                </td>
                <td className="px-4 py-3 text-gray-600">
                  클라이언트 IP 원문 및 상세 Referer 경로·쿼리스트링은 통계 DB에 저장하지 않음
                </td>
              </tr>
              <tr>
                <td className="whitespace-nowrap px-4 py-3 font-medium text-gray-900">
                  보안 및 접속 기록
                </td>
                <td className="px-4 py-3">
                  접속 IP 주소, 접속 일시, 세션 쿠키(인증 토큰), reCAPTCHA 검증 토큰·점수
                </td>
                <td className="px-4 py-3 text-gray-600">
                  부정이용 방지 및 「통신비밀보호법」 준수
                </td>
              </tr>
            </tbody>
          </table>
        </div>
        <p className="text-xs text-gray-500">
          ※ 회사는 만 14세 이상인 경우에 한하여 회원가입을 허용하며, 법정대리인의 동의가 필요한 만
          14세 미만 아동의 개인정보를 수집하지 않습니다.
        </p>
      </PolicySection>

      <PolicySection id="privacy-3" title="3. 개인정보의 처리 및 보유 기간">
        <p>
          회사는 법령에 따른 개인정보 보유·이용기간 또는 수집 시 안내한 보유·이용기간 내에서
          개인정보를 처리·보유하며, 목적이 달성되면 지체 없이 파기합니다.
        </p>
        <ul className="list-disc space-y-1.5 pl-5">
          <li>
            <strong>회원 계정 및 자격증명 정보:</strong> 회원 탈퇴 시까지 (탈퇴 확정 즉시 이메일
            익명화 및 비밀번호·소셜 자격증명 영구 삭제. 단, 관계 법령 위반에 따른 수사·조사가 진행
            중인 경우에는 해당 절차 종료 시까지)
          </li>
          <li>
            <strong>이메일 인증 시도 및 재설정 토큰:</strong> 인증 목적 달성 시 또는 유효시간 만료
            (인증 코드 10분, 비밀번호 설정·재설정 링크 30분) 후 지체 없이 파기
          </li>
          <li>
            <strong>통계 산출용 원본 방문 기록(일일 익명 방문자 키):</strong> 방문일로부터{' '}
            <strong>90일</strong> 보관 후 자동 삭제
          </li>
          <li>
            <strong>웹사이트 로그인 및 접속에 관한 기록:</strong> 「통신비밀보호법」 제15조의2 및
            동법 시행령 제41조에 따라 <strong>3개월</strong> 보관
          </li>
        </ul>
      </PolicySection>

      <PolicySection id="privacy-4" title="4. 개인정보의 제3자 제공">
        <p>
          회사는 정보주체의 개인정보를 제1조에서 명시한 목적 범위 내에서만 처리하며, 정보주체의 사전
          동의나 법률의 특별한 규정 등 「개인정보 보호법」 제17조 및 제18조에 해당하는 경우에만
          개인정보를 제3자에게 제공합니다. 현재 회사는 회원의 개인정보를 외부 제3자에게 제공하고
          있지 않습니다.
        </p>
      </PolicySection>

      <PolicySection id="privacy-5" title="5. 개인정보 처리업무의 위탁">
        <p>
          회사는 원활한 서비스 제공을 위하여 다음과 같이 개인정보 처리업무를 외부 전문사업자에게
          위탁하고 있습니다.
        </p>
        <div className="overflow-x-auto rounded-xl border border-gray-200">
          <table className="w-full text-left text-xs sm:text-sm">
            <thead className="border-b border-gray-200 bg-gray-50 text-gray-700">
              <tr>
                <th className="px-4 py-2.5 font-semibold">수탁자</th>
                <th className="px-4 py-2.5 font-semibold">위탁 업무 내용</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-100">
              <tr>
                <td className="whitespace-nowrap px-4 py-3 font-medium text-gray-900">
                  엔에이치엔클라우드(주) (NHN Cloud)
                </td>
                <td className="px-4 py-3">
                  회원가입·로그인 인증 코드, 비밀번호 설정·재설정 링크, 계정 보안 알림 이메일 발송
                </td>
              </tr>
              <tr>
                <td className="whitespace-nowrap px-4 py-3 font-medium text-gray-900">
                  Google LLC
                </td>
                <td className="px-4 py-3">
                  Google 계정 기반 소셜 로그인(OAuth 2.0) 인증 및 reCAPTCHA 기반 자동화 봇 차단
                </td>
              </tr>
              <tr>
                <td className="whitespace-nowrap px-4 py-3 font-medium text-gray-900">
                  Cloudflare, Inc.
                </td>
                <td className="px-4 py-3">
                  업로드 이미지·동영상 미디어 저장(R2), 영상 변환 큐(Queues) 및 콘텐츠 전송 네트워크
                  (CDN) 운영
                </td>
              </tr>
            </tbody>
          </table>
        </div>
        <p>
          회사는 위탁계약 체결 시 「개인정보 보호법」 제26조에 따라 위탁업무 수행 목적 외 개인정보
          처리 금지, 기술적·관리적 보호조치, 재위탁 제한, 수탁자에 대한 관리·감독, 손해배상 등
          책임에 관한 사항을 문서에 명시하고 수탁자가 개인정보를 안전하게 처리하는지를 감독합니다.
        </p>
      </PolicySection>

      <PolicySection id="privacy-6" title="6. 개인정보의 국외 이전">
        <p>
          회사는 글로벌 인증·보안 및 클라우드 미디어 인프라를 이용함에 따라 「개인정보 보호법」
          제28조의8 제1항 제3호(계약 체결·이행을 위한 처리위탁·보관)에 의거하여 아래와 같이
          개인정보를 국외에서 처리·보관하고 있습니다.
        </p>
        <div className="overflow-x-auto rounded-xl border border-gray-200">
          <table className="w-full text-left text-xs sm:text-sm">
            <thead className="border-b border-gray-200 bg-gray-50 text-gray-700">
              <tr>
                <th className="px-3.5 py-2.5 font-semibold">이전받는 자 (연락처)</th>
                <th className="px-3.5 py-2.5 font-semibold">이전 국가</th>
                <th className="px-3.5 py-2.5 font-semibold">이전 일시 및 방법</th>
                <th className="px-3.5 py-2.5 font-semibold">이전 항목</th>
                <th className="px-3.5 py-2.5 font-semibold">이용 목적 및 보유 기간</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-100">
              <tr>
                <td className="px-3.5 py-3 font-medium text-gray-900">
                  Google LLC
                  <span className="mt-0.5 block text-xs font-normal text-gray-500">
                    googlekrsupport@google.com
                  </span>
                </td>
                <td className="whitespace-nowrap px-3.5 py-3">미국 등 글로벌 리전</td>
                <td className="px-3.5 py-3">
                  소셜 로그인 또는 인증 요청 시 암호화 네트워크(TLS)를 통한 실시간 전송
                </td>
                <td className="px-3.5 py-3">
                  OAuth 식별 토큰·이메일·프로필 이미지 URL, 접속 IP·브라우저 환경·reCAPTCHA 검증
                  신호
                </td>
                <td className="px-3.5 py-3">
                  소셜 인증 및 자동화 봇 차단 수행 후 관련 정책 기간 내 보유·파기
                </td>
              </tr>
              <tr>
                <td className="px-3.5 py-3 font-medium text-gray-900">
                  Cloudflare, Inc.
                  <span className="mt-0.5 block text-xs font-normal text-gray-500">
                    privacyquestions@cloudflare.com
                  </span>
                </td>
                <td className="whitespace-nowrap px-3.5 py-3">미국 등 글로벌 리전</td>
                <td className="px-3.5 py-3">
                  미디어 업로드 및 콘텐츠 열람 시 암호화 네트워크(TLS)를 통한 전송·보관
                </td>
                <td className="px-3.5 py-3">
                  업로드한 이미지·동영상 파일 및 미디어 요청 시 접속 IP·HTTP 헤더
                </td>
                <td className="px-3.5 py-3">
                  미디어 저장·스트리밍 제공 목적 달성 또는 게시물 연결 해제 후 정리 시까지
                </td>
              </tr>
            </tbody>
          </table>
        </div>
        <p>
          <strong>국외 이전 거부 방법 및 거부 시 효과:</strong> 정보주체는 개인정보 보호책임자
          (help@contentria.com)에게 문의하거나 대시보드 계정 설정에서 회원 탈퇴를 진행하여
          개인정보의 국외 이전을 거부할 수 있습니다. 다만 필수 보안 검증(reCAPTCHA) 및 미디어 전송
          인프라 특성상 국외 이전을 거부하실 경우 회원가입·로그인 또는 이미지·동영상 기능 이용이
          제한될 수 있습니다.
        </p>
      </PolicySection>

      <PolicySection id="privacy-7" title="7. 개인정보의 파기 절차 및 방법">
        <p>
          회사는 개인정보 보유기간의 경과, 처리목적 달성 등 개인정보가 불필요하게 되었을 때에는 지체
          없이 해당 개인정보를 파기합니다.
        </p>
        <ul className="list-disc space-y-1.5 pl-5">
          <li>
            <strong>회원 탈퇴 시 즉시 익명화·파기:</strong> 회원이 탈퇴를 확정하면 계정 상태를
            탈퇴로 전환함과 동시에 대표 이메일 주소를 복구 불가능한 형태로 즉시 익명화하고, 비밀번호
            해시 및 연결된 소셜 로그인 자격증명을 데이터베이스에서 즉시 삭제합니다.
          </li>
          <li>
            <strong>미연결 미디어 자동 정리:</strong> 게시글에서 삭제되었거나 작성 중 첨부가 취소된
            이미지·동영상 파일은 연결 해제 후 유예 기간(7일, 미완료 업로드는 24시간) 경과 시 정기
            정리 배치를 통해 스토리지 원본 객체와 DB 기록을 영구 삭제합니다.
          </li>
          <li>
            <strong>파기 방법:</strong> 전자적 파일 형태로 기록·저장된 개인정보는 기록을 재생할 수
            없는 기술적 방법을 사용하여 영구 삭제합니다.
          </li>
        </ul>
      </PolicySection>

      <PolicySection id="privacy-8" title="8. 정보주체와 법정대리인의 권리·의무 및 행사 방법">
        <ul className="list-disc space-y-1.5 pl-5">
          <li>
            회원은 언제든지 대시보드의 <strong>설정</strong> 화면에서 본인의 프로필 표시 이름, 대표
            이메일 주소, 비밀번호, 연결된 소셜 계정을 직접 조회·변경하거나 회원 탈퇴를 통해 개인정보
            수집·이용 동의를 철회할 수 있습니다.
          </li>
          <li>
            정보주체는 회사에 대해 이메일(help@contentria.com) 등을 통하여 개인정보 열람, 정정·삭제,
            처리정지를 요구할 수 있으며 회사는 이에 대해 지체 없이 조치합니다.
          </li>
          <li>
            권리 행사는 정보주체의 법정대리인이나 위임을 받은 자 등 대리인을 통하여 하실 수도
            있으며, 이 경우 「개인정보 처리 방법에 관한 고시」 별지 제11호 서식에 따른 위임장을
            제출하셔야 합니다.
          </li>
        </ul>
      </PolicySection>

      <PolicySection id="privacy-9" title="9. 개인정보의 안전성 확보조치">
        <p>
          회사는 「개인정보 보호법」 제29조에 따라 다음과 같이 안전성 확보에 필요한 기술적·관리적
          보호조치를 시행하고 있습니다.
        </p>
        <ul className="list-disc space-y-1.5 pl-5">
          <li>
            <strong>비밀번호 및 인증 코드 암호화:</strong> 비밀번호와 1회용 이메일 인증 코드는
            원문을 저장하지 않고 안전한 단방향 암호화 해시로만 보관합니다.
          </li>
          <li>
            <strong>데이터베이스 최소 권한 분리:</strong> 애플리케이션 프로세스별로 데이터베이스
            접속 역할(Role)을 분리하여 웹 API 서버는 스키마 변경 권한 없이 허용된 데이터 조작(DML)만
            수행하도록 통제합니다.
          </li>
          <li>
            <strong>업로드 이미지 메타데이터 제거:</strong> 회원이 업로드하는 JPEG 이미지에서 촬영
            위치(GPS)·기기 정보 등 민감한 EXIF 메타데이터를 재인코딩 과정을 통해 자동 제거합니다.
          </li>
          <li>
            <strong>전송 구간 암호화 및 세션 무효화:</strong> 모든 통신 구간에 HTTPS(TLS) 암호화를
            적용하며, 비밀번호 변경·이메일 변경·회원 탈퇴 시 기존에 발급된 다른 기기의 세션을 즉시
            무효화합니다.
          </li>
        </ul>
      </PolicySection>

      <PolicySection id="privacy-10" title="10. 개인정보 자동 수집 장치(쿠키)의 설치·운영 및 거부">
        <ul className="list-disc space-y-1.5 pl-5">
          <li>
            <strong>쿠키의 사용 목적:</strong> 회사는 로그인 인증 상태를 안전하게 유지하기 위하여
            자바스크립트 접근이 차단된 보안 쿠키(HttpOnly 쿠키: <code>accessToken</code>,{' '}
            <code>refreshToken</code>)를 사용합니다.
          </li>
          <li>
            회사는 맞춤형 광고 전송이나 외부 제3자 행태정보 추적을 위한 마케팅 쿠키를 사용하지
            않습니다.
          </li>
          <li>
            <strong>쿠키 설치 거부 방법:</strong> 이용자는 웹 브라우저 옵션 설정을 통해 모든 쿠키를
            허용하거나 저장을 거부할 수 있습니다. 다만 쿠키 저장을 거부할 경우 로그인이 필요한
            글쓰기, 대시보드, 구독·댓글·좋아요 기능 이용이 제한됩니다.
          </li>
        </ul>
      </PolicySection>

      <PolicySection id="privacy-11" title="11. 개인정보 보호책임자 및 고충처리 부서">
        <p>
          회사는 개인정보 처리에 관한 업무를 총괄해서 책임지고, 개인정보 처리와 관련한 정보주체의
          불만처리 및 피해구제 등을 위하여 아래와 같이 개인정보 보호책임자 및 담당 창구를 운영하고
          있습니다.
        </p>
        <div className="rounded-xl border border-gray-200 bg-gray-50/70 px-4 py-3 text-xs sm:text-sm">
          <p>
            <strong>개인정보 보호책임자 및 담당 창구:</strong> Contentria 개인정보 보호담당
          </p>
          <p className="mt-1">
            <strong>이메일 문의:</strong>{' '}
            <a href="mailto:help@contentria.com" className="font-medium text-indigo-600 underline">
              help@contentria.com
            </a>
          </p>
        </div>
      </PolicySection>

      <PolicySection id="privacy-12" title="12. 권익침해 구제방법">
        <p>
          정보주체는 개인정보 침해로 인한 구제를 받기 위하여 아래 기관에 분쟁해결이나 상담 등을
          신청할 수 있습니다.
        </p>
        <ul className="list-disc space-y-1 pl-5">
          <li>개인정보분쟁조정위원회: (국번없이) 1833-6972 / www.kopico.go.kr</li>
          <li>개인정보침해신고센터 (한국인터넷진흥원): (국번없이) 118 / privacy.kisa.or.kr</li>
          <li>대검찰청 사이버수사과: (국번없이) 1301 / www.spo.go.kr</li>
          <li>경찰청 사이버범죄신고시스템: (국번없이) 182 / ecrm.cyber.go.kr</li>
        </ul>
      </PolicySection>

      <PolicySection id="privacy-13" title="13. 개인정보 처리방침의 변경">
        <p>
          이 개인정보 처리방침은 <strong>2026년 12월 1일</strong>부터 적용됩니다. 법령 및 서비스
          변경사항의 추가·삭제·정정이 있는 경우에는 시행 최소 7일 전부터 서비스 내 공지사항 또는 본
          페이지를 통하여 고지합니다.
        </p>
      </PolicySection>
    </div>
  );
}

function TermsOfServiceContent() {
  return (
    <div>
      <PolicySection id="terms-1" title="제1조 (목적)">
        <p>
          이 약관은 Contentria(이하 &quot;회사&quot;)가 제공하는 블로그 및 콘텐츠 퍼블리싱 플랫폼
          서비스(이하 &quot;서비스&quot;)의 이용과 관련하여 회사와 회원 간의 권리, 의무, 책임사항 및
          기타 필요한 사항을 규정함을 목적으로 합니다.
        </p>
      </PolicySection>

      <PolicySection id="terms-2" title="제2조 (정의)">
        <p>이 약관에서 사용하는 용어의 정의는 다음과 같습니다.</p>
        <ul className="list-disc space-y-1.5 pl-5">
          <li>
            <strong>&quot;서비스&quot;</strong>라 함은 회사가 제공하는 블로그 개설·운영, 콘텐츠
            작성·게시·열람, 이미지·동영상 스트리밍, 구독·좋아요·댓글·알림, 방문 통계 등 일체의 웹
            기반 서비스를 말합니다.
          </li>
          <li>
            <strong>&quot;회원&quot;</strong>이라 함은 이 약관에 동의하여 회사와 이용계약을 체결하고
            계정을 부여받아 서비스를 이용하는 자를 말합니다.
          </li>
          <li>
            <strong>&quot;계정&quot;</strong>이라 함은 회원의 식별과 서비스 이용을 위하여 이메일
            소유권 검증 또는 소셜 로그인(Google) 인증을 통해 생성된 고유 식별 단위를 말합니다.
          </li>
          <li>
            <strong>&quot;블로그 주소(Slug)&quot;</strong>라 함은 회원이 개설한 블로그를 식별하기
            위해 지정한 고유 경로 문자열(<code>/@주소</code>)을 말합니다.
          </li>
          <li>
            <strong>&quot;게시물&quot;</strong>이라 함은 회원이 서비스를 이용하면서
            작성·업로드·공개한 글, 요약문, 이미지, 동영상, 코드, 표, 댓글, 답글, 링크 등 일체의 정보
            및 콘텐츠를 말합니다.
          </li>
        </ul>
      </PolicySection>

      <PolicySection id="terms-3" title="제3조 (약관의 게시와 개정)">
        <p>
          회사는 이 약관의 내용을 회원이 쉽게 확인할 수 있도록 서비스 화면 하단(푸터) 및 인증 화면에
          게시합니다. 회사는 「약관의 규제에 관한 법률」, 「정보통신망 이용촉진 및 정보보호 등에
          관한 법률」 등 관계 법령을 위배하지 않는 범위에서 이 약관을 개정할 수 있습니다.
        </p>
        <p>
          회사가 약관을 개정할 경우에는 적용일자 및 개정사유를 명시하여 적용일자 7일 전부터 서비스
          내 공지합니다. 다만 회원에게 불리하거나 권리·의무에 중대한 변경을 가져오는 개정의 경우에는
          적용일자 30일 전부터 공지하고 등록된 이메일 등을 통해 안내합니다.
        </p>
      </PolicySection>

      <PolicySection id="terms-4" title="제4조 (이용계약의 체결 및 가입 제한)">
        <p>
          이용계약은 가입신청자가 약관 및 개인정보처리방침의 내용에 동의한 뒤 이메일 인증 또는 소셜
          로그인 인증 절차를 완료함으로써 체결됩니다.
        </p>
        <p>
          회사는 다음 각 호에 해당하는 신청에 대하여는 승낙을 거절하거나 사후에 이용계약을 해지할 수
          있습니다.
        </p>
        <ul className="list-disc space-y-1 pl-5">
          <li>만 14세 미만인 자가 가입을 신청한 경우</li>
          <li>타인의 이메일 주소나 소셜 계정을 도용하거나 허위 정보를 기재한 경우</li>
          <li>
            운영 제재(계정 정지 등)를 받은 회원이 제재를 우회하기 위해 중복 가입을 시도하는 경우
          </li>
          <li>자동화된 수단(봇·스크립트)을 이용하여 비정상적으로 가입을 시도하는 경우</li>
        </ul>
      </PolicySection>

      <PolicySection id="terms-5" title="제5조 (계정 관리 및 보안)">
        <p>
          회원은 자신의 계정 비밀번호 및 인증 수단이 제3자에게 노출되지 않도록 선량한 관리자의
          주의의무를 다하여야 합니다. 회사는 계정 탈취를 방지하기 위하여 대표 이메일 변경 및 회원
          탈퇴 시 현재 등록된 이메일 주소로 발송된 인증 코드를 통한 재확인 절차를 요구할 수
          있습니다.
        </p>
      </PolicySection>

      <PolicySection id="terms-6" title="제6조 (서비스의 제공 및 변경)">
        <p>회사는 회원에게 다음과 같은 서비스를 제공합니다.</p>
        <ul className="list-disc space-y-1.5 pl-5">
          <li>개인 블로그 개설(계정당 최대 3개) 및 카테고리 트리 편집 기능</li>
          <li>
            마크다운 기반 글 작성·임시 저장·발행·비공개 전환 및 이전 게시글 주소 자동 연결 기능
          </li>
          <li>본문 이미지 업로드 및 게시글 상단 동영상 첨부·적응형 스트리밍(HLS) 재생 기능</li>
          <li>블로그 구독, 게시글 좋아요, 댓글·답글 작성 및 알림 수신 기능</li>
          <li>블로그 및 게시글별 방문·조회 통계 대시보드 제공</li>
        </ul>
        <p>
          회사는 운영상·기술상의 필요에 따라 제공하는 서비스의 세부 기능이나 업로드 용량·길이 한도
          (이미지 파일당 10MB·일일 100MB, 동영상 파일당 500MB·5분 이하 등)를 합리적인 범위 내에서
          조정할 수 있습니다.
        </p>
      </PolicySection>

      <PolicySection id="terms-7" title="제7조 (서비스의 일시 중단)">
        <p>
          회사는 서버·네트워크·클라우드 스토리지 등 정보통신설비의 보수점검, 교체, 장애 또는 통신
          두절 등의 사유가 발생한 경우 서비스 제공을 일시적으로 중단할 수 있습니다. 이 경우 사전에
          공지하며, 예측할 수 없는 긴급한 사정이 있는 경우 사후에 지체 없이 공지합니다.
        </p>
      </PolicySection>

      <PolicySection id="terms-8" title="제8조 (회원의 의무 및 금지행위)">
        <p>회원은 서비스를 이용함에 있어 다음 각 호의 행위를 하여서는 안 됩니다.</p>
        <ul className="list-disc space-y-1.5 pl-5">
          <li>타인의 개인정보, 계정 또는 인증 코드를 도용하거나 부정하게 사용하는 행위</li>
          <li>회사 또는 제3자의 저작권, 상표권 등 지식재산권이나 초상권·명예를 침해하는 행위</li>
          <li>
            음란물, 불법 촬영물, 폭력·혐오 조장물, 범죄 교사 등 법령 및 공서양속에 반하는
            게시물·영상을 업로드하거나 유포하는 행위
          </li>
          <li>
            회사의 사전 승낙 없이 영리 목적의 스팸성 광고·홍보물을 반복 게시하거나 악성코드·피싱
            링크를 유포하는 행위
          </li>
          <li>
            서비스의 미디어 스토리지·트래픽을 외부 파일 호스팅 용도로 무단 전용하거나 자동화된
            수단으로 과도한 부하를 유발하는 행위
          </li>
          <li>기타 관계 법령 또는 이 약관의 규정을 위반하는 행위</li>
        </ul>
      </PolicySection>

      <PolicySection id="terms-9" title="제9조 (회사의 의무)">
        <p>
          회사는 관계 법령과 이 약관이 금지하는 행위를 하지 않으며, 계속적이고 안정적으로 서비스를
          제공하기 위하여 최선을 다합니다. 회사는 회원이 안전하게 서비스를 이용할 수 있도록
          개인정보처리방침을 공시하고 준수합니다.
        </p>
      </PolicySection>

      <PolicySection id="terms-10" title="제10조 (게시물의 저작권 및 관리)">
        <p>
          회원이 서비스 내에 작성·업로드한 게시물의 저작권은 해당 게시물의 저작자인 회원에게
          귀속됩니다.
        </p>
        <p>
          회원은 자신이 공개 발행한 게시물이 서비스 내 탐색 피드, 블로그 화면 등에 노출되고 독자에게
          전송될 수 있도록, 서비스의 운영·전시·전송·배포 및 품질 최적화(이미지 리사이징, 썸네일
          추출, 동영상 스트리밍 변환 등)를 위한 비독점적·무상 사용권을 회사에 부여합니다. 해당
          사용권은 회원이 게시물을 비공개로 전환하거나 삭제하면 즉시 종료됩니다(다만 외부 검색엔진
          캐시 등에 남은 사본은 회사의 통제 범위를 벗어납니다).
        </p>
        <p>
          회원이 게시한 콘텐츠가 제3자의 권리를 침해하거나 관계 법령에 위반된다고 판단되는 경우,
          회사는 관련 법령 및 내부 운영 정책에 따라 사전 통지 없이 게시물 노출을 임시 차단하거나
          삭제할 수 있습니다.
        </p>
      </PolicySection>

      <PolicySection id="terms-11" title="제11조 (회원 탈퇴 및 게시물 유지 정책)">
        <p>
          회원은 언제든지 대시보드 설정 화면의 회원 탈퇴 절차를 통해 이용계약을 해지할 수 있습니다.
          탈퇴 확정 즉시 회원의 이메일 주소는 익명화되고 모든 로그인 자격증명이 영구 삭제되어 동일
          계정으로 복구할 수 없습니다.
        </p>
        <p>
          <strong>탈퇴 시 게시물 처리 유의사항:</strong> 회원이 개설한 블로그에 작성한 공개 게시글과
          타인의 게시글에 남긴 댓글·답글은 회원 탈퇴 시 자동으로 삭제되지 않고 그대로 유지됩니다.
          탈퇴 이후에는 계정 식별 정보가 파기되어 작성자 본인 여부를 확인할 수 없으므로 임의
          편집이나 삭제 처리가 불가합니다. 따라서{' '}
          <strong>
            삭제를 원하는 게시글, 미디어 및 댓글이 있는 경우 반드시 회원 탈퇴 전에 직접 삭제하거나
            비공개 처리
          </strong>
          하시기 바랍니다.
        </p>
      </PolicySection>

      <PolicySection id="terms-12" title="제12조 (이용제한 및 계약 해지)">
        <p>
          회사는 회원이 제8조의 의무를 위반하거나 서비스의 정상적인 운영을 방해한 경우 경중에 따라
          게시물 차단, 계정 일시 정지 또는 이용계약 해지 등의 조치를 취할 수 있습니다. 이용제한
          조치에 대하여 이의가 있는 회원은 고객 문의 이메일(help@contentria.com)을 통해 소명 및
          이의신청을 할 수 있습니다.
        </p>
      </PolicySection>

      <PolicySection id="terms-13" title="제13조 (책임제한)">
        <p>
          회사는 천재지변, 기간통신사업자·클라우드 인프라 공급자의 장애 등 이에 준하는 불가항력으로
          인하여 서비스를 제공할 수 없는 경우에는 책임이 면제됩니다. 또한 회사는 회원이 게시한
          정보·자료의 신뢰도나 정확성에 관하여 책임을 지지 않으며, 회원 상호 간 또는 회원과 제3자
          간에 서비스를 매개로 발생한 분쟁에 개입할 의무가 없습니다.
        </p>
      </PolicySection>

      <PolicySection id="terms-14" title="제14조 (준거법 및 관할법원)">
        <p>
          이 약관의 해석 및 회사와 회원 간의 분쟁에 대하여는 대한민국의 법령을 적용하며, 서비스
          이용과 관련하여 발생한 소송은 「민사소송법」상의 관할법원에 제기합니다.
        </p>
      </PolicySection>
    </div>
  );
}
