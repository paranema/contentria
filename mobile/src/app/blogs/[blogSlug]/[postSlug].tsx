import { CommentModal } from '@/features/interaction/components/CommentModal';
import { useInteractionCounts } from '@/features/interaction/hooks/useInteractionCounts';
import {
  usePostComments,
  usePostLike,
} from '@/features/interaction/hooks/useInteractions';
import { usePublicProfiles } from '@/features/member/hooks/usePublicProfiles';
import { useAuth } from '@/features/member/providers/AuthProvider';
import { WEB_BASE_URL } from '@/shared/config/env';
import { colors, radius, spacing } from '@/shared/theme/tokens';
import { ErrorView, LoadingView } from '@/shared/ui/StateViews';
import { Ionicons } from '@expo/vector-icons';
import { Stack, useLocalSearchParams, useRouter } from 'expo-router';
import { useMemo, useState } from 'react';
import { Alert, Pressable, Share, StyleSheet, Text, View } from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { WebView } from 'react-native-webview';

function firstParam(value: string | string[] | undefined): string {
  if (Array.isArray(value)) return value[0] ?? '';
  return value ?? '';
}

const HIDE_WEB_CHROME_JS = `
(function() {
  function hideChrome() {
    var header = document.querySelector('header');
    if (header) header.style.display = 'none';
    var footer = document.querySelector('footer');
    if (footer) footer.style.display = 'none';
  }
  hideChrome();
  var observer = new MutationObserver(hideChrome);
  observer.observe(document.documentElement, { childList: true, subtree: true });
  setTimeout(function() { observer.disconnect(); }, 5000);
})();
true;
`;

