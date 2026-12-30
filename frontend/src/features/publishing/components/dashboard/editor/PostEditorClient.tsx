'use client';

import { ReactNode, useCallback, useEffect, useMemo, useRef, useState } from 'react';
import {
  AdmonitionDirectiveDescriptor,
  BlockTypeSelect,
  BoldItalicUnderlineToggles,
  ChangeAdmonitionType,
  ChangeCodeMirrorLanguage,
  codeBlockPlugin,
  CodeMirrorEditor,
  codeMirrorPlugin,
  CodeToggle,
  ConditionalContents,
  CreateLink,
  diffSourcePlugin,
  DiffSourceToggleWrapper,
  DirectiveNode,
  directivesPlugin,
  EditorInFocus,
  headingsPlugin,
  HighlightToggle,
  imagePlugin,
  InsertAdmonition,
  InsertCodeBlock,
  InsertTable,
  InsertThematicBreak,
  linkDialogPlugin,
  linkPlugin,
  listsPlugin,
  ListsToggle,
  markdownShortcutPlugin,
  MDXEditorMethods,
  quotePlugin,
  Separator,
  StrikeThroughSupSubToggles,
  tablePlugin,
  thematicBreakPlugin,
  toolbarPlugin,
  UndoRedo,
} from '@mdxeditor/editor';
import { ForwardRefEditor } from './ForwardRefEditor';
import CustomInsertImage, { ImageUploader } from './CustomInsertImage';
import CustomImageDialog from './CustomImageDialog';
import PublishPostDialog, {
  AiThumbnailGenerator,
  AiThumbnailQuotaFetcher,
  PublishDialogMode,
} from './PublishPostDialog';
import { editorSyntaxHighlighting } from './editorCodeHighlight';
import { codeFenceOnEnterPlugin } from './codeFenceOnEnterPlugin';
import { inlineCodeExitPlugin } from './inlineCodeExitPlugin';
import { keepCaretInViewPlugin } from './keepCaretInViewPlugin';
import { mdxEditorKoTranslation } from './mdxEditorKoTranslation';
import { Button } from '@/shared/ui/button';
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from '@/shared/ui/dialog';
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/shared/ui/select';
import {
  publishPostAction,
  republishPostAction,
  revisePostAction,
  writePostAction,
} from '../../../api/posts';
import { publishingErrorMessage } from '../../../errors';
import {
  deriveSummaryFromMarkdown,
  extractOwnBodyImageUrls,
} from '../../../markdown/deriveSummary';
import { downloadPostExport, formatExportNotice } from '../../../markdown/exportPost';
import { CategoryView, PostRequest, PostStatus, PostView } from '../../../types';
import {
  AlertCircle,
  ArrowLeft,
  Check,
  Download,
  ExternalLink,
  FolderOpen,
  Globe,
  Loader2,
  Lock,
  FileEdit,
  SlidersHorizontal,
} from 'lucide-react';
import Link from 'next/link';
import { useRouter } from 'next/navigation';

type AdmonitionKind = 'note' | 'tip' | 'danger' | 'info' | 'caution';

function whenInAdmonition(editorInFocus: EditorInFocus | null) {
  const node = editorInFocus?.rootNode;
  if (!node || node.getType() !== 'directive') {
    return false;
  }

  return ['note', 'tip', 'danger', 'info', 'caution'].includes(
    (node as DirectiveNode).getMdastNode().name as AdmonitionKind
  );
}

