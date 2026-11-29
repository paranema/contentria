'use client';

import { PATHS } from '@/shared/constants/paths';
import { formatPostDate } from '@/shared/lib/dateFormatUtil';
import { getHighResGoogleProfileImage } from '@/shared/lib/imageUtil';
import { Button } from '@/shared/ui/button';
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from '@/shared/ui/dialog';
import { Textarea } from '@/shared/ui/textarea';
import { CornerDownRight, LogIn, MessageCircle, User } from 'lucide-react';
import Image from 'next/image';
import Link from 'next/link';
import { useState, useTransition } from 'react';
import { deleteCommentAction, editCommentAction, writeCommentAction } from '../api/interactions';
import { interactionErrorMessage } from '../errors';
import { CommentAuthor, CommentPage, CommentView } from '../types';

/** 댓글 페이지 데이터와 작성자 프로필(member 컨텍스트)을 함께 묶은 구조입니다. */
export interface CommentsWithAuthors {
  page: CommentPage;
  authors: Record<string, CommentAuthor>;
}

interface CommentSectionProps {
  postId: string;
  /** 게시글 작성자 ID입니다. 댓글 작성자가 게시글 작성자와 같으면 '작성자' 배지를 표시합니다. */
  postAuthorId?: string;
  initial: CommentsWithAuthors;
  /** 현재 로그인한 회원 정보이며, 비로그인 독자인 경우 null입니다. */
  viewer: { accountId: string; author: CommentAuthor } | null;
  /** 다음 댓글 페이지를 불러오는 서버 액션입니다. */
  loadMore: (postId: string, cursor: string) => Promise<CommentsWithAuthors>;
  loginRedirect: string;
}

