import { CoffeeChatRequestModal } from '@/features/coffeechat/components/CoffeeChatRequestModal';
import {
  useBlogCoffeeChatSetting,
  useRequestCoffeeChat,
} from '@/features/coffeechat/hooks/useCoffeeChats';
import { useInteractionCounts } from '@/features/interaction/hooks/useInteractionCounts';
import { useBlogSubscription } from '@/features/interaction/hooks/useInteractions';
import { usePostMediaPreviews } from '@/features/media/hooks/usePostMediaPreviews';
import { useAuth } from '@/features/member/providers/AuthProvider';
import { CategoryChips } from '@/features/publishing/components/CategoryChips';
import { PostCard } from '@/features/publishing/components/PostCard';
import {
  useBlog,
  useBlogPosts,
  useCategoryTree,
} from '@/features/publishing/hooks/usePublishing';
import { PostListItem } from '@/features/publishing/types';
import { colors, radius, spacing } from '@/shared/theme/tokens';
import { EmptyView, ErrorView, LoadingView } from '@/shared/ui/StateViews';
import { Ionicons } from '@expo/vector-icons';
import { Stack, useLocalSearchParams, useRouter } from 'expo-router';
import { useMemo, useState } from 'react';
import {
  ActivityIndicator,
  Alert,
  FlatList,
  Pressable,
  RefreshControl,
  StyleSheet,
  Text,
  View,
} from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';

function firstParam(value: string | string[] | undefined): string {
  if (Array.isArray(value)) return value[0] ?? '';
  return value ?? '';
}

