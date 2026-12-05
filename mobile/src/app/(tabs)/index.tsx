import { useInteractionCounts } from '@/features/interaction/hooks/useInteractionCounts';
import { usePostMediaPreviews } from '@/features/media/hooks/usePostMediaPreviews';
import { PostCard } from '@/features/publishing/components/PostCard';
import { useRecentPosts } from '@/features/publishing/hooks/usePublishing';
import { PostListItem } from '@/features/publishing/types';
import { colors, radius, spacing } from '@/shared/theme/tokens';
import { EmptyView, ErrorView, LoadingView } from '@/shared/ui/StateViews';
import { useRouter } from 'expo-router';
import { useMemo, useState } from 'react';
import {
  ActivityIndicator,
  FlatList,
  Pressable,
  RefreshControl,
  StyleSheet,
  Text,
  View,
} from 'react-native';

export default function HomeFeedScreen() {
  const router = useRouter();
  const [hasVideoOnly, setHasVideoOnly] = useState(false);

  const postsQuery = useRecentPosts(hasVideoOnly);
  const posts = useMemo<PostListItem[]>(
    () => postsQuery.data?.pages.flatMap((page) => page.items) ?? [],
    [postsQuery.data]
  );
  const postIds = useMemo(() => posts.map((post) => post.postId), [posts]);

  const countsQuery = useInteractionCounts(postIds);
  const mediaQuery = usePostMediaPreviews(postIds);

  const handleRefresh = () => {
    void postsQuery.refetch();
    if (postIds.length > 0) {
      void countsQuery.refetch();
      void mediaQuery.refetch();
    }
  };

  if (postsQuery.isLoading) {
    return <LoadingView message="최신 글을 불러오는 중..." />;
  }

  if (postsQuery.isError) {
    return (
      <ErrorView
        message={postsQuery.error.message}
        onRetry={() => {
          void postsQuery.refetch();
        }}
      />
    );
  }

  return (
    <View style={styles.container}>
      <View style={styles.filterBar}>
        <Pressable
          onPress={() => setHasVideoOnly(false)}
          style={[styles.filterPill, !hasVideoOnly && styles.filterPillActive]}
        >
          <Text style={[styles.filterText, !hasVideoOnly && styles.filterTextActive]}>최신 글</Text>
        </Pressable>
        <Pressable
          onPress={() => setHasVideoOnly(true)}
          style={[styles.filterPill, hasVideoOnly && styles.filterPillActive]}
        >
          <Text style={[styles.filterText, hasVideoOnly && styles.filterTextActive]}>
            동영상 포함
          </Text>
        </Pressable>
      </View>

      <FlatList
        data={posts}
        keyExtractor={(item) => item.postId}
        contentContainerStyle={styles.listContent}
        ItemSeparatorComponent={() => <View style={styles.separator} />}
        refreshControl={
          <RefreshControl
            refreshing={postsQuery.isRefetching}
            onRefresh={handleRefresh}
            tintColor={colors.primary}
          />
        }
        onEndReached={() => {
          if (postsQuery.hasNextPage && !postsQuery.isFetchingNextPage) {
            void postsQuery.fetchNextPage();
          }
        }}
        onEndReachedThreshold={0.4}
        ListEmptyComponent={
          <EmptyView
            icon="book-outline"
            title={hasVideoOnly ? '동영상이 포함된 글이 없습니다' : '아직 발행된 글이 없습니다'}
            description="새로운 글이 발행되면 이곳에 표시됩니다."
          />
        }
        ListFooterComponent={
          postsQuery.isFetchingNextPage ? (
            <View style={styles.footerLoader}>
              <ActivityIndicator size="small" color={colors.primary} />
            </View>
          ) : undefined
        }
        renderItem={({ item }) => {
          const preview = mediaQuery.data?.[item.postId];
          return (
            <PostCard
              post={item}
              showBlogSlug
              counts={{
                likes: countsQuery.data?.likes[item.postId] ?? 0,
                comments: countsQuery.data?.comments[item.postId] ?? 0,
              }}
              media={
                preview
                  ? {
                      thumbnailUrl: preview.thumbnailUrl,
                      hasVideo: Boolean(preview.videoState),
                      videoDurationMs: preview.videoDurationMs,
                    }
                  : undefined
              }
              onPressPost={() =>
                router.push({
                  pathname: '/blogs/[blogSlug]/[postSlug]',
                  params: {
                    blogSlug: item.blogSlug,
                    postSlug: item.slug,
                    postId: item.postId,
                    title: item.title,
                  },
                })
              }
              onPressBlog={() =>
                router.push({
                  pathname: '/blogs/[blogSlug]',
                  params: { blogSlug: item.blogSlug },
                })
              }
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
  filterBar: {
    flexDirection: 'row',
    gap: spacing.sm,
    paddingHorizontal: spacing.lg,
    paddingVertical: spacing.md,
    backgroundColor: colors.surface,
    borderBottomWidth: 1,
    borderBottomColor: colors.borderSubtle,
  },
  filterPill: {
    paddingHorizontal: 14,
    paddingVertical: 7,
    borderRadius: radius.full,
    backgroundColor: colors.borderSubtle,
  },
  filterPillActive: {
    backgroundColor: colors.primary,
  },
  filterText: {
    fontSize: 12,
    fontWeight: '600',
    color: colors.textSecondary,
  },
  filterTextActive: {
    color: colors.surface,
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
