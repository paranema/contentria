'use client';

import { ReactNode, useCallback, useMemo, useRef, useState } from 'react';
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
import PublishPostDialog from './PublishPostDialog';
import { editorSyntaxHighlighting } from './editorCodeHighlight';
import { codeFenceOnEnterPlugin } from './codeFenceOnEnterPlugin';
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
import { Input } from '@/shared/ui/input';
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/shared/ui/select';
import {
  publishPostAction,
  republishPostAction,
  revisePostAction,
  writePostAction,
} from '../../../api/posts';
import { publishingErrorMessage } from '../../../errors';
import { CategoryView, PostRequest, PostView } from '../../../types';
import { AlertCircle, ArrowLeft, Check, ExternalLink, Loader2 } from 'lucide-react';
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

/** 출간 모달의 요약문 자리표시자에 보여줄 본문 앞부분 평문 미리보기를 생성합니다. */
function extractPlainPreview(markdownText: string): string {
  return markdownText
    .replace(/```[\s\S]*?```/g, ' ')
    .replace(/:::[\w-]*/g, ' ')
    .replace(/!\[[^\]]*]\([^)]*\)/g, ' ')
    .replace(/\[([^\]]+)]\([^)]*\)/g, '$1')
    .replace(/[#>*`|~_-]+/g, ' ')
    .replace(/\s+/g, ' ')
    .trim()
    .slice(0, 120);
}

interface PostEditorClientProps {
  blogSlug: string;
  categories: CategoryView[];
  /** 수정할 기존 글 데이터이며, 새 글 작성 시에는 전달하지 않습니다. */
  initialData?: PostView;
  /** 본문 이미지를 업로드하고 공개 URL을 반환하는 핸들러입니다. */
  uploadImage: ImageUploader;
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
type SaveAction = 'SAVE' | 'PUBLISH' | 'REPUBLISH';

/** 카테고리를 지정하지 않은("분류 없음") 상태를 나타내는 선택 값입니다. */
const NO_CATEGORY = 'none';

export function PostEditorClient({
  blogSlug,
  categories,
  initialData,
  uploadImage,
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
  const [feedback, setFeedback] = useState<{ kind: 'saved' | 'error'; message: string } | null>(
    null
  );

  // 출간·재공개 다이얼로그 및 나가기 확인 다이얼로그 상태입니다.
  const [publishDialogMode, setPublishDialogMode] = useState<'PUBLISH' | 'REPUBLISH' | null>(null);
  const [draftTitleForDialog, setDraftTitleForDialog] = useState('');
  const [autoSummaryPreview, setAutoSummaryPreview] = useState('');
  const [customSummary, setCustomSummary] = useState<string>(
    initialData?.summaryWrittenByAuthor ? initialData.summary : ''
  );
  const [publishError, setPublishError] = useState<string | null>(null);
  const [publishedPost, setPublishedPost] = useState<PostView | null>(null);
  const [isExitDialogOpen, setIsExitDialogOpen] = useState(false);

  const status = currentPost?.status ?? 'DRAFT';
  const isSaving = pendingAction !== null;

  const selectedCategoryName = useMemo(() => {
    if (selectedCategory === NO_CATEGORY) return '분류 없음';
    return categories.find((c) => c.id === selectedCategory)?.name ?? '분류 없음';
  }, [categories, selectedCategory]);

  const markdown =
    initialData?.body ||
    `
여기에 **마크다운** 문법을 사용하여 글을 작성할 수 있습니다.

- 리스트 아이템 1
- 리스트 아이템 2
- 리스트 아이템 3

> 인용문 예시입니다.

[MDXEditor 공식 문서](https://mdxeditor.com)

\`\`\`js
// 코드 블록 예시
function helloWorld() {
  console.log("Hello, world!");
}
\`\`\`

### 다음은 테이블 예시입니다.

| 이름  | 나이 | 성별 |
| --- | -- | -- |
| OOO | 20 | 남  |
| OOO | 50 | 여  |


\n\n
해당 내용은 샘플 마크다운 내용입니다. 당신의 이야기로 수정해보세요!
`;

  const handleEditorAreaClick = (e: React.MouseEvent) => {
    const target = e.target as HTMLElement;

    if (target.closest('.mdxeditor-toolbar')) {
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
      const editorContainer = target.closest('.mdxeditor') as HTMLElement;
      const editableEl = editorContainer?.querySelector('[contenteditable="true"]') as HTMLElement;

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

    const request: PostRequest = {
      title: fields.title,
      body: fields.body,
      summary: customSummary.trim()
        ? customSummary.trim()
        : currentPost?.summaryWrittenByAuthor
          ? currentPost.summary
          : null,
      categoryId: selectedCategory === NO_CATEGORY ? null : selectedCategory,
      videoId,
    };

    try {
      const wasNew = currentPost === null;
      const saved = currentPost
        ? await revisePostAction(currentPost.postId, request)
        : await writePostAction(blogSlug, request);
      if (!saved.success) throw saved.error;

      setCurrentPost(saved.data);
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
  }, [blogSlug, currentPost, customSummary, selectedCategory, validateEditorFields, videoId]);

  /** 출간 또는 재공개 확인 모달을 엽니다. */
  const openPublishDialog = useCallback(
    (mode: 'PUBLISH' | 'REPUBLISH') => {
      const fields = validateEditorFields();
      if (!fields) return;

      setFeedback(null);
      setPublishError(null);
      setPublishedPost(null);
      setDraftTitleForDialog(fields.title.trim());
      setAutoSummaryPreview(extractPlainPreview(fields.body));
      setPublishDialogMode(mode);
    },
    [validateEditorFields]
  );

  /** 출간 확인 모달에서 확정 버튼을 눌렀을 때 저장 및 공개 전환을 수행합니다. */
  const handleConfirmPublish = useCallback(async () => {
    if (!publishDialogMode) return;
    const fields = validateEditorFields();
    if (!fields) {
      setPublishDialogMode(null);
      return;
    }

    setPublishError(null);
    setPendingAction(publishDialogMode);

    const trimmedSummary = customSummary.trim();
    const request: PostRequest = {
      title: fields.title,
      body: fields.body,
      summary: trimmedSummary.length > 0 ? trimmedSummary : null,
      categoryId: selectedCategory === NO_CATEGORY ? null : selectedCategory,
      videoId,
    };

    try {
      const saved = currentPost
        ? await revisePostAction(currentPost.postId, request)
        : await writePostAction(blogSlug, request);
      if (!saved.success) throw saved.error;

      const transitioned =
        publishDialogMode === 'PUBLISH'
          ? await publishPostAction(saved.data.postId)
          : await republishPostAction(saved.data.postId);
      if (!transitioned.success) throw transitioned.error;

      setCurrentPost(transitioned.data);
      window.history.replaceState(null, '', `/dashboard/posts/${transitioned.data.postId}`);
      setPublishedPost(transitioned.data);
    } catch (error) {
      setPublishError(
        publishingErrorMessage(error as { code: string }) ??
          '출간 처리에 실패했습니다. 잠시 후 다시 시도해 주세요.'
      );
    } finally {
      setPendingAction(null);
    }
  }, [
    blogSlug,
    currentPost,
    customSummary,
    publishDialogMode,
    selectedCategory,
    validateEditorFields,
    videoId,
  ]);

  return (
    <div className="mx-auto flex w-full max-w-6xl flex-1 flex-col p-4 md:p-8">
      <div className="mb-4 flex items-center space-x-4">
        <Select value={selectedCategory} onValueChange={setSelectedCategory}>
          <SelectTrigger className="w-full md:w-60" aria-label="카테고리 선택">
            <SelectValue placeholder="카테고리 선택" />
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

      {/* 키 입력마다 MDXEditor 전체가 리렌더링되어 입력이 지연되는 것을 막기 위해 비제어(ref) 입력을 사용합니다. */}
      <div className="mb-4">
        <Input
          ref={titleRef}
          type="text"
          defaultValue={initialData?.title || ''}
          onChange={() => {
            if (feedback?.kind === 'error') setFeedback(null);
          }}
          placeholder="제목을 입력하세요"
          className="h-auto bg-white px-4 py-3 text-2xl font-semibold md:text-2xl"
        />
      </div>

      <div
        className="flex flex-1 cursor-text flex-col rounded-md border bg-white [&_.mdxeditor-toolbar]:cursor-default"
        onClick={handleEditorAreaClick}
      >
        <ForwardRefEditor
          ref={editorRef}
          markdown={markdown}
          spellCheck={false}
          translation={mdxEditorKoTranslation}
          className="prose max-w-none flex-1"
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
            diffSourcePlugin({ diffMarkdown: 'An older version', viewMode: 'rich-text' }),
            toolbarPlugin({
              toolbarContents: () => (
                <DiffSourceToggleWrapper>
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
                            <CodeToggle />
                            <HighlightToggle />
                            <Separator />
                            <StrikeThroughSupSubToggles />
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

                            <Separator />

                            <InsertTable />
                            <InsertThematicBreak />

                            <Separator />
                            <InsertCodeBlock />

                            <ConditionalContents
                              options={[
                                {
                                  when: (editorInFocus) => !whenInAdmonition(editorInFocus),
                                  contents: () => (
                                    <>
                                      <Separator />
                                      <InsertAdmonition />
                                    </>
                                  ),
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
          ]}
        />
      </div>

      <div className="mt-6 flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div className="flex items-center gap-3">
          <Button
            type="button"
            variant="ghost"
            onClick={() => setIsExitDialogOpen(true)}
            disabled={isSaving}
            className="group text-gray-500"
          >
            <ArrowLeft className="h-4 w-4 transition-transform group-hover:-translate-x-1" />
            <span className="font-semibold">나가기</span>
          </Button>

          {feedback && (
            <div
              role="status"
              className={`inline-flex items-center gap-1.5 rounded-lg px-3 py-1.5 text-xs font-medium ${
                feedback.kind === 'saved' ? 'bg-green-50 text-green-700' : 'bg-red-50 text-red-600'
              }`}
            >
              {feedback.kind === 'saved' ? (
                <Check className="h-3.5 w-3.5 shrink-0" />
              ) : (
                <AlertCircle className="h-3.5 w-3.5 shrink-0" />
              )}
              <span>{feedback.message}</span>
              {feedback.kind === 'saved' && currentPost?.status === 'PUBLISHED' && (
                <Link
                  href={`/@${blogSlug}/${currentPost.slug}`}
                  className="ml-1 inline-flex items-center gap-0.5 font-semibold underline hover:text-green-800"
                >
                  글 보기
                  <ExternalLink className="h-3 w-3" />
                </Link>
              )}
            </div>
          )}
        </div>

        <div className="flex items-center justify-end space-x-3">
          <Button
            type="button"
            variant={status === 'PUBLISHED' ? 'default' : 'secondary'}
            onClick={handleSaveInPlace}
            disabled={isSaving}
            className={
              status === 'PUBLISHED' ? 'bg-indigo-600 text-white hover:bg-indigo-700' : undefined
            }
          >
            {pendingAction === 'SAVE' && <Loader2 className="h-4 w-4 animate-spin" />}
            {pendingAction === 'SAVE' ? '저장 중...' : status === 'DRAFT' ? '임시 저장' : '저장'}
          </Button>

          {status === 'DRAFT' && (
            <Button
              type="button"
              onClick={() => openPublishDialog('PUBLISH')}
              disabled={isSaving}
              className="bg-indigo-600 text-white hover:bg-indigo-700"
            >
              출간하기
            </Button>
          )}

          {status === 'PRIVATE' && (
            <Button
              type="button"
              onClick={() => openPublishDialog('REPUBLISH')}
              disabled={isSaving}
              className="bg-indigo-600 text-white hover:bg-indigo-700"
            >
              저장하고 다시 공개
            </Button>
          )}
        </div>
      </div>

      {/* 출간 확인 및 완료 다이얼로그 */}
      <PublishPostDialog
        open={publishDialogMode !== null}
        onOpenChange={(open) => {
          if (!open) {
            setPublishDialogMode(null);
            setPublishedPost(null);
            setPublishError(null);
          }
        }}
        mode={publishDialogMode ?? 'PUBLISH'}
        blogSlug={blogSlug}
        title={draftTitleForDialog}
        categoryName={selectedCategoryName}
        hasVideo={Boolean(videoId)}
        autoSummaryPreview={autoSummaryPreview}
        summary={customSummary}
        onSummaryChange={setCustomSummary}
        isSubmitting={pendingAction === 'PUBLISH' || pendingAction === 'REPUBLISH'}
        error={publishError}
        publishedPost={publishedPost}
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
