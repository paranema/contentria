'use client';

import { Heading } from '../../markdown/headings';
import { useEffect, useState } from 'react';

interface TableOfContentsProps {
  headings: Heading[];
}

export default function TableOfContents({ headings }: TableOfContentsProps) {
  const [activeId, setActiveId] = useState<string>('');

  useEffect(() => {
    if (headings.length === 0) return;

    let ticking = false;

    const handleScroll = () => {
      // 브라우저 렌더링 주기에 맞춰 스크롤 계산이 한 번만 실행되도록 제한합니다.
      if (!ticking) {
        window.requestAnimationFrame(() => {
          let currentId = '';
          for (const heading of headings) {
            const element = document.getElementById(heading.id);
            // 뷰포트 상단 150px 기준선을 지난 마지막 헤딩을 현재 위치로 간주합니다.
            if (element && element.getBoundingClientRect().top < 150) {
              currentId = heading.id;
            } else {
              break;
            }
          }
          setActiveId(currentId);
          ticking = false;
        });
        ticking = true;
      }
    };

    window.addEventListener('scroll', handleScroll, { passive: true });
    handleScroll();

    return () => window.removeEventListener('scroll', handleScroll);
  }, [headings]);

  if (headings.length === 0) {
    return null;
  }

  const minLevel = Math.min(...headings.map((h) => h.level));

  return (
    <nav aria-label="본문 목차">
      <p className="mb-3 text-xs font-bold tracking-wider text-gray-900">목차</p>
      <ul className="space-y-1 border-l border-gray-200 text-[13px]">
        <li>
          <a
            href="#"
            className={`-ml-px block border-l-2 py-1 pl-3 transition-colors ${
              activeId === ''
                ? 'border-indigo-600 font-semibold text-indigo-600'
                : 'border-transparent text-gray-500 hover:border-gray-300 hover:text-gray-900'
            }`}
            onClick={(e) => {
              e.preventDefault();
              window.scrollTo({ top: 0, behavior: 'smooth' });
            }}
          >
            맨 위로
          </a>
        </li>

        {headings.map((heading) => {
          const depthOffset = Math.max(0, heading.level - minLevel);
          const isActive = activeId === heading.id;
          return (
            <li key={heading.id}>
              <a
                href={`#${heading.id}`}
                style={{ paddingLeft: `${0.75 + depthOffset * 0.75}rem` }}
                className={`-ml-px line-clamp-2 block break-keep border-l-2 py-1 leading-snug transition-colors ${
                  isActive
                    ? 'border-indigo-600 font-semibold text-indigo-600'
                    : 'border-transparent text-gray-500 hover:border-gray-300 hover:text-gray-900'
                }`}
              >
                {heading.text}
              </a>
            </li>
          );
        })}
      </ul>
    </nav>
  );
}
