'use client';

import { useState } from 'react';
import { Check, Copy } from 'lucide-react';

/** 코드 블록 우측 상단에서 코드를 클립보드로 복사하는 버튼입니다. */
export default function CopyCodeButton({ code }: { code: string }) {
  const [copied, setCopied] = useState(false);

  const handleCopy = async () => {
    try {
      await navigator.clipboard.writeText(code);
      setCopied(true);
      setTimeout(() => setCopied(false), 2000);
    } catch {
      // 클립보드 권한이 거부된 환경에서는 조용히 무시합니다.
    }
  };

  return (
    <button
      type="button"
      onClick={handleCopy}
      className="inline-flex items-center gap-1 rounded-md px-2 py-1 text-xs font-medium text-slate-600 transition-colors hover:bg-slate-200/70 hover:text-slate-900"
      aria-label="코드 복사"
    >
      {copied ? (
        <>
          <Check className="h-3.5 w-3.5 text-emerald-600" />
          <span className="text-emerald-700">복사됨</span>
        </>
      ) : (
        <>
          <Copy className="h-3.5 w-3.5" />
          <span>복사</span>
        </>
      )}
    </button>
  );
}
