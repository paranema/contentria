import { CoffeeChatSessionCard } from '@/features/coffeechat/components/CoffeeChatSessionCard';
import { useMyCoffeeChats } from '@/features/coffeechat/hooks/useCoffeeChats';
import { CoffeeChatListFilter, CoffeeChatSessionItem } from '@/features/coffeechat/types';
import { LoginPrompt } from '@/features/member/components/LoginPrompt';
import { useAuth } from '@/features/member/providers/AuthProvider';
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

const FILTERS: { key: CoffeeChatListFilter; label: string }[] = [
  { key: 'ALL', label: '전체' },
  { key: 'ACTIVE', label: '대화 중' },
  { key: 'PENDING', label: '대기 중' },
  { key: 'CLOSED', label: '종료' },
];

export default function CoffeeChatsScreen() {
  const router = useRouter();
  const { isAuthenticated, isInitializing } = useAuth();
  const [filter, setFilter] = useState<CoffeeChatListFilter>('ALL');

  const chatsQuery = useMyCoffeeChats(filter, isAuthenticated);

  const sessions = useMemo<CoffeeChatSessionItem[]>(
    () => chatsQuery.data?.pages.flatMap((page) => page.items) ?? [],
    [chatsQuery.data]
  );

  if (isInitializing) {
    return <LoadingView message="세션을 확인하는 중..." />;
  }

  if (!isAuthenticated) {
    return (
      <LoginPrompt
        icon="cafe-outline"
        title="블로그 작성자와 1:1 커피챗"
        description="로그인하면 관심 있는 블로그 작성자에게 커피챗을 신청하고 대화를 나눌 수 있습니다."
        onPressLogin={() => router.push('/auth/login')}
        onPressSignUp={() => router.push('/auth/signup')}
      />
    );
  }

  return (
    <View style={styles.container}>
      <View style={styles.filterBar}>
        {FILTERS.map((item) => {
          const active = filter === item.key;
          return (
            <Pressable
              key={item.key}
              onPress={() => setFilter(item.key)}
              style={[styles.filterPill, active && styles.filterPillActive]}
            >
              <Text style={[styles.filterText, active && styles.filterTextActive]}>
                {item.label}
              </Text>
            </Pressable>
          );
        })}
      </View>

      {chatsQuery.isLoading ? (
        <LoadingView message="커피챗 목록을 불러오는 중..." />
      ) : chatsQuery.isError ? (
        <ErrorView
          message={chatsQuery.error.message}
          onRetry={() => {
            void chatsQuery.refetch();
          }}
        />
      ) : (
        <FlatList
          data={sessions}
          keyExtractor={(item) => item.sessionId}
          contentContainerStyle={styles.listContent}
          ItemSeparatorComponent={() => <View style={styles.separator} />}
          refreshControl={
            <RefreshControl
              refreshing={chatsQuery.isRefetching}
              onRefresh={() => {
                void chatsQuery.refetch();
              }}
              tintColor={colors.primary}
            />
          }
          onEndReached={() => {
            if (chatsQuery.hasNextPage && !chatsQuery.isFetchingNextPage) {
              void chatsQuery.fetchNextPage();
            }
          }}
          onEndReachedThreshold={0.4}
          ListEmptyComponent={
            <EmptyView
              icon="cafe-outline"
              title="진행 중인 커피챗이 없습니다"
              description="블로그 홈에서 커피챗이 열려 있는 작성자에게 대화를 신청해보세요."
            />
          }
          ListFooterComponent={
            chatsQuery.isFetchingNextPage ? (
              <View style={styles.footerLoader}>
                <ActivityIndicator size="small" color={colors.primary} />
              </View>
            ) : undefined
          }
          renderItem={({ item }) => (
            <CoffeeChatSessionCard
              session={item}
              onPress={() =>
                router.push({
                  pathname: '/coffeechats/[sessionId]',
                  params: { sessionId: item.sessionId },
                })
              }
            />
          )}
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
    paddingHorizontal: 13,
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