function StatusChip({
  status,
  hiddenByAdmin,
  isNew,
}: {
  status: PostStatus;
  hiddenByAdmin: boolean;
  isNew: boolean;
}) {
  if (status === 'PUBLISHED') {
    return (
      <span className="inline-flex h-9 items-center gap-1.5 rounded-xl border border-emerald-200/80 bg-emerald-50/70 px-3 text-xs font-semibold text-emerald-700">
        <Globe className="h-3.5 w-3.5" />
        발행됨
      </span>
    );
  }
  if (status === 'PRIVATE') {
    if (hiddenByAdmin) {
      return (
        <span className="inline-flex h-9 items-center gap-1.5 rounded-xl border border-red-200/80 bg-red-50/80 px-3 text-xs font-semibold text-red-700">
          <Lock className="h-3.5 w-3.5" />
          관리자 비공개
        </span>
      );
    }
    return (
      <span className="inline-flex h-9 items-center gap-1.5 rounded-xl border border-amber-200/80 bg-amber-50/70 px-3 text-xs font-semibold text-amber-700">
        <Lock className="h-3.5 w-3.5" />
        비공개
      </span>
    );
  }
  return (
    <span className="inline-flex h-9 items-center gap-1.5 rounded-xl border border-gray-200 bg-white px-3 text-xs font-semibold text-gray-600 shadow-sm">
      <FileEdit className="h-3.5 w-3.5 text-gray-400" />
      {isNew ? '새 글 작성' : '임시 글'}
    </span>
  );
}

interface PostEditorClientProps {
  blogSlug: string;
  categories: CategoryView[];
  /** 수정할 기존 글 데이터이며, 새 글 작성 시에는 전달하지 않습니다. */
  initialData?: PostView;
  /** 본문 이미지를 업로드하고 공개 URL을 반환하는 핸들러입니다. */
  uploadImage: ImageUploader;
  /** 글 제목과 요약으로 AI 대표 썸네일을 생성하는 핸들러입니다. */
  generateAiThumbnail?: AiThumbnailGenerator;
  /** 회원의 당일 AI 썸네일 생성 잔여 횟수를 조회하는 핸들러입니다. */
  getAiThumbnailQuota?: AiThumbnailQuotaFetcher;
  /** 게시글에 첨부할 단일 영상 업로드 필드를 렌더링하는 함수입니다. */
  renderVideoField: (field: {
    value: string | null;
    onChange: (videoId: string | null) => void;
  }) => ReactNode;
}

/**
 * 에디터 하단 저장 버튼의 동작 유형입니다. (01-rules, 흐름 3~5)
 * 일반 저장(SAVE)은 현재 상태를 유지하며, 발행(PUBLISH)과 재공개(REPUBLISH)는 저장 후 상태를 전환합니다.
 */
type SaveAction = 'SAVE' | 'PUBLISH' | 'REPUBLISH' | 'SETTINGS';

/** 카테고리를 지정하지 않은("분류 없음") 상태를 나타내는 선택 값입니다. */
const NO_CATEGORY = 'none';