export default function PostDetailScreen() {
  const router = useRouter();
  const insets = useSafeAreaInsets();
  const { user, isAuthenticated } = useAuth();

  const params = useLocalSearchParams<{
    blogSlug: string;
    postSlug: string;
    postId?: string;
    title?: string;
  }>();
  const blogSlug = firstParam(params.blogSlug);
  const postSlug = firstParam(params.postSlug);
  const postId = firstParam(params.postId);
  const titleParam = firstParam(params.title);

  const [reloadKey, setReloadKey] = useState(0);
  const [hasError, setHasError] = useState(false);
  const [commentsOpen, setCommentsOpen] = useState(false);

  const postUrl = `${WEB_BASE_URL}/@${encodeURIComponent(blogSlug)}/${encodeURIComponent(postSlug)}`;
  const headerTitle = titleParam || '게시글';

  const countsQuery = useInteractionCounts(postId ? [postId] : []);
  const postLike = usePostLike(postId, Boolean(postId) && isAuthenticated);
  const {
    commentsQuery,
    writeComment,
    isWriting,
    deleteComment,
  } = usePostComments(postId, Boolean(postId) && commentsOpen);

  const comments = useMemo(
    () => commentsQuery.data?.pages.flatMap((page) => page.comments) ?? [],
    [commentsQuery.data]
  );

  const commenterIds = useMemo(() => {
    const ids: string[] = [];
    for (const comment of comments) {
      if (comment.commenterId) ids.push(comment.commenterId);
      for (const reply of comment.replies) {
        if (reply.commenterId) ids.push(reply.commenterId);
      }
    }
    return ids;
  }, [comments]);

  const authorsQuery = usePublicProfiles(commenterIds);

  const likeCount = postId ? (countsQuery.data?.likes[postId] ?? 0) : 0;
  const commentCount = postId ? (countsQuery.data?.comments[postId] ?? 0) : 0;

  const handleShare = async () => {
    try {
      await Share.share({
        title: headerTitle,
        message: `${headerTitle}\n${postUrl}`,
        url: postUrl,
      });
    } catch {
      // 사용자가 공유 시트를 닫은 경우 무시
    }
  };

  const handleToggleLike = async () => {
    if (!postId) return;
    if (!isAuthenticated) {
      Alert.alert('로그인 필요', '좋아요를 누르려면 로그인해주세요.', [
        { text: '취소', style: 'cancel' },
        { text: '로그인', onPress: () => router.push('/auth/login') },
      ]);
      return;
    }
    try {
      await postLike.toggle();
    } catch (e) {
      Alert.alert('오류', e instanceof Error ? e.message : '좋아요 처리에 실패했습니다.');
    }
  };

  return (
    <View
      style={[
        styles.container,
        !postId ? { paddingBottom: insets.bottom } : undefined,
      ]}
    >
      <Stack.Screen
        options={{
          title: headerTitle,
          headerRight: () => (
            <Pressable
              onPress={() => {
                void handleShare();
              }}
              hitSlop={8}
              style={styles.shareButton}
              accessibilityLabel="게시글 공유"
            >
              <Ionicons name="share-outline" size={21} color={colors.textPrimary} />
            </Pressable>
          ),
        }}
      />

      {hasError ? (
        <ErrorView
          message="게시글을 불러오지 못했습니다. 네트워크 상태를 확인해주세요."
          onRetry={() => {
            setHasError(false);
            setReloadKey((prev) => prev + 1);
          }}
        />
      ) : (
        <WebView
          key={reloadKey}
          source={{ uri: postUrl }}
          style={styles.webview}
          injectedJavaScript={HIDE_WEB_CHROME_JS}
          startInLoadingState
          renderLoading={() => (
            <View style={styles.loadingOverlay}>
              <LoadingView message="게시글을 불러오는 중..." />
            </View>
          )}
          allowsInlineMediaPlayback
          mediaPlaybackRequiresUserAction={false}
          onError={() => setHasError(true)}
          onHttpError={(event) => {
            if (event.nativeEvent.statusCode >= 400) {
              setHasError(true);
            }
          }}
        />
      )}

      {postId ? (
        <>
          <View
            style={[
              styles.actionBar,
              { paddingBottom: Math.max(insets.bottom, spacing.sm) },
            ]}
          >
            <Pressable
              onPress={() => {
                void handleToggleLike();
              }}
              disabled={postLike.isPending}
              style={[styles.actionButton, postLike.liked && styles.actionButtonActive]}
            >
              <Ionicons
                name={postLike.liked ? 'heart' : 'heart-outline'}
                size={19}
                color={postLike.liked ? colors.danger : colors.textSecondary}
              />
              <Text
                style={[styles.actionText, postLike.liked && styles.actionTextLiked]}
              >
                {likeCount}
              </Text>
            </Pressable>

            <Pressable
              onPress={() => setCommentsOpen(true)}
              style={styles.actionButton}
            >
              <Ionicons name="chatbubble-outline" size={18} color={colors.textSecondary} />
              <Text style={styles.actionText}>댓글 {commentCount}</Text>
            </Pressable>
          </View>

          <CommentModal
            visible={commentsOpen}
            onClose={() => setCommentsOpen(false)}
            comments={comments}
            authors={authorsQuery.data ?? {}}
            isLoading={commentsQuery.isLoading}
            hasNextPage={Boolean(commentsQuery.hasNextPage)}
            isFetchingNextPage={commentsQuery.isFetchingNextPage}
            onFetchNextPage={() => {
              if (commentsQuery.hasNextPage && !commentsQuery.isFetchingNextPage) {
                void commentsQuery.fetchNextPage();
              }
            }}
            isAuthenticated={isAuthenticated}
            currentAccountId={user?.accountId ?? null}
            isWriting={isWriting}
            onWrite={async (body, parentId) => {
              await writeComment({ body, parentId });
            }}
            onDelete={async (commentId) => {
              await deleteComment(commentId);
            }}
            onRequireLogin={() => router.push('/auth/login')}
          />
        </>
      ) : null}
    </View>
  );
}

const styles = StyleSheet.create({
  container: {
    flex: 1,
    backgroundColor: colors.surface,
  },
  shareButton: {
    paddingHorizontal: 4,
    paddingVertical: 4,
  },
  webview: {
    flex: 1,
    backgroundColor: colors.surface,
  },
  loadingOverlay: {
    position: 'absolute',
    top: 0,
    right: 0,
    bottom: 0,
    left: 0,
    backgroundColor: colors.surface,
  },
  actionBar: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: spacing.md,
    paddingHorizontal: spacing.lg,
    paddingTop: spacing.sm,
    backgroundColor: colors.surface,
    borderTopWidth: 1,
    borderTopColor: colors.border,
  },
  actionButton: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 6,
    paddingHorizontal: 14,
    paddingVertical: 8,
    borderRadius: radius.full,
    backgroundColor: colors.borderSubtle,
  },
  actionButtonActive: {
    backgroundColor: '#fef2f2',
  },
  actionText: {
    fontSize: 13,
    fontWeight: '600',
    color: colors.textSecondary,
  },
  actionTextLiked: {
    color: colors.danger,
  },
});
