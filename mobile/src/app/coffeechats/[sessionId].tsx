import {
  statusColors,
  statusLabel,
} from '@/features/coffeechat/components/CoffeeChatSessionCard';
import {
  useCoffeeChatActions,
  useCoffeeChatMessages,
  useCoffeeChatSession,
} from '@/features/coffeechat/hooks/useCoffeeChats';
import { CoffeeChatMessage } from '@/features/coffeechat/types';
import { useAuth } from '@/features/member/providers/AuthProvider';
import { formatPublishedDate } from '@/shared/lib/formatDate';
import { colors, radius, spacing } from '@/shared/theme/tokens';
import { ErrorView, LoadingView } from '@/shared/ui/StateViews';
import { Ionicons } from '@expo/vector-icons';
import { Stack, useLocalSearchParams } from 'expo-router';
import { useEffect, useMemo, useRef, useState } from 'react';
import {
  ActivityIndicator,
  Alert,
  FlatList,
  KeyboardAvoidingView,
  Platform,
  Pressable,
  StyleSheet,
  Text,
  TextInput,
  View,
} from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';

function firstParam(value: string | string[] | undefined): string {
  if (Array.isArray(value)) return value[0] ?? '';
  return value ?? '';
}

export default function CoffeeChatDetailScreen() {
  const insets = useSafeAreaInsets();
  const { user, isAuthenticated } = useAuth();
  const params = useLocalSearchParams<{ sessionId: string }>();
  const sessionId = firstParam(params.sessionId);

  const [draft, setDraft] = useState('');
  const listRef = useRef<FlatList<CoffeeChatMessage>>(null);

  const sessionQuery = useCoffeeChatSession(sessionId, isAuthenticated);
  const session = sessionQuery.data;
  const isActive = session?.status === 'ACTIVE';

  const messagesQuery = useCoffeeChatMessages(sessionId, isAuthenticated, isActive);
  const actions = useCoffeeChatActions(sessionId);

  const messages = useMemo<CoffeeChatMessage[]>(() => {
    const pages = messagesQuery.data?.pages ?? [];
    const merged = pages.flatMap((page) => page.messages);
    return [...merged].sort(
      (a, b) => new Date(a.createdAt).getTime() - new Date(b.createdAt).getTime()
    );
  }, [messagesQuery.data]);

  const lastMessageId = messages[messages.length - 1]?.messageId;

  useEffect(() => {
    if (sessionId && isAuthenticated && session?.unread) {
      void actions.markRead();
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [sessionId, isAuthenticated, session?.unread, lastMessageId]);

  const handleAccept = async () => {
    try {
      await actions.accept();
    } catch (e) {
      Alert.alert('오류', e instanceof Error ? e.message : '수락 처리에 실패했습니다.');
    }
  };

  const handleDecline = () => {
    Alert.alert('커피챗 거절', '이 커피챗 신청을 거절할까요?', [
      { text: '취소', style: 'cancel' },
      {
        text: '거절',
        style: 'destructive',
        onPress: () => {
          void actions.decline(null).catch((e) => {
            Alert.alert('오류', e instanceof Error ? e.message : '거절 처리에 실패했습니다.');
          });
        },
      },
    ]);
  };

  const handleCancel = () => {
    Alert.alert('신청 취소', '보낸 커피챗 신청을 취소할까요?', [
      { text: '닫기', style: 'cancel' },
      {
        text: '신청 취소',
        style: 'destructive',
        onPress: () => {
          void actions.cancel().catch((e) => {
            Alert.alert('오류', e instanceof Error ? e.message : '취소 처리에 실패했습니다.');
          });
        },
      },
    ]);
  };

  const handleComplete = () => {
    Alert.alert('대화 종료', '커피챗 대화를 완료하고 종료할까요?', [
      { text: '취소', style: 'cancel' },
      {
        text: '대화 종료',
        style: 'destructive',
        onPress: () => {
          void actions.complete().catch((e) => {
            Alert.alert('오류', e instanceof Error ? e.message : '종료 처리에 실패했습니다.');
          });
        },
      },
    ]);
  };

  const handleSend = async () => {
    const trimmed = draft.trim();
    if (!trimmed || actions.isSending) return;
    setDraft('');
    try {
      await actions.sendMessage(trimmed);
      setTimeout(() => {
        listRef.current?.scrollToEnd({ animated: true });
      }, 100);
    } catch (e) {
      setDraft(trimmed);
      Alert.alert('오류', e instanceof Error ? e.message : '메시지 전송에 실패했습니다.');
    }
  };

  const headerTitle = session ? session.counterpart.displayName : '커피챗';

  if (sessionQuery.isLoading) {
    return (
      <>
        <Stack.Screen options={{ title: headerTitle }} />
        <LoadingView message="커피챗을 불러오는 중..." />
      </>
    );
  }

  if (sessionQuery.isError || !session) {
    return (
      <>
        <Stack.Screen options={{ title: headerTitle }} />
        <ErrorView
          message={sessionQuery.error?.message ?? '커피챗 정보를 찾을 수 없습니다.'}
          onRetry={() => {
            void sessionQuery.refetch();
          }}
        />
      </>
    );
  }

  const badge = statusColors(session.status);

  return (
    <KeyboardAvoidingView
      style={styles.container}
      behavior={Platform.OS === 'ios' ? 'padding' : undefined}
      keyboardVerticalOffset={Platform.OS === 'ios' ? 90 : 0}
    >
      <Stack.Screen
        options={{
          title: headerTitle,
          headerRight: isActive
            ? () => (
                <Pressable
                  onPress={handleComplete}
                  disabled={actions.isMutating}
                  hitSlop={8}
                >
                  <Text style={styles.completeHeaderButton}>종료</Text>
                </Pressable>
              )
            : undefined,
        }}
      />

      <View style={styles.statusBanner}>
        <View style={styles.bannerLeft}>
          <View style={[styles.statusBadge, { backgroundColor: badge.bg }]}>
            <Text style={[styles.statusText, { color: badge.fg }]}>
              {statusLabel(session.status)}
            </Text>
          </View>
          <Text style={styles.blogLabel} numberOfLines={1}>
            {session.blog.title}
          </Text>
        </View>
      </View>

      {session.status === 'PENDING' && (
        <View style={styles.pendingBanner}>
          {session.viewerRole === 'HOST' ? (
            <View style={styles.pendingActions}>
              <Pressable
                onPress={() => {
                  void handleAccept();
                }}
                disabled={actions.isMutating}
                style={styles.acceptButton}
              >
                <Text style={styles.acceptButtonText}>수락하고 대화 시작</Text>
              </Pressable>
              <Pressable
                onPress={handleDecline}
                disabled={actions.isMutating}
                style={styles.declineButton}
              >
                <Text style={styles.declineButtonText}>거절</Text>
              </Pressable>
            </View>
          ) : (
            <View style={styles.guestPendingRow}>
              <Text style={styles.pendingHint}>상대방의 수락을 기다리고 있습니다.</Text>
              <Pressable
                onPress={handleCancel}
                disabled={actions.isMutating}
                style={styles.cancelChip}
              >
                <Text style={styles.cancelChipText}>신청 취소</Text>
              </Pressable>
            </View>
          )}
        </View>
      )}

      <FlatList
        ref={listRef}
        data={messages}
        keyExtractor={(item) => item.messageId}
        contentContainerStyle={styles.listContent}
        onContentSizeChange={() => {
          if (messages.length > 0) {
            listRef.current?.scrollToEnd({ animated: false });
          }
        }}
        ListHeaderComponent={
          <View style={styles.headerBlock}>
            {messagesQuery.hasNextPage && (
              <Pressable
                onPress={() => {
                  if (!messagesQuery.isFetchingNextPage) {
                    void messagesQuery.fetchNextPage();
                  }
                }}
                style={styles.loadEarlierButton}
              >
                {messagesQuery.isFetchingNextPage ? (
                  <ActivityIndicator size="small" color={colors.primary} />
                ) : (
                  <Text style={styles.loadEarlierText}>이전 메시지 불러오기</Text>
                )}
              </Pressable>
            )}

            <View style={styles.applicationCard}>
              <Text style={styles.applicationLabel}>신청 메시지</Text>
              <Text style={styles.applicationBody}>{session.applicationMessage}</Text>
              {session.declineReason ? (
                <Text style={styles.declineReason}>거절 사유: {session.declineReason}</Text>
              ) : null}
            </View>
          </View>
        }
        renderItem={({ item }) => {
          if (item.kind === 'SYSTEM') {
            return (
              <View style={styles.systemWrap}>
                <Text style={styles.systemText}>{item.body}</Text>
              </View>
            );
          }

          const isMine = Boolean(user && item.senderId === user.accountId);
          return (
            <View style={[styles.bubbleRow, isMine && styles.bubbleRowMine]}>
              <View style={[styles.bubble, isMine ? styles.bubbleMine : styles.bubbleOther]}>
                <Text style={[styles.bubbleText, isMine && styles.bubbleTextMine]}>
                  {item.body}
                </Text>
              </View>
              <Text style={styles.bubbleTime}>{formatPublishedDate(item.createdAt)}</Text>
            </View>
          );
        }}
      />

      {isActive ? (
        <View
          style={[
            styles.composerWrap,
            { paddingBottom: Math.max(insets.bottom, spacing.md) },
          ]}
        >
          <TextInput
            value={draft}
            onChangeText={setDraft}
            placeholder="메시지를 입력하세요..."
            placeholderTextColor={colors.textPlaceholder}
            multiline
            maxLength={2000}
            style={styles.input}
          />
          <Pressable
            onPress={() => {
              void handleSend();
            }}
            disabled={!draft.trim() || actions.isSending}
            style={[
              styles.sendButton,
              (!draft.trim() || actions.isSending) && styles.sendButtonDisabled,
            ]}
          >
            {actions.isSending ? (
              <ActivityIndicator size="small" color={colors.surface} />
            ) : (
              <Ionicons name="send" size={16} color={colors.surface} />
            )}
          </Pressable>
        </View>
      ) : (
        <View
          style={[
            styles.closedFooter,
            { paddingBottom: Math.max(insets.bottom, spacing.md) },
          ]}
        >
          <Text style={styles.closedFooterText}>
            {session.status === 'PENDING'
              ? '신청이 수락되면 메시지를 보낼 수 있습니다.'
              : '종료된 커피챗입니다.'}
          </Text>
        </View>
      )}
    </KeyboardAvoidingView>
  );
}

const styles = StyleSheet.create({
  container: {
    flex: 1,
    backgroundColor: colors.background,
  },
  completeHeaderButton: {
    fontSize: 14,
    fontWeight: '600',
    color: colors.danger,
  },
  statusBanner: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingHorizontal: spacing.lg,
    paddingVertical: spacing.sm,
    backgroundColor: colors.surface,
    borderBottomWidth: 1,
    borderBottomColor: colors.borderSubtle,
  },
  bannerLeft: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: spacing.sm,
    flex: 1,
  },
  statusBadge: {
    paddingHorizontal: 9,
    paddingVertical: 3,
    borderRadius: radius.full,
  },
  statusText: {
    fontSize: 11,
    fontWeight: '700',
  },
  blogLabel: {
    fontSize: 13,
    color: colors.textMuted,
    flexShrink: 1,
  },
  pendingBanner: {
    paddingHorizontal: spacing.lg,
    paddingVertical: spacing.md,
    backgroundColor: colors.surface,
    borderBottomWidth: 1,
    borderBottomColor: colors.border,
  },
  pendingActions: {
    flexDirection: 'row',
    gap: spacing.sm,
  },
  acceptButton: {
    flex: 1,
    backgroundColor: colors.primary,
    borderRadius: radius.md,
    paddingVertical: 11,
    alignItems: 'center',
  },
  acceptButtonText: {
    fontSize: 14,
    fontWeight: '700',
    color: colors.surface,
  },
  declineButton: {
    paddingHorizontal: 18,
    borderRadius: radius.md,
    borderWidth: 1,
    borderColor: colors.border,
    justifyContent: 'center',
  },
  declineButtonText: {
    fontSize: 14,
    fontWeight: '600',
    color: colors.danger,
  },
  guestPendingRow: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    gap: spacing.sm,
  },
  pendingHint: {
    fontSize: 13,
    color: colors.textSecondary,
    flex: 1,
  },
  cancelChip: {
    paddingHorizontal: 12,
    paddingVertical: 6,
    borderRadius: radius.full,
    borderWidth: 1,
    borderColor: colors.border,
  },
  cancelChipText: {
    fontSize: 12,
    fontWeight: '600',
    color: colors.danger,
  },
  listContent: {
    padding: spacing.lg,
    gap: spacing.sm,
    flexGrow: 1,
  },
  headerBlock: {
    gap: spacing.md,
    marginBottom: spacing.md,
  },
  loadEarlierButton: {
    alignItems: 'center',
    paddingVertical: spacing.xs,
  },
  loadEarlierText: {
    fontSize: 12,
    fontWeight: '600',
    color: colors.primary,
  },
  applicationCard: {
    backgroundColor: colors.surface,
    borderRadius: radius.md,
    borderWidth: 1,
    borderColor: colors.border,
    padding: spacing.md,
    gap: 6,
  },
  applicationLabel: {
    fontSize: 11,
    fontWeight: '700',
    color: colors.textMuted,
  },
  applicationBody: {
    fontSize: 14,
    lineHeight: 20,
    color: colors.textPrimary,
  },
  declineReason: {
    fontSize: 12,
    color: colors.danger,
    marginTop: 4,
  },
  systemWrap: {
    alignItems: 'center',
    marginVertical: spacing.xs,
  },
  systemText: {
    fontSize: 12,
    color: colors.textMuted,
    backgroundColor: colors.borderSubtle,
    paddingHorizontal: 12,
    paddingVertical: 4,
    borderRadius: radius.full,
    overflow: 'hidden',
  },
  bubbleRow: {
    alignItems: 'flex-start',
    gap: 3,
    marginVertical: 2,
  },
  bubbleRowMine: {
    alignItems: 'flex-end',
  },
  bubble: {
    maxWidth: '80%',
    borderRadius: radius.lg,
    paddingHorizontal: 14,
    paddingVertical: 10,
  },
  bubbleMine: {
    backgroundColor: colors.primary,
    borderBottomRightRadius: 4,
  },
  bubbleOther: {
    backgroundColor: colors.surface,
    borderWidth: 1,
    borderColor: colors.border,
    borderBottomLeftRadius: 4,
  },
  bubbleText: {
    fontSize: 14,
    lineHeight: 20,
    color: colors.textPrimary,
  },
  bubbleTextMine: {
    color: colors.surface,
  },
  bubbleTime: {
    fontSize: 10,
    color: colors.textPlaceholder,
    paddingHorizontal: 4,
  },
  composerWrap: {
    flexDirection: 'row',
    alignItems: 'flex-end',
    gap: spacing.sm,
    backgroundColor: colors.surface,
    borderTopWidth: 1,
    borderTopColor: colors.border,
    paddingHorizontal: spacing.lg,
    paddingTop: spacing.sm,
  },
  input: {
    flex: 1,
    minHeight: 40,
    maxHeight: 100,
    borderRadius: radius.md,
    borderWidth: 1,
    borderColor: colors.border,
    backgroundColor: colors.background,
    paddingHorizontal: spacing.md,
    paddingVertical: 10,
    fontSize: 14,
    color: colors.textPrimary,
  },
  sendButton: {
    width: 40,
    height: 40,
    borderRadius: radius.md,
    backgroundColor: colors.primary,
    alignItems: 'center',
    justifyContent: 'center',
  },
  sendButtonDisabled: {
    opacity: 0.45,
  },
  closedFooter: {
    backgroundColor: colors.surface,
    borderTopWidth: 1,
    borderTopColor: colors.border,
    paddingHorizontal: spacing.lg,
    paddingTop: spacing.md,
    alignItems: 'center',
  },
  closedFooterText: {
    fontSize: 13,
    color: colors.textMuted,
  },
});