/** 발행된 게시글 하단에 댓글과 1단계 답글 목록을 렌더링합니다. (interaction 01-rules 흐름 3) */
export default function CommentSection({
  postId,
  postAuthorId,
  initial,
  viewer,
  loadMore,
  loginRedirect,
}: CommentSectionProps) {
  const [comments, setComments] = useState(initial.page.comments);
  const [cursor, setCursor] = useState(initial.page.nextCursor);
  const [authors, setAuthors] = useState(initial.authors);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [deletingTarget, setDeletingTarget] = useState<CommentView | null>(null);
  const [isPending, startTransition] = useTransition();

  const withViewer = (author: Record<string, CommentAuthor>) =>
    viewer ? { ...author, [viewer.accountId]: viewer.author } : author;

  const run = (work: () => Promise<void>) => startTransition(work);

  const write = (body: string, parentId: string | null, done: () => void) =>
    run(async () => {
      setErrorMessage(null);
      const result = await writeCommentAction(postId, body, parentId);
      if (!result.success) {
        setErrorMessage(interactionErrorMessage(result.error));
        return;
      }
      setAuthors(withViewer);
      setComments((list) =>
        parentId
          ? list.map((c) =>
              c.commentId === parentId ? { ...c, replies: [...c.replies, result.data] } : c
            )
          : [...list, result.data]
      );
      done();
    });

  const edit = (commentId: string, body: string, done: () => void) =>
    run(async () => {
      setErrorMessage(null);
      const result = await editCommentAction(commentId, body);
      if (!result.success) {
        setErrorMessage(interactionErrorMessage(result.error));
        return;
      }
      const replace = (c: CommentView): CommentView =>
        c.commentId === commentId
          ? { ...c, body: result.data.body, edited: true }
          : { ...c, replies: c.replies.map(replace) };
      setComments((list) => list.map(replace));
      done();
    });

  /** 답글이 달린 댓글은 삭제 시 자리를 유지하며, 마지막 답글까지 삭제되면 함께 제거합니다. (01-rules 흐름 3) */
  const confirmRemove = () => {
    if (!deletingTarget) return;
    const target = deletingTarget;
    run(async () => {
      setErrorMessage(null);
      const result = await deleteCommentAction(target.commentId);
      setDeletingTarget(null);
      if (!result.success) {
        setErrorMessage(interactionErrorMessage(result.error));
        return;
      }
      setComments((list) =>
        list.flatMap((c) => {
          if (c.commentId === target.commentId) {
            return c.replies.length > 0
              ? [{ ...c, body: '', removed: true, commenterId: null }]
              : [];
          }
          const replies = c.replies.filter((r) => r.commentId !== target.commentId);
          return c.removed && replies.length === 0 ? [] : [{ ...c, replies }];
        })
      );
    });
  };

  const more = () =>
    run(async () => {
      if (!cursor) return;
      setErrorMessage(null);
      const next = await loadMore(postId, cursor);
      setAuthors((current) => ({ ...current, ...next.authors }));
      setComments((list) => [...list, ...next.page.comments]);
      setCursor(next.page.nextCursor);
    });

  const count = comments.reduce((sum, c) => sum + (c.removed ? 0 : 1) + c.replies.length, 0);
  const loginHref = `${PATHS.LOGIN}?redirect=${encodeURIComponent(loginRedirect)}`;

  return (
    <section className="mt-12 border-t border-gray-200/80 pt-10" aria-label="댓글">
      <div className="mb-6 flex items-center gap-2">
        <MessageCircle className="h-5 w-5 text-gray-700" />
        <h2 className="text-lg font-bold text-gray-900">
          댓글 {count > 0 && <span className="text-indigo-600">{count}</span>}
        </h2>
      </div>

      {errorMessage && (
        <div
          role="alert"
          className="mb-5 rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700"
        >
          {errorMessage}
        </div>
      )}

      <div className="mb-8">
        {viewer ? (
          <div className="flex items-start gap-3">
            <CommentAvatar author={viewer.author} size={36} />
            <div className="min-w-0 flex-1">
              <CommentForm
                placeholder="글에 대한 생각이나 질문을 남겨 보세요."
                disabled={isPending}
                onSubmit={(body, done) => write(body, null, done)}
              />
            </div>
          </div>
        ) : (
          <div className="flex flex-col items-start justify-between gap-3 rounded-2xl border border-gray-200/80 bg-gray-50/70 px-5 py-4 sm:flex-row sm:items-center">
            <p className="text-sm text-gray-600">
              로그인한 회원만 댓글을 남길 수 있습니다. 의견을 함께 나누어 보세요.
            </p>
            <Button asChild size="sm" variant="outline" className="shrink-0 bg-white">
              <Link href={loginHref}>
                <LogIn className="h-4 w-4" />
                로그인하기
              </Link>
            </Button>
          </div>
        )}
      </div>

      {comments.length > 0 ? (
        <ul className="divide-y divide-gray-100">
          {comments.map((comment) => (
            <li key={comment.commentId} className="py-6 first:pt-0">
              <CommentItem
                comment={comment}
                author={comment.commenterId ? authors[comment.commenterId] : undefined}
                isPostAuthor={Boolean(postAuthorId && comment.commenterId === postAuthorId)}
                mine={!!viewer && comment.commenterId === viewer.accountId}
                disabled={isPending}
                onEdit={edit}
                onRemove={setDeletingTarget}
                replyControl={
                  viewer && !comment.removed ? (
                    <ReplyForm
                      disabled={isPending}
                      onSubmit={(body, done) => write(body, comment.commentId, done)}
                    />
                  ) : null
                }
              />

              {comment.replies.length > 0 && (
                <ul className="mt-4 space-y-4 rounded-xl bg-gray-50/70 p-4 sm:ml-11">
                  {comment.replies.map((reply) => (
                    <li key={reply.commentId}>
                      <CommentItem
                        comment={reply}
                        author={reply.commenterId ? authors[reply.commenterId] : undefined}
                        isPostAuthor={Boolean(postAuthorId && reply.commenterId === postAuthorId)}
                        mine={!!viewer && reply.commenterId === viewer.accountId}
                        disabled={isPending}
                        isReply
                        onEdit={edit}
                        onRemove={setDeletingTarget}
                      />
                    </li>
                  ))}
                </ul>
              )}
            </li>
          ))}
        </ul>
      ) : (
        <p className="py-8 text-center text-sm text-gray-400">
          아직 남겨진 댓글이 없습니다. 첫 번째 댓글을 작성해 보세요.
        </p>
      )}

      {cursor && (
        <Button
          variant="outline"
          className="mt-6 w-full rounded-xl border-gray-200 text-gray-700"
          disabled={isPending}
          onClick={more}
        >
          댓글 더 보기
        </Button>
      )}

      <Dialog
        open={Boolean(deletingTarget)}
        onOpenChange={(open) => !open && setDeletingTarget(null)}
      >
        <DialogContent className="max-w-sm">
          <DialogHeader>
            <DialogTitle>댓글을 삭제할까요?</DialogTitle>
            <DialogDescription className="pt-1">
              삭제한 댓글은 복구할 수 없습니다.
            </DialogDescription>
          </DialogHeader>
          <DialogFooter className="mt-2">
            <Button
              type="button"
              variant="outline"
              disabled={isPending}
              onClick={() => setDeletingTarget(null)}
            >
              취소
            </Button>
            <Button
              type="button"
              variant="destructive"
              disabled={isPending}
              onClick={confirmRemove}
            >
              삭제
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </section>
  );
}

function CommentAvatar({
  author,
  size = 36,
}: {
  author: CommentAuthor | undefined;
  size?: number;
}) {
  const imageUrl = getHighResGoogleProfileImage(author?.pictureUrl ?? null, 96);
  const dimensionClass = size <= 28 ? 'h-7 w-7' : 'h-9 w-9';

  return (
    <div
      className={`relative flex shrink-0 items-center justify-center overflow-hidden rounded-full border border-gray-200 bg-gray-100 ${dimensionClass}`}
    >
      {imageUrl ? (
        <Image
          src={imageUrl}
          alt={author?.displayName ?? '회원 프로필'}
          fill
          sizes={`${size}px`}
          className="object-cover"
        />
      ) : (
        <User className="h-4 w-4 text-gray-400" />
      )}
    </div>
  );
}

