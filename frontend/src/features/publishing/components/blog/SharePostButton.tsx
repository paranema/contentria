'use client';

import { useState } from 'react';
import { Check, Link2 } from 'lucide-react';
import { Button } from '@/shared/ui/button';

/** 현재 게시글의 주소를 클립보드에 복사하는 공유 버튼입니다. */
export default function SharePostButton() {
  const [copied, setCopied] = useState(false);

  const handleCopyUrl = async () => {
    try {
      await navigator.clipboard.writeText(window.location.href);
      setCopied(true);
      setTimeout(() => setCopied(false), 2000);
    } catch {
      // 클립보드 접근이 제한된 환경에서는 조용히 무시합니다.
    }
  };

  return (
    <Button
      type="button"
      variant="outline"
      onClick={handleCopyUrl}
      className="h-10 rounded-full border-gray-200 px-4 text-gray-700 hover:bg-gray-50 hover:text-gray-900"
    >
      {copied ? (
        <>
          <Check className="h-4 w-4 text-emerald-600" />
          <span className="text-emerald-700">링크 복사됨</span>
        </>
      ) : (
        <>
          <Link2 className="h-4 w-4" />
          <span>링크 복사</span>
        </>
      )}
    </Button>
  );
}
