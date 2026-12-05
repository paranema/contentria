import { LoginPrompt } from '@/features/member/components/LoginPrompt';
import { usePublicProfiles } from '@/features/member/hooks/usePublicProfiles';
import { useAuth } from '@/features/member/providers/AuthProvider';
import { NotificationRow } from '@/features/notification/components/NotificationRow';
import {
  useMarkAllNotificationsRead,
  useMarkNotificationRead,
  useNotifications,
} from '@/features/notification/hooks/useNotifications';
import { NotificationView } from '@/features/notification/types';
import { usePostTitles } from '@/features/publishing/hooks/usePublishing';
import { colors, spacing } from '@/shared/theme/tokens';
import { EmptyView, ErrorView, LoadingView } from '@/shared/ui/StateViews';
import { useRouter } from 'expo-router';
import { useMemo } from 'react';
import {
  ActivityIndicator,
  FlatList,
  Pressable,
  RefreshControl,
  StyleSheet,
  Text,
  View,
} from 'react-native';

export default function NotificationsScreen() {
  const router = useRouter();
  const { isAuthenticated, isInitializing } = useAuth();

  const notificationsQuery = useNotifications(isAuthenticated);
  const markReadMutation = useMarkNotificationRead();
  const markAllReadMutation = useMarkAllNotificationsRead();

  const notifications = useMemo<NotificationView[]>(
    () => notificationsQuery.data?.pages.flatMap((page) => page.notifications) ?? [],
    [notificationsQuery.data]
  );

  const actorIds = useMemo(
    () => notifications.map((n) => n.actorId).filter((id): id is string => Boolean(id)),
    [notifications]
  );
  const postIds = useMemo(
    () => notifications.map((n) => n.postId).filter((id): id is string => Boolean(id)),
    [notifications]
  );

  const profilesQuery = usePublicProfiles(actorIds);
  const postTitlesQuery = usePostTitles(postIds);

  const hasUnread = notifications.some((n) => !n.read);

  if (isInitializing) {
    return <LoadingView message="세션을 확인하는 중..." />;
  }

  if (!isAuthenticated) {
    return (
      <LoginPrompt
        icon="notifications-outline"
        title="새 소식을 놓치지 마세요"
        description="로그인하면 새 글, 댓글, 커피챗 알림을 한눈에 확인할 수 있습니다."
        onPressLogin={() => router.push('/auth/login')}
        onPressSignUp={() => router.push('/auth/signup')}
      />
    );
  }

  if (notificationsQuery.isLoading) {
    return <LoadingView message="알림을 불러오는 중..." />;
  }

  if (notificationsQuery.isError) {
    return (
      <ErrorView
        message={notificationsQuery.error.message}
        onRetry={() => {
          void notificationsQuery.refetch();
        }}
      />
    );
  }

  const handlePressNotification = (item: NotificationView) => {
    if (!item.read) {
      void markReadMutation.mutateAsync(item.notificationId);
    }

    if (item.coffeeChatId) {
      router.push({
        pathname: '/coffeechats/[sessionId]',
        params: { sessionId: item.coffeeChatId },
      });
      return;
    }

    if (item.postId) {
      const post = postTitlesQuery.data?.[item.postId];
      if (post) {
        router.push({
          pathname: '/blogs/[blogSlug]/[postSlug]',
          params: {
            blogSlug: post.blogSlug,
            postSlug: post.slug,
            postId: post.postId,
            title: post.title,
          },
        });
      }
    }
  };

  return (
    <View style={styles.container}>
      {hasUnread && (
        <View style={styles.topBar}>
          <Pressable
            onPress={() => {
              void markAllReadMutation.mutateAsync();
            }}
            disabled={markAllReadMutation.isPending}
            hitSlop={8}
          >
            <Text style={styles.markAllText}>
              {markAllReadMutation.isPending ? '처리 중...' : '모두 읽음 처리'}
            </Text>
          </Pressable>
        </View>
      )}

      <FlatList
        data={notifications}
        keyExtractor={(item) => item.notificationId}
        contentContainerStyle={styles.listContent}
        ItemSeparatorComponent={() => <View style={styles.separator} />}
        refreshControl={
          <RefreshControl
            refreshing={notificationsQuery.isRefetching}
            onRefresh={() => {
              void notificationsQuery.refetch();
            }}
            tintColor={colors.primary}
          />
        }
        onEndReached={() => {
          if (notificationsQuery.hasNextPage && !notificationsQuery.isFetchingNextPage) {
            void notificationsQuery.fetchNextPage();
          }
        }}
        onEndReachedThreshold={0.4}
        ListEmptyComponent={
          <EmptyView
            icon="notifications-outline"
            title="도착한 알림이 없습니다"
            description="새 댓글이나 커피챗 소식이 오면 이곳에 표시됩니다."
          />
        }
        ListFooterComponent={
          notificationsQuery.isFetchingNextPage ? (
            <View style={styles.footerLoader}>
              <ActivityIndicator size="small" color={colors.primary} />
            </View>
          ) : undefined
        }
        renderItem={({ item }) => {
          const actorName = item.actorId
            ? (profilesQuery.data?.[item.actorId]?.displayName ?? null)
            : null;
          const postTitle = item.postId
            ? (postTitlesQuery.data?.[item.postId]?.title ?? null)
            : null;

          return (
            <NotificationRow
              notification={item}
              actorName={actorName}
              postTitle={postTitle}
              onPress={() => handlePressNotification(item)}
            />
          );
        }}
      />
    </View>
  );
}

const styles = StyleSheet.create({
  container: {
    flex: 1,
    backgroundColor: colors.background,
  },
  topBar: {
    flexDirection: 'row',
    justifyContent: 'flex-end',
    paddingHorizontal: spacing.lg,
    paddingVertical: spacing.sm,
    backgroundColor: colors.surface,
    borderBottomWidth: 1,
    borderBottomColor: colors.borderSubtle,
  },
  markAllText: {
    fontSize: 13,
    fontWeight: '600',
    color: colors.primary,
  },
  listContent: {
    padding: spacing.lg,
    flexGrow: 1,
  },
  separator: {
    height: spacing.md,
  },
  footerLoader: {
    paddingVertical: spacing.lg,
    alignItems: 'center',
  },
});