export default function BlogHomeScreen() {
  const insets = useSafeAreaInsets();
  const router = useRouter();
  const { user, isAuthenticated } = useAuth();
  const params = useLocalSearchParams<{ blogSlug: string }>();
  const blogSlug = firstParam(params.blogSlug);
  const [selectedCategory, setSelectedCategory] = useState<string | null>(null);

  const blogQuery = useBlog(blogSlug);
  const categoriesQuery = useCategoryTree(blogSlug);
  const postsQuery = useBlogPosts(blogSlug, selectedCategory);
  const subscription = useBlogSubscription(blogSlug, isAuthenticated);
  const coffeeChatSettingQuery = useBlogCoffeeChatSetting(blogSlug);
  const requestCoffeeChatMutation = useRequestCoffeeChat(blogSlug);
  const [coffeeChatModalOpen, setCoffeeChatModalOpen] = useState(false);

  const posts = useMemo<PostListItem[]>(
    () => postsQuery.data?.pages.flatMap((page) => page.items) ?? [],
    [postsQuery.data]
  );
  const postIds = useMemo(() => posts.map((post) => post.postId), [posts]);
  const blogIds = useMemo(
    () => (blogQuery.data?.blogId ? [blogQuery.data.blogId] : []),
    [blogQuery.data?.blogId]
  );

  const countsQuery = useInteractionCounts(postIds, blogIds);
  const mediaQuery = usePostMediaPreviews(postIds);

  const categories = useMemo(
    () =>
      [...(categoriesQuery.data?.categories ?? [])].sort(
        (a, b) => a.displayOrder - b.displayOrder
      ),
    [categoriesQuery.data?.categories]
  );

  const categoryNameById = useMemo(() => {
    const map = new Map<string, string>();
    for (const cat of categories) {
      map.set(cat.id, cat.name);
    }
    return map;
  }, [categories]);

  const subscriberCount = blogQuery.data?.blogId
    ? (countsQuery.data?.subscribers[blogQuery.data.blogId] ?? 0)
    : 0;

  const handleRefresh = () => {
    void blogQuery.refetch();
    void categoriesQuery.refetch();
    void postsQuery.refetch();
    if (postIds.length > 0 || blogIds.length > 0) {
      void countsQuery.refetch();
    }
    if (postIds.length > 0) {
      void mediaQuery.refetch();
    }
  };

  const blog = blogQuery.data;
  const headerTitle = blog?.title ?? (blogSlug ? `@${blogSlug}` : '블로그');
  const isOwnBlog = Boolean(user && blog && user.accountId === blog.ownerId);

  const handleToggleSubscribe = async () => {
    if (!isAuthenticated) {
      Alert.alert('로그인 필요', '블로그를 구독하려면 로그인해주세요.', [
        { text: '취소', style: 'cancel' },
        { text: '로그인', onPress: () => router.push('/auth/login') },
      ]);
      return;
    }
    try {
      await subscription.toggle();
    } catch (e) {
      Alert.alert('오류', e instanceof Error ? e.message : '구독 처리에 실패했습니다.');
    }
  };

  const coffeeChatSetting = coffeeChatSettingQuery.data;

  const handlePressCoffeeChat = () => {
    if (!isAuthenticated) {
      Alert.alert('로그인 필요', '커피챗을 신청하려면 로그인해주세요.', [
        { text: '취소', style: 'cancel' },
        { text: '로그인', onPress: () => router.push('/auth/login') },
      ]);
      return;
    }
    if (coffeeChatSetting?.openSessionId) {
      router.push({
        pathname: '/coffeechats/[sessionId]',
        params: { sessionId: coffeeChatSetting.openSessionId },
      });
      return;
    }
    setCoffeeChatModalOpen(true);
  };

  if (blogQuery.isLoading && postsQuery.isLoading) {
    return (
      <>
        <Stack.Screen options={{ title: headerTitle }} />
        <LoadingView message="블로그를 불러오는 중..." />
      </>
    );
  }

  if (blogQuery.isError) {
    return (
      <>
        <Stack.Screen options={{ title: headerTitle }} />
        <ErrorView
          message={blogQuery.error.message}
          onRetry={() => {
            void blogQuery.refetch();
            void postsQuery.refetch();
          }}
        />
      </>
    );
  }

  return (
    <View style={styles.container}>
      <Stack.Screen options={{ title: headerTitle }} />

      <FlatList
        data={posts}
        keyExtractor={(item) => item.postId}
        contentContainerStyle={[
          styles.listContent,
          { paddingBottom: spacing.lg + insets.bottom },
        ]}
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
        ListHeaderComponent={
          <View style={styles.headerWrap}>
            {blog && (
              <View style={styles.profileCard}>
                <View style={styles.profileTopRow}>
                  <View style={styles.avatar}>
                    <Text style={styles.avatarText}>
                      {(blog.title || blog.slug).charAt(0).toUpperCase()}
                    </Text>
                  </View>
                  <View style={styles.profileMeta}>
                    <Text style={styles.blogTitle} numberOfLines={2}>
                      {blog.title}
                    </Text>
                    <Text style={styles.blogSlug}>@{blog.slug}</Text>
                  </View>
                  {!isOwnBlog && (
                    <View style={styles.headerActions}>
                      {coffeeChatSetting?.enabled && (
                        <Pressable
                          onPress={handlePressCoffeeChat}
                          style={styles.coffeeChatButton}
                        >
                          <Ionicons name="cafe-outline" size={14} color={colors.primary} />
                          <Text style={styles.coffeeChatButtonText}>
                            {coffeeChatSetting.openSessionId ? '대화 보기' : '커피챗'}
                          </Text>
                        </Pressable>
                      )}
                      <Pressable
                        onPress={() => {
                          void handleToggleSubscribe();
                        }}
                        disabled={subscription.isPending}
                        style={[
                          styles.subscribeButton,
                          subscription.isSubscribed && styles.subscribeButtonActive,
                        ]}
                      >
                        <Text
                          style={[
                            styles.subscribeButtonText,
                            subscription.isSubscribed && styles.subscribeButtonTextActive,
                          ]}
                        >
                          {subscription.isSubscribed ? '구독 중' : '구독'}
                        </Text>
                      </Pressable>
                    </View>
                  )}
                </View>

                {blog.description ? (
                  <Text style={styles.blogDescription}>{blog.description}</Text>
                ) : null}

                <View style={styles.statsRow}>
                  <View style={styles.statBadge}>
                    <Ionicons name="people-outline" size={14} color={colors.textSecondary} />
                    <Text style={styles.statText}>구독자 {subscriberCount}명</Text>
                  </View>
                  {postsQuery.data?.pages[0] && (
                    <View style={styles.statBadge}>
                      <Ionicons
                        name="document-text-outline"
                        size={14}
                        color={colors.textSecondary}
                      />
                      <Text style={styles.statText}>
                        글 {postsQuery.data.pages[0].totalItems}개
                      </Text>
                    </View>
                  )}
                </View>
              </View>
            )}

            {categories.length > 0 && (
              <CategoryChips
                categories={categories}
                selectedSlug={selectedCategory}
                onSelect={setSelectedCategory}
              />
            )}
          </View>
        }
        ListEmptyComponent={
          postsQuery.isLoading ? (
            <LoadingView message="글 목록을 불러오는 중..." />
          ) : postsQuery.isError ? (
            <ErrorView
              message={postsQuery.error.message}
              onRetry={() => {
                void postsQuery.refetch();
              }}
            />
          ) : (
            <EmptyView
              icon="document-text-outline"
              title="표시할 글이 없습니다"
              description={
                selectedCategory
                  ? '선택한 카테고리에 발행된 글이 없습니다.'
                  : '아직 발행된 글이 없습니다.'
              }
            />
          )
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
              categoryName={item.categoryId ? categoryNameById.get(item.categoryId) : undefined}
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
            />
          );
        }}
      />

      {blog && coffeeChatSetting?.enabled && (
        <CoffeeChatRequestModal
          visible={coffeeChatModalOpen}
          blogTitle={blog.title}
          setting={coffeeChatSetting}
          isSubmitting={requestCoffeeChatMutation.isPending}
          onClose={() => setCoffeeChatModalOpen(false)}
          onSubmit={async (applicationMessage) => {
            const created = await requestCoffeeChatMutation.mutateAsync({ applicationMessage });
            setCoffeeChatModalOpen(false);
            router.push({
              pathname: '/coffeechats/[sessionId]',
              params: { sessionId: created.sessionId },
            });
          }}
        />
      )}
    </View>
  );
}

