'use client';

import { useRef, useState } from 'react';
import { AlertCircle, CheckCircle2, Film, Loader2, Upload, X } from 'lucide-react';
import { Button } from '@/shared/ui/button';
import { Progress } from '@/shared/ui/progress';
import { uploadVideoToR2 } from '../upload/uploadVideo';

const ACCEPT = 'video/mp4,video/quicktime,video/webm,video/x-matroska';

interface VideoUploadProps {
  /** 기존 게시글 수정 시 현재 첨부되어 있는 동영상 ID입니다. */
  value?: string | null;
  onChange: (videoId: string | null) => void;
}

type UploadState =
  | { phase: 'idle' }
  | { phase: 'uploading'; percent: number; fileName: string }
  | { phase: 'existing' }
  | { phase: 'uploaded'; fileName: string }
  | { phase: 'error'; message: string };

/**
 * 마크다운 에디터 상단 메타 바에 배치되는 단일 동영상 첨부 컨트롤입니다.
 * 원본 동영상을 진행률 표시와 함께 R2에 직접 업로드하고 생성된 videoId를 에디터로 전달합니다.
 */
export default function VideoUpload({ value, onChange }: VideoUploadProps) {
  const inputRef = useRef<HTMLInputElement>(null);
  const [state, setState] = useState<UploadState>(
    value ? { phase: 'existing' } : { phase: 'idle' }
  );

  const pickFile = () => inputRef.current?.click();

  const handleFile = async (event: React.ChangeEvent<HTMLInputElement>) => {
    const file = event.target.files?.[0];
    // 동일한 파일을 다시 선택할 수 있도록 input 값을 초기화합니다.
    event.target.value = '';
    if (!file) return;

    setState({ phase: 'uploading', percent: 0, fileName: file.name });
    try {
      const videoId = await uploadVideoToR2(file, (percent) =>
        setState({ phase: 'uploading', percent, fileName: file.name })
      );
      setState({ phase: 'uploaded', fileName: file.name });
      onChange(videoId);
    } catch (error) {
      setState({
        phase: 'error',
        message: error instanceof Error ? error.message : '동영상 업로드에 실패했습니다.',
      });
    }
  };

  const remove = () => {
    onChange(null);
    setState({ phase: 'idle' });
  };

  return (
    <div>
      <input ref={inputRef} type="file" accept={ACCEPT} className="hidden" onChange={handleFile} />

      {state.phase === 'idle' && (
        <Button
          type="button"
          variant="outline"
          size="sm"
          onClick={pickFile}
          className="h-9 rounded-xl border-gray-200 bg-white px-3.5 text-xs font-medium text-gray-700 shadow-sm hover:border-indigo-200 hover:bg-indigo-50/40 hover:text-indigo-700"
        >
          <Upload className="h-3.5 w-3.5 text-indigo-600" />
          <span>상단 동영상 첨부</span>
          <span className="hidden text-[11px] font-normal text-gray-400 sm:inline">
            (최대 5분 · 500MB)
          </span>
        </Button>
      )}

      {state.phase === 'uploading' && (
        <div className="flex min-w-[240px] flex-col gap-1.5 rounded-xl border border-indigo-200 bg-indigo-50/40 px-3.5 py-2 sm:min-w-[300px]">
          <div className="flex items-center gap-2 text-xs">
            <Loader2 className="h-3.5 w-3.5 shrink-0 animate-spin text-indigo-600" />
            <span className="truncate font-medium text-gray-800">{state.fileName}</span>
            <span className="ml-auto shrink-0 font-semibold tabular-nums text-indigo-600">
              {state.percent}%
            </span>
          </div>
          <Progress value={state.percent} className="h-1.5" />
        </div>
      )}

      {(state.phase === 'existing' || state.phase === 'uploaded') && (
        <div className="inline-flex max-w-full items-center gap-2 rounded-xl border border-indigo-200/80 bg-indigo-50/50 py-1 pl-3 pr-1.5 text-xs">
          {state.phase === 'existing' ? (
            <Film className="h-3.5 w-3.5 shrink-0 text-indigo-600" />
          ) : (
            <CheckCircle2 className="h-3.5 w-3.5 shrink-0 text-emerald-600" />
          )}
          <span className="max-w-[160px] truncate font-medium text-gray-800 sm:max-w-[220px]">
            {state.phase === 'existing' ? '첨부된 상단 동영상' : state.fileName}
          </span>
          <span className="shrink-0 rounded-full bg-white px-2 py-0.5 text-[11px] font-semibold text-indigo-700 shadow-sm">
            {state.phase === 'existing' ? '첨부됨' : '업로드 완료'}
          </span>
          <button
            type="button"
            onClick={pickFile}
            className="ml-1 shrink-0 rounded-md px-2 py-1 text-xs font-medium text-gray-600 transition-colors hover:bg-white hover:text-gray-900"
          >
            교체
          </button>
          <button
            type="button"
            onClick={remove}
            aria-label="동영상 첨부 해제"
            className="shrink-0 rounded-md p-1 text-gray-400 transition-colors hover:bg-white hover:text-red-600"
          >
            <X className="h-3.5 w-3.5" />
          </button>
        </div>
      )}

      {state.phase === 'error' && (
        <div className="inline-flex max-w-full items-center gap-2 rounded-xl border border-red-200 bg-red-50/70 py-1 pl-3 pr-1.5 text-xs text-red-700">
          <AlertCircle className="h-3.5 w-3.5 shrink-0 text-red-600" />
          <span className="max-w-[200px] truncate font-medium sm:max-w-[280px]">
            {state.message}
          </span>
          <button
            type="button"
            onClick={pickFile}
            className="shrink-0 rounded-md bg-white px-2.5 py-1 text-xs font-semibold text-gray-700 shadow-sm hover:bg-gray-50"
          >
            다시 시도
          </button>
          <button
            type="button"
            onClick={remove}
            aria-label="오류 닫기"
            className="shrink-0 rounded-md p-1 text-red-400 hover:bg-white hover:text-red-700"
          >
            <X className="h-3.5 w-3.5" />
          </button>
        </div>
      )}
    </div>
  );
}