function CommentItem({
  comment,
  author,
  isPostAuthor,
  mine,
  disabled,
  isReply = false,
  onEdit,
  onRemove,
  replyControl,
}: {
  comment: CommentView;
  author: CommentAuthor | undefined;
  isPostAuthor: boolean;
  mine: boolean;
  disabled: boolean;
  isReply?: boolean;
  onEdit: (commentId: string, body: string, done: () => void) => void;
  onRemove: (comment: CommentView) => void;
  replyControl?: React.ReactNode;
}) {
  const [editing, setEditing] = useState(false);

  if (comment.removed) {
    return <p className="py-1 text-sm text-gray-400">삭제된 댓글입니다.</p>;
  }

  return (
    <div className="flex items-start gap-3">
      <CommentAvatar author={author} size={isReply ? 28 : 36} />

      <div className="min-w-0 flex-1">
        <div className="flex flex-wrap items-center gap-x-2 gap-y-1 text-sm">
          <span className="font-semibold text-gray-900">
            {author?.displayName ?? '알 수 없는 회원'}
          </span>
          {isPostAuthor && (
            <span className="rounded-full bg-indigo-50 px-2 py-0.5 text-[11px] font-semibold text-indigo-600">
              작성자
            </span>
          )}
          <span className="text-xs text-gray-400">{formatPostDate(comment.createdAt)}</span>
          {comment.edited && <span className="text-xs text-gray-400">(수정됨)</span>}

          {mine && !editing && (
            <span className="ml-auto flex items-center gap-2.5 text-xs">
              <button
                type="button"
                className="font-medium text-gray-500 transition-colors hover:text-gray-900"
                disabled={disabled}
                onClick={() => setEditing(true)}
              >
                수정
              </button>
              <button
                type="button"
                className="font-medium text-gray-400 transition-colors hover:text-red-600"
                disabled={disabled}
                onClick={() => onRemove(comment)}
              >
                삭제
              </button>
            </span>
          )}
        </div>

        {editing ? (
          <div className="mt-2">
            <CommentForm
              initial={comment.body}
              submitLabel="수정 완료"
              disabled={disabled}
              onCancel={() => setEditing(false)}
              onSubmit={(body, done) =>
                onEdit(comment.commentId, body, () => (done(), setEditing(false)))
              }
            />
          </div>
        ) : (
          <p className="mt-1.5 whitespace-pre-wrap break-words text-[15px] leading-relaxed text-gray-800">
            {comment.body}
          </p>
        )}

        {!editing && replyControl}
      </div>
    </div>
  );
}

function ReplyForm({
  disabled,
  onSubmit,
}: {
  disabled: boolean;
  onSubmit: (body: string, done: () => void) => void;
}) {
  const [open, setOpen] = useState(false);
  if (!open) {
    return (
      <button
        type="button"
        className="mt-2 inline-flex items-center gap-1 text-xs font-medium text-gray-500 transition-colors hover:text-indigo-600"
        onClick={() => setOpen(true)}
      >
        <CornerDownRight className="h-3.5 w-3.5" />
        답글 달기
      </button>
    );
  }
  return (
    <div className="mt-3">
      <CommentForm
        placeholder="답글을 남겨 보세요."
        submitLabel="답글 등록"
        disabled={disabled}
        onCancel={() => setOpen(false)}
        onSubmit={(body, done) => onSubmit(body, () => (done(), setOpen(false)))}
      />
    </div>
  );
}

/** 앞뒤 공백 제거 후 1~1000자 범위의 댓글·답글 입력 폼을 렌더링합니다. (01-rules 댓글 본문) */
function CommentForm({
  initial = '',
  placeholder,
  submitLabel = '댓글 등록',
  disabled,
  onSubmit,
  onCancel,
}: {
  initial?: string;
  placeholder?: string;
  submitLabel?: string;
  disabled: boolean;
  onSubmit: (body: string, done: () => void) => void;
  onCancel?: () => void;
}) {
  const [body, setBody] = useState(initial);
  const trimmed = body.trim();
  return (
    <form
      className="space-y-2.5"
      onSubmit={(event) => {
        event.preventDefault();
        if (trimmed) onSubmit(trimmed, () => setBody(''));
      }}
    >
      <Textarea
        value={body}
        onChange={(e) => setBody(e.target.value)}
        placeholder={placeholder}
        maxLength={1000}
        rows={3}
        className="resize-none rounded-xl border-gray-200 bg-white text-sm leading-relaxed focus-visible:ring-indigo-500"
      />
      <div className="flex items-center justify-between gap-2">
        <span className="text-xs text-gray-400">{body.length}/1000</span>
        <div className="flex items-center gap-2">
          {onCancel && (
            <Button type="button" variant="ghost" size="sm" onClick={onCancel}>
              취소
            </Button>
          )}
          <Button
            type="submit"
            size="sm"
            className="bg-indigo-600 text-white hover:bg-indigo-700"
            disabled={disabled || trimmed.length === 0}
          >
            {submitLabel}
          </Button>
        </div>
      </div>
    </form>
  );
}