const styles = StyleSheet.create({
  container: {
    flex: 1,
    backgroundColor: colors.background,
  },
  listContent: {
    padding: spacing.lg,
    flexGrow: 1,
  },
  headerWrap: {
    gap: spacing.md,
    marginBottom: spacing.md,
  },
  profileCard: {
    backgroundColor: colors.surface,
    borderRadius: radius.lg,
    borderWidth: 1,
    borderColor: colors.border,
    padding: spacing.lg,
    gap: spacing.md,
  },
  profileTopRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: spacing.md,
  },
  avatar: {
    width: 48,
    height: 48,
    borderRadius: radius.full,
    backgroundColor: colors.primarySoft,
    alignItems: 'center',
    justifyContent: 'center',
  },
  avatarText: {
    fontSize: 20,
    fontWeight: '700',
    color: colors.primary,
  },
  profileMeta: {
    flex: 1,
    gap: 2,
  },
  blogTitle: {
    fontSize: 18,
    fontWeight: '700',
    color: colors.textPrimary,
  },
  blogSlug: {
    fontSize: 13,
    color: colors.textMuted,
  },
  headerActions: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 6,
  },
  coffeeChatButton: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 4,
    paddingHorizontal: 11,
    paddingVertical: 8,
    borderRadius: radius.full,
    borderWidth: 1,
    borderColor: colors.primary,
    backgroundColor: colors.surface,
  },
  coffeeChatButtonText: {
    fontSize: 12,
    fontWeight: '700',
    color: colors.primary,
  },
  subscribeButton: {
    paddingHorizontal: 14,
    paddingVertical: 8,
    borderRadius: radius.full,
    backgroundColor: colors.primary,
  },
  subscribeButtonActive: {
    backgroundColor: colors.primarySoft,
  },
  subscribeButtonText: {
    fontSize: 13,
    fontWeight: '700',
    color: colors.surface,
  },
  subscribeButtonTextActive: {
    color: colors.primary,
  },
  blogDescription: {
    fontSize: 14,
    lineHeight: 20,
    color: colors.textSecondary,
  },
  statsRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: spacing.md,
    paddingTop: spacing.sm,
    borderTopWidth: 1,
    borderTopColor: colors.borderSubtle,
  },
  statBadge: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 5,
  },
  statText: {
    fontSize: 12,
    fontWeight: '600',
    color: colors.textSecondary,
  },
  separator: {
    height: spacing.md,
  },
  footerLoader: {
    paddingVertical: spacing.lg,
    alignItems: 'center',
  },
});
