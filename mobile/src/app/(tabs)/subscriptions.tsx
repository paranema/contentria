import {
  useMySubscriptions,
  useUnsubscribeMutation,
} from '@/features/interaction/hooks/useInteractions';
import { LoginPrompt } from '@/features/member/components/LoginPrompt';
import { useAuth } from '@/features/member/providers/AuthProvider';
import { formatPublishedDate } from '@/shared/lib/formatDate';
import { colors, radius, spacing } from '@/shared/theme/tokens';
import { EmptyView, ErrorView, LoadingView } from '@/shared/ui/StateViews';
import { Ionicons } from '@expo/vector-icons';
import { useRouter } from 'expo-router';
import { Alert, FlatList, Pressable, RefreshControl, StyleSheet, Text, View } from 'react-native';

export default function SubscriptionsScreen() {
  const router = useRouter();
  const { isAuthenticated, isInitializing } = useAuth();
  const subscriptionsQuery = useMySubscriptions(isAuthenticated);
  const unsubscribeMutation = useUnsubscribeMutation();

  if (isInitializing) {
    return <LoadingView message="세션을 확인하는 중..." />;
  }

  if (!isAuthenticated) {
    return (
      <LoginPrompt
        icon="bookmark-outline"
        title="구독 중인 블로그를 모아보세요"
        description="로그인하면 관심 있는 블로그를 구독하고 한곳에서 바로 이동할 수 있습니다."
        onPressLogin={() => router.push('/auth/login')}
        onPressSignUp={() => router.push('/auth/signup')}
      />
    );
  }

  if (subscriptionsQuery.isLoading) {
    return <LoadingView message="구독 목록을 불러오는 중..." />;
  }

  if (subscriptionsQuery.isError) {
    return (
      <ErrorView
        message={subscriptionsQuery.error.message}
        onRetry={() => {
          void subscriptionsQuery.refetch();
        }}
      />
    );
  }

  const subscriptions = subscriptionsQuery.data ?? [];

  const handleUnsubscribe = (slug: string) => {
    Alert.alert('구독 취소', `@${slug} 블로그 구독을 취소할까요?`, [
      { text: '닫기', style: 'cancel' },
      {
        text: '구독 취소',
        style: 'destructive',
        onPress: () => {
          void unsubscribeMutation.mutateAsync(slug);
        },
      },
    ]);
  };

  return (
    <View style={styles.container}>
      <FlatList
        data={subscriptions}
        keyExtractor={(item) => item.blogId}
        contentContainerStyle={styles.listContent}
        ItemSeparatorComponent={() => <View style={styles.separator} />}
        refreshControl={
          <RefreshControl
            refreshing={subscriptionsQuery.isRefetching}
            onRefresh={() => {
              void subscriptionsQuery.refetch();
            }}
            tintColor={colors.primary}
          />
        }
        ListEmptyComponent={
          <EmptyView
            icon="bookmark-outline"
            title="구독 중인 블로그가 없습니다"
            description="홈 피드에서 마음에 드는 블로그를 찾아 구독해보세요."
          />
        }
        renderItem={({ item }) => (
          <Pressable
            onPress={() =>
              router.push({
                pathname: '/blogs/[blogSlug]',
                params: { blogSlug: item.slug },
              })
            }
            style={({ pressed }) => [styles.card, pressed && styles.cardPressed]}
          >
            <View style={styles.avatar}>
              <Text style={styles.avatarText}>{item.slug.charAt(0).toUpperCase()}</Text>
            </View>
            <View style={styles.infoCol}>
              <Text style={styles.slugText}>@{item.slug}</Text>
              <Text style={styles.dateText}>
                구독일 {formatPublishedDate(item.subscribedAt)}
              </Text>
            </View>
            <Pressable
              onPress={(e) => {
                e.stopPropagation();
                handleUnsubscribe(item.slug);
              }}
              hitSlop={8}
              style={styles.unsubscribeButton}
            >
              <Ionicons name="checkmark" size={14} color={colors.primary} />
              <Text style={styles.unsubscribeText}>구독 중</Text>
            </Pressable>
          </Pressable>
        )}
      />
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
  separator: {
    height: spacing.md,
  },
  card: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: spacing.md,
    backgroundColor: colors.surface,
    borderRadius: radius.lg,
    borderWidth: 1,
    borderColor: colors.border,
    padding: spacing.lg,
  },
  cardPressed: {
    backgroundColor: '#fafafa',
  },
  avatar: {
    width: 42,
    height: 42,
    borderRadius: radius.full,
    backgroundColor: colors.primarySoft,
    alignItems: 'center',
    justifyContent: 'center',
  },
  avatarText: {
    fontSize: 17,
    fontWeight: '700',
    color: colors.primary,
  },
  infoCol: {
    flex: 1,
    gap: 2,
  },
  slugText: {
    fontSize: 15,
    fontWeight: '700',
    color: colors.textPrimary,
  },
  dateText: {
    fontSize: 12,
    color: colors.textMuted,
  },
  unsubscribeButton: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 4,
    paddingHorizontal: 10,
    paddingVertical: 6,
    borderRadius: radius.full,
    backgroundColor: colors.primarySoft,
  },
  unsubscribeText: {
    fontSize: 12,
    fontWeight: '600',
    color: colors.primary,
  },
});