export function PostEditorClient({
  blogSlug,
  categories,
  initialData,
  uploadImage,
  generateAiThumbnail,
  getAiThumbnailQuota,
  renderVideoField,
}: PostEditorClientProps) {
  const router = useRouter();
  const editorRef = useRef<MDXEditorMethods>(null);
  const titleRef = useRef<HTMLInputElement>(null);

  // 새 글 작성 중 첫 임시 저장 이후 동일 문서를 계속 수정할 수 있도록 최신 저장본을 상태로 유지합니다.
  const [currentPost, setCurrentPost] = useState<PostView | null>(initialData ?? null);
  const [selectedCategory, setSelectedCategory] = useState<string>(
    initialData?.categoryId ?? NO_CATEGORY
  );
  const [videoId, setVideoId] = useState<string | null>(initialData?.videoId ?? null);
  const [pendingAction, setPendingAction] = useState<SaveAction | null>(null);
  const [isDownloading, setIsDownloading] = useState(false);
  const [feedback, setFeedback] = useState<{ kind: 'saved' | 'error'; message: string } | null>(
    null
  );

  // 출간·재공개·출간 설정 다이얼로그 및 나가기 확인 다이얼로그 상태입니다.
  const [customSummary, setCustomSummary] = useState<string>(() =>
    initialData?.summaryWrittenByAuthor ? initialData.summary : ''
  );
  const [thumbnailUrl, setThumbnailUrl] = useState<string | null>(
    () => initialData?.thumbnailUrl ?? null
  );
  const [publishDialogMode, setPublishDialogMode] = useState<PublishDialogMode | null>(null);
  const [draftTitleForDialog, setDraftTitleForDialog] = useState('');
  const [dialogCustomSummary, setDialogCustomSummary] = useState('');
  const [dialogThumbnailUrl, setDialogThumbnailUrl] = useState<string | null>(null);
  const [bodyImagesForDialog, setBodyImagesForDialog] = useState<string[]>([]);
  const [derivedSummaryForDialog, setDerivedSummaryForDialog] = useState('');
  const [publishError, setPublishError] = useState<string | null>(null);
  const [isExitDialogOpen, setIsExitDialogOpen] = useState(false);

  const status = currentPost?.status ?? 'DRAFT';
  const isSaving = pendingAction !== null;

  const selectedCategoryName = useMemo(() => {
    if (selectedCategory === NO_CATEGORY) return '분류 없음';
    return categories.find((c) => c.id === selectedCategory)?.name ?? '분류 없음';
  }, [categories, selectedCategory]);

  // 새 글 작성 시 불필요한 샘플 본문 없이 빈 문서로 시작합니다.
  const markdown = initialData?.body ?? '';

  const handleEditorAreaClick = (e: React.MouseEvent) => {
    const target = e.target as HTMLElement;

    if (target.closest('.mdxeditor-toolbar')) {
      return;
    }

    const editorContainer = (target.closest('.mdxeditor') ??
      e.currentTarget.querySelector('.mdxeditor')) as HTMLElement | null;

    // 소스모드(CodeMirror)가 활성화되어 있으면 숨겨진 리치텍스트 에디터로 포커스를 빼앗지 않습니다.
    const sourceEditor = editorContainer?.querySelector(
      '.mdxeditor-source-editor'
    ) as HTMLElement | null;
    if (sourceEditor) {
      if (target.closest('.cm-content')) {
        return;
      }
      const cmContent = sourceEditor.querySelector('.cm-content') as HTMLElement | null;
      cmContent?.focus();
      return;
    }

    if (
      target.getAttribute('contenteditable') === 'true' ||
      target.closest('[contenteditable="true"]')
    ) {
      return;
    }

    editorRef.current?.focus();

    setTimeout(() => {
      const richTextContainer = editorContainer?.querySelector(
        '.mdxeditor-rich-text-editor'
      ) as HTMLElement | null;
      const editableEl = (richTextContainer ?? editorContainer)?.querySelector(
        '[contenteditable="true"]'
      ) as HTMLElement | null;

      if (editableEl) {
        const clickY = e.clientY;

        const allElements = Array.from(editableEl.querySelectorAll('*'));
        const lastVisibleElement = allElements
          .reverse()
          .find((el) => el.textContent?.trim() && el.getBoundingClientRect().height > 0);

        if (lastVisibleElement) {
          const lastRect = lastVisibleElement.getBoundingClientRect();

          if (clickY > lastRect.bottom + 10) {
            const range = document.createRange();
            const sel = window.getSelection();
            range.selectNodeContents(editableEl);
            range.collapse(false);
            sel?.removeAllRanges();
            sel?.addRange(range);
          }
        }
      }
    }, 10);
  };

  const handleDownload = useCallback(async () => {
    if (isDownloading) return;
    const title = (titleRef.current?.value ?? '').trim();
    const body = editorRef.current?.getMarkdown() ?? '';
    if (!title && !body.trim()) {
      setFeedback({ kind: 'error', message: '다운로드할 제목 또는 본문을 입력해 주세요.' });
      return;
    }

    setIsDownloading(true);
    setFeedback(null);
    try {
      const exported = await downloadPostExport({
        title: title || '제목 없음',
        slug: currentPost?.slug || title || 'post',
        summary: customSummary.trim() || currentPost?.summary || null,
        status,
        publishedAt: currentPost?.publishedAt ?? null,
        body,
        thumbnailUrl,
        videoId,
      });
      const notice = formatExportNotice(exported);
      setFeedback({
        kind: 'saved',
        message: notice
          ? `${exported.fileName} 다운로드 완료 (${notice})`
          : `${exported.fileName} 다운로드 완료`,
      });
    } catch {
      setFeedback({ kind: 'error', message: '글 다운로드 중 오류가 발생했습니다.' });
    } finally {
      setIsDownloading(false);
    }
  }, [currentPost, customSummary, isDownloading, status, thumbnailUrl, videoId]);

  const validateEditorFields = useCallback((): { title: string; body: string } | null => {
    const title = titleRef.current?.value ?? '';
    const body = editorRef.current?.getMarkdown() || '';
    if (!title.trim()) {
      setFeedback({ kind: 'error', message: '글 제목을 입력해 주세요.' });
      titleRef.current?.focus();
      return null;
    }
    if (!body.trim()) {
      setFeedback({ kind: 'error', message: '본문 내용을 입력해 주세요.' });
      editorRef.current?.focus();
      return null;
    }
    return { title, body };
  }, []);

  /** 화면 이동 없이 현재 글을 제자리에서 저장합니다. */
  const handleSaveInPlace = useCallback(async () => {
    const fields = validateEditorFields();
    if (!fields) return;

    setFeedback(null);
    setPendingAction('SAVE');

    const trimmedCustomSummary = customSummary.trim();
    const request: PostRequest = {
      title: fields.title,
      body: fields.body,
      summary: trimmedCustomSummary.length > 0 ? trimmedCustomSummary : null,
      categoryId: selectedCategory === NO_CATEGORY ? null : selectedCategory,
      videoId,
      thumbnailUrl,
    };

    try {
      const wasNew = currentPost === null;
      const saved = currentPost
        ? await revisePostAction(currentPost.postId, request)
        : await writePostAction(blogSlug, request);
      if (!saved.success) throw saved.error;

      setCurrentPost(saved.data);
      setCustomSummary(saved.data.summaryWrittenByAuthor ? saved.data.summary : '');
      setThumbnailUrl(saved.data.thumbnailUrl ?? null);
      if (wasNew) {
        // 에디터 포커스와 스크롤을 유지한 채 새로고침 대비 주소만 수정 경로로 갱신합니다.
        window.history.replaceState(null, '', `/dashboard/posts/${saved.data.postId}`);
      }
      setFeedback({
        kind: 'saved',
        message:
          saved.data.status === 'DRAFT' ? '임시 저장되었습니다.' : '변경사항이 저장되었습니다.',
      });
    } catch (error) {
      setFeedback({
        kind: 'error',
        message:
          publishingErrorMessage(error as { code: string }) ??
          '저장에 실패했습니다. 잠시 후 다시 시도해 주세요.',
      });
    } finally {
      setPendingAction(null);
    }
  }, [
    blogSlug,
    currentPost,
    customSummary,
    selectedCategory,
    thumbnailUrl,
    validateEditorFields,
    videoId,
  ]);

  // 작성 중 Cmd+S / Ctrl+S 단축키로 즉시 제자리 저장할 수 있도록 지원합니다.
  useEffect(() => {
    const handleKeyDown = (event: KeyboardEvent) => {
      if ((event.metaKey || event.ctrlKey) && event.key.toLowerCase() === 's') {
        event.preventDefault();
        if (!isSaving && publishDialogMode === null) {
          void handleSaveInPlace();
        }
      }
    };
    window.addEventListener('keydown', handleKeyDown);
    return () => window.removeEventListener('keydown', handleKeyDown);
  }, [handleSaveInPlace, isSaving, publishDialogMode]);

  /** 출간·재공개·출간 설정 모달을 엽니다. */
  const openPublishDialog = useCallback(
    (mode: PublishDialogMode) => {
      const fields = validateEditorFields();
      if (!fields) return;

      setFeedback(null);
      setPublishError(null);
      setDraftTitleForDialog(fields.title.trim());
      setDialogCustomSummary(customSummary);
      setDialogThumbnailUrl(thumbnailUrl);
      setBodyImagesForDialog(extractOwnBodyImageUrls(fields.body));
      setDerivedSummaryForDialog(deriveSummaryFromMarkdown(fields.body));
      setPublishDialogMode(mode);
    },
    [customSummary, thumbnailUrl, validateEditorFields]
  );

  /** 모달 확정 시 대표 썸네일·요약문을 함께 저장하며, 출간·재공개 모드이면 공개 전환 후 글 화면으로 이동합니다. */
  const handleConfirmPublish = useCallback(async () => {
    if (!publishDialogMode) return;
    const fields = validateEditorFields();
    if (!fields) {
      setPublishDialogMode(null);
      return;
    }

    setPublishError(null);
    setPendingAction(publishDialogMode);

    const trimmedDialogSummary = dialogCustomSummary.trim();
    const request: PostRequest = {
      title: fields.title,
      body: fields.body,
      summary: trimmedDialogSummary.length > 0 ? trimmedDialogSummary : null,
      categoryId: selectedCategory === NO_CATEGORY ? null : selectedCategory,
      videoId,
      thumbnailUrl: dialogThumbnailUrl,
    };

    try {
      const saved = currentPost
        ? await revisePostAction(currentPost.postId, request)
        : await writePostAction(blogSlug, request);
      if (!saved.success) throw saved.error;

      setCurrentPost(saved.data);
      setCustomSummary(saved.data.summaryWrittenByAuthor ? saved.data.summary : '');
      setThumbnailUrl(saved.data.thumbnailUrl ?? null);

      if (publishDialogMode === 'SETTINGS') {
        setPublishDialogMode(null);
        setPendingAction(null);
        setFeedback({ kind: 'saved', message: '출간 설정과 변경사항이 저장되었습니다.' });
        return;
      }

      const transitioned =
        publishDialogMode === 'PUBLISH'
          ? await publishPostAction(saved.data.postId)
          : await republishPostAction(saved.data.postId);
      if (!transitioned.success) throw transitioned.error;

      setPublishDialogMode(null);
      router.push(`/@${blogSlug}/${encodeURIComponent(transitioned.data.slug)}?published=1`);
    } catch (error) {
      setPublishError(
        publishingErrorMessage(error as { code: string }) ??
          (publishDialogMode === 'SETTINGS'
            ? '설정 저장에 실패했습니다. 잠시 후 다시 시도해 주세요.'
            : '출간 처리에 실패했습니다. 잠시 후 다시 시도해 주세요.')
      );
      setPendingAction(null);
    }
  }, [
    blogSlug,
    currentPost,
    dialogCustomSummary,
    dialogThumbnailUrl,
    publishDialogMode,
    router,
    selectedCategory,
    validateEditorFields,
    videoId,
  ]);

  return (
    <div className="flex flex-1 flex-col">
      <div className="mx-auto flex w-full max-w-5xl flex-1 flex-col px-4 pb-10 pt-5 sm:px-6 md:pt-7">
        {/* 상단 메타 및 첨부 컨트롤 바 */}
        <div className="mb-4 flex flex-wrap items-center justify-between gap-3">
          <div className="flex flex-wrap items-center gap-2.5">
            <StatusChip
              status={status}
              hiddenByAdmin={Boolean(currentPost?.hiddenByAdmin)}
              isNew={currentPost === null}
            />

            <Select value={selectedCategory} onValueChange={setSelectedCategory}>
              <SelectTrigger
                className="h-9 w-48 rounded-xl border-gray-200 bg-white px-3 text-xs font-medium text-gray-700 shadow-sm focus:ring-indigo-500"
                aria-label="카테고리 선택"
              >
                <div className="flex items-center gap-1.5 truncate">
                  <FolderOpen className="h-3.5 w-3.5 shrink-0 text-gray-400" />
                  <SelectValue placeholder="카테고리 선택" />
                </div>
              </SelectTrigger>
              <SelectContent>
                <SelectItem value={NO_CATEGORY}>분류 없음</SelectItem>
                {categories.map((category) => (
                  <SelectItem key={category.id} value={category.id}>
                    {category.parentId ? '└ ' : ''}
                    {category.name}
                  </SelectItem>
                ))}
              </SelectContent>
            </Select>
          </div>

          {renderVideoField({ value: videoId, onChange: setVideoId })}
        </div>

        {/* 통합 문서 캔버스: 제목과 서식 툴바, 마크다운 본문을 하나의 종이 시트로 연결합니다. */}
        <div className="flex flex-1 flex-col rounded-2xl border border-gray-200/90 bg-white shadow-sm">
          {/* 키 입력마다 MDXEditor 전체가 리렌더링되어 입력이 지연되는 것을 막기 위해 비제어(ref) 입력을 사용합니다. */}
          <div className="rounded-t-2xl border-b border-gray-100 px-6 pb-5 pt-6 sm:px-8 sm:pt-8">
            <input
              ref={titleRef}
              type="text"
              defaultValue={initialData?.title || ''}
              onChange={() => {
                if (feedback?.kind === 'error') setFeedback(null);
              }}
              placeholder="제목을 입력하세요"
              aria-label="글 제목"
              className="w-full border-0 bg-transparent text-2xl font-extrabold tracking-tight text-gray-900 placeholder:font-bold placeholder:text-gray-300 focus:outline-none sm:text-3xl"
            />
          </div>

          <div
            className="flex min-h-[520px] flex-1 cursor-text flex-col [&_.mdxeditor-toolbar]:cursor-default"
            onClick={handleEditorAreaClick}
          >
            <ForwardRefEditor
              ref={editorRef}
              markdown={markdown}
              toMarkdownOptions={{
                listItemIndent: 'one',
                bullet: '-',
                rule: '-',
              }}
              placeholder="이야기를 자유롭게 적어 보세요. 마크다운 문법(#, -, >, ```)도 그대로 사용할 수 있습니다."
              spellCheck={false}
              translation={mdxEditorKoTranslation}
              className="prose max-w-none flex-1 pb-32"
              plugins={[
                headingsPlugin({ allowedHeadingLevels: [1, 2, 3] }),
                quotePlugin(),
                listsPlugin(),
                thematicBreakPlugin(),
                linkPlugin(),
                linkDialogPlugin(),
                tablePlugin(),
                imagePlugin({
                  imageUploadHandler: async (image: File) => {
                    return await uploadImage(image);
                  },
                  ImageDialog: CustomImageDialog,
                }),
                codeBlockPlugin({
                  defaultCodeBlockLanguage: 'js',
                  codeBlockEditorDescriptors: [
                    { priority: -10, match: (_) => true, Editor: CodeMirrorEditor },
                  ],
                }),
                codeMirrorPlugin({
                  codeBlockLanguages: {
                    js: 'JavaScript',
                    ts: 'TypeScript',
                    html: 'HTML',
                    css: 'CSS',
                    java: 'Java',
                    kotlin: 'Kotlin',
                    bash: 'Bash',
                  },
                  codeMirrorExtensions: [editorSyntaxHighlighting],
                }),
                diffSourcePlugin({ diffMarkdown: '', viewMode: 'rich-text' }),
                toolbarPlugin({
                  toolbarContents: () => (
                    <DiffSourceToggleWrapper options={['rich-text', 'source']}>
                      <ConditionalContents
                        options={[
                          {
                            when: (editor) => editor?.editorType === 'codeblock',
                            contents: () => <ChangeCodeMirrorLanguage />,
                          },
                          {
                            fallback: () => (
                              <>
                                <UndoRedo />
                                <Separator />
                                <BoldItalicUnderlineToggles />
                                <StrikeThroughSupSubToggles options={['Strikethrough']} />
                                <CodeToggle />
                                <HighlightToggle />
                                <Separator />
                                <ListsToggle />
                                <Separator />

                                <ConditionalContents
                                  options={[
                                    {
                                      when: whenInAdmonition,
                                      contents: () => <ChangeAdmonitionType />,
                                    },
                                    { fallback: () => <BlockTypeSelect /> },
                                  ]}
                                />

                                <Separator />

                                <CreateLink />
                                <CustomInsertImage upload={uploadImage} />
                                <InsertTable />
                                <InsertThematicBreak />

                                <Separator />
                                <InsertCodeBlock />

                                <ConditionalContents
                                  options={[
                                    {
                                      when: (editorInFocus) => !whenInAdmonition(editorInFocus),
                                      contents: () => <InsertAdmonition />,
                                    },
                                  ]}
                                />
                              </>
                            ),
                          },
                        ]}
                      />
                    </DiffSourceToggleWrapper>
                  ),
                }),
                directivesPlugin({ directiveDescriptors: [AdmonitionDirectiveDescriptor] }),
                markdownShortcutPlugin(),
                codeFenceOnEnterPlugin(),
                inlineCodeExitPlugin(),
                keepCaretInViewPlugin(),
              ]}
            />
          </div>
        </div>
      </div>

      {/* 하단 고정 액션 바: 긴 글 작성 중에도 스크롤 없이 언제든 저장·출간할 수 있습니다. */}
      <div className="sticky bottom-0 z-20 mt-auto border-t border-gray-200/80 bg-white/95 backdrop-blur">
        <div className="mx-auto flex min-h-16 w-full max-w-5xl flex-wrap items-center justify-between gap-3 px-4 py-2.5 sm:px-6">
          <div className="flex min-w-0 items-center gap-2.5">
            <Button
              type="button"
              variant="ghost"
              size="sm"
              onClick={() => setIsExitDialogOpen(true)}
              disabled={isSaving}
              className="group shrink-0 text-gray-600 hover:text-gray-900"
            >
              <ArrowLeft className="h-4 w-4 transition-transform group-hover:-translate-x-0.5" />
              <span className="font-semibold">나가기</span>
            </Button>

            {feedback && (
              <div
                role="status"
                className={`inline-flex min-w-0 items-center gap-1.5 rounded-lg px-3 py-1.5 text-xs font-medium ${
                  feedback.kind === 'saved'
                    ? 'bg-emerald-50 text-emerald-700'
                    : 'bg-red-50 text-red-600'
                }`}
              >
                {feedback.kind === 'saved' ? (
                  <Check className="h-3.5 w-3.5 shrink-0" />
                ) : (
                  <AlertCircle className="h-3.5 w-3.5 shrink-0" />
                )}
                <span className="truncate">{feedback.message}</span>
                {feedback.kind === 'saved' && currentPost?.status === 'PUBLISHED' && (
                  <Link
                    href={`/@${blogSlug}/${currentPost.slug}`}
                    className="ml-1 inline-flex shrink-0 items-center gap-0.5 font-semibold underline hover:text-emerald-800"
                  >
                    글 보기
                    <ExternalLink className="h-3 w-3" />
                  </Link>
                )}
              </div>
            )}
          </div>

          <div className="flex items-center gap-2.5">
            <span className="hidden text-xs text-gray-400 md:inline">⌘S / Ctrl+S 저장</span>

            <Button
              type="button"
              variant="outline"
              onClick={() => void handleDownload()}
              disabled={isSaving || isDownloading}
              className="rounded-xl border-gray-200 text-gray-700 hover:bg-gray-50"
            >
              {isDownloading ? (
                <Loader2 className="h-4 w-4 animate-spin text-gray-500" />
              ) : (
                <Download className="h-4 w-4 text-gray-500" />
              )}
              다운로드
            </Button>

            {status === 'PUBLISHED' && (
              <Button
                type="button"
                variant="outline"
                onClick={() => openPublishDialog('SETTINGS')}
                disabled={isSaving}
                className="rounded-xl border-gray-200 text-gray-700 hover:bg-gray-50"
              >
                <SlidersHorizontal className="h-4 w-4 text-gray-500" />
                출간 설정
              </Button>
            )}

            <Button
              type="button"
              variant={status === 'PUBLISHED' ? 'default' : 'outline'}
              onClick={handleSaveInPlace}
              disabled={isSaving}
              className={
                status === 'PUBLISHED'
                  ? 'rounded-xl bg-indigo-600 text-white hover:bg-indigo-700'
                  : 'rounded-xl border-gray-200 text-gray-700 hover:bg-gray-50'
              }
            >
              {pendingAction === 'SAVE' && <Loader2 className="h-4 w-4 animate-spin" />}
              {pendingAction === 'SAVE'
                ? '저장 중...'
                : status === 'DRAFT'
                  ? '임시 저장'
                  : '변경사항 저장'}
            </Button>

            {status === 'DRAFT' && (
              <Button
                type="button"
                onClick={() => openPublishDialog('PUBLISH')}
                disabled={isSaving}
                className="rounded-xl bg-indigo-600 px-5 text-white shadow-sm hover:bg-indigo-700"
              >
                출간하기
              </Button>
            )}

            {status === 'PRIVATE' && !currentPost?.hiddenByAdmin && (
              <Button
                type="button"
                onClick={() => openPublishDialog('REPUBLISH')}
                disabled={isSaving}
                className="rounded-xl bg-indigo-600 px-5 text-white shadow-sm hover:bg-indigo-700"
              >
                저장하고 다시 공개
              </Button>
            )}

            {status === 'PRIVATE' && currentPost?.hiddenByAdmin && (
              <span className="inline-flex h-9 items-center gap-1.5 rounded-xl border border-red-200 bg-red-50 px-3 text-xs font-medium text-red-700">
                <Lock className="h-3.5 w-3.5 shrink-0" />
                운영 정책으로 공개 제한됨
              </span>
            )}
          </div>
        </div>
      </div>

      {/* 출간·출간 설정 다이얼로그 */}
      <PublishPostDialog
        open={publishDialogMode !== null}
        onOpenChange={(open) => {
          if (!open) {
            setPublishDialogMode(null);
            setPublishError(null);
          }
        }}
        mode={publishDialogMode ?? 'PUBLISH'}
        title={draftTitleForDialog}
        categoryName={selectedCategoryName}
        hasVideo={Boolean(videoId)}
        thumbnailUrl={dialogThumbnailUrl}
        onThumbnailUrlChange={setDialogThumbnailUrl}
        bodyImageUrls={bodyImagesForDialog}
        uploadImage={uploadImage}
        generateAiThumbnail={generateAiThumbnail}
        getAiThumbnailQuota={getAiThumbnailQuota}
        customSummary={dialogCustomSummary}
        onCustomSummaryChange={setDialogCustomSummary}
        derivedSummaryPreview={derivedSummaryForDialog}
        isSubmitting={
          pendingAction === 'PUBLISH' ||
          pendingAction === 'REPUBLISH' ||
          pendingAction === 'SETTINGS'
        }
        error={publishError}
        onConfirm={handleConfirmPublish}
      />

      {/* 나가기 확인 다이얼로그 */}
      <Dialog open={isExitDialogOpen} onOpenChange={setIsExitDialogOpen}>
        <DialogContent className="sm:max-w-sm">
          <DialogHeader>
            <DialogTitle>작성 화면에서 나가시겠습니까?</DialogTitle>
            <DialogDescription>
              저장하지 않은 변경사항은 사라질 수 있습니다. 필요한 경우 먼저 임시 저장을 눌러 주세요.
            </DialogDescription>
          </DialogHeader>
          <DialogFooter className="mt-2">
            <Button type="button" variant="outline" onClick={() => setIsExitDialogOpen(false)}>
              계속 작성하기
            </Button>
            <Button
              type="button"
              variant="destructive"
              onClick={() => router.push('/dashboard/posts')}
            >
              나가기
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </div>
  );
}
