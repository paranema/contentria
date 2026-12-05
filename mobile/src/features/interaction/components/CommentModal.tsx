import { formatPublishedDate } from '@/shared/lib/formatDate';
import { colors, radius, spacing } from '@/shared/theme/tokens';
import { EmptyView, LoadingView } from '@/shared/ui/StateViews';
import { Ionicons } from '@expo/vector-icons';
import { useState } from 'react';
import {
  ActivityIndicator,
  Alert,
  FlatList,
  KeyboardAvoidingView,
  Modal,
  Platform,
  Pressable,
  StyleSheet,
  Text,
  TextInput,
  View,
} from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { CommentAuthor, CommentView } from '../types';

interface CommentModalProps {
  visible: boolean;
  onClose: () => void;
  comments: CommentView[];
  authors: Record<string, CommentAuthor>;
  isLoading: boolean;
  hasNextPage: boolean;
  isFetchingNextPage: boolean;
  onFetchNextPage: () => void;
  isAuthenticated: boolean;
  currentAccountId: string | null;
  isWriting: boolean;
  onWrite: (body: string, parentId?: string | null) => Promise<void>;
  onDelete: (commentId: string) => Promise<void>;
  onRequireLogin: () => void;
}

export function CommentModal({
  visible,
  onClose,
  comments,
  authors,
  isLoading,
  hasNextPage,
  isFetchingNextPage,
  onFetchNextPage,
  isAuthenticated,
  currentAccountId,
  isWriting,
  onWrite,
  onDelete,
  onRequireLogin,
}: CommentModalProps) {
  const insets = useSafeAreaInsets();
  const [draft, setDraft] = useState('');
  const [errorText, setErrorText] = useState<string | null>(null);

  const handleSubmit = async () => {
    const trimmed = draft.trim();
    if (!trimmed || isWriting) return;
    setErrorText(null);
    try {
      await onWrite(trimmed);
      setDraft('');
    } catch (e) {
      setErrorText(e instanceof Error ? e.message : '댓글 작성에 실패했습니다.');
    }
  };

  const confirmDelete = (commentId: string) => {
    Alert.alert('댓글 삭제', '이 댓글을 삭제할까요?', [
      { text: '취소', style: 'cancel' },
      {
        text: '삭제',
        style: 'destructive',
        onPress: () => {
          void onDelete(commentId);
        },
      },
    ]);
  };

  const renderCommentItem = (item: CommentView, isReply = false) => {
    const authorName = item.commenterId
      ? (authors[item.commenterId]?.displayName ?? '회원')
      : '삭제됨';
    const isMine = Boolean(currentAccountId && item.commenterId === currentAccountId && !item.removed);

    return (
      <View key={item.commentId} style={[styles.commentCard, isReply && styles.replyCard]}>
        <View style={styles.commentHeader}>
          <View style={styles.authorRow}>
            <Text style={styles.authorName}>{authorName}</Text>
            <Text style={styles.dateText}>{formatPublishedDate(item.createdAt)}</Text>
            {item.edited && !item.removed && <Text style={styles.editedTag}>수정됨</Text>}
          </View>
          {isMine && (
            <Pressable
              onPress={() => confirmDelete(item.commentId)}
              hitSlop={8}
              accessibilityLabel="댓글 삭제"
            >
              <Ionicons name="trash-outline" size={15} color={colors.textMuted} />
            </Pressable>
          )}
        </View>
        <Text style={[styles.commentBody, item.removed && styles.removedBody]}>
          {item.removed ? '삭제된 댓글입니다.' : item.body}
        </Text>
      </View>
    );
  };

  return (
    <Modal visible={visible} animationType="slide" presentationStyle="pageSheet" onRequestClose={onClose}>
      <KeyboardAvoidingView
        style={[styles.container, { paddingTop: Platform.OS === 'android' ? insets.top : 0 }]}
        behavior={Platform.OS === 'ios' ? 'padding' : undefined}
      >
        <View style={styles.header}>
          <Text style={styles.headerTitle}>댓글</Text>
          <Pressable onPress={onClose} hitSlop={8} accessibilityLabel="댓글 닫기">
            <Ionicons name="close" size={24} color={colors.textPrimary} />
          </Pressable>
        </View>

        {isLoading ? (
          <LoadingView message="댓글을 불러오는 중..." />
        ) : (
          <FlatList
            data={comments}
            keyExtractor={(item) => item.commentId}
            contentContainerStyle={styles.listContent}
            ItemSeparatorComponent={() => <View style={styles.separator} />}
            ListEmptyComponent={
              <EmptyView
                icon="chatbubble-outline"
                title="아직 댓글이 없습니다"
                description="첫 번째 댓글을 남겨보세요."
              />
            }
            ListFooterComponent={
              hasNextPage ? (
                <Pressable
                  onPress={onFetchNextPage}
                  disabled={isFetchingNextPage}
                  style={styles.loadMoreButton}
                >
                  {isFetchingNextPage ? (
                    <ActivityIndicator size="small" color={colors.primary} />
                  ) : (
                    <Text style={styles.loadMoreText}>댓글 더 보기</Text>
                  )}
                </Pressable>
              ) : undefined
            }
            renderItem={({ item }) => (
              <View style={styles.threadWrap}>
                {renderCommentItem(item, false)}
                {item.replies.map((reply) => renderCommentItem(reply, true))}
              </View>
            )}
          />
        )}

        <View
          style={[
            styles.composerWrap,
            { paddingBottom: Math.max(insets.bottom, spacing.md) },
          ]}
        >
          {errorText ? <Text style={styles.errorText}>{errorText}</Text> : null}
          {isAuthenticated ? (
            <View style={styles.inputRow}>
              <TextInput
                value={draft}
                onChangeText={setDraft}
                placeholder="댓글을 입력하세요..."
                placeholderTextColor={colors.textPlaceholder}
                style={styles.input}
                multiline
                maxLength={1000}
              />
              <Pressable
                onPress={() => {
                  void handleSubmit();
                }}
                disabled={!draft.trim() || isWriting}
                style={[
                  styles.sendButton,
                  (!draft.trim() || isWriting) && styles.sendButtonDisabled,
                ]}
              >
                {isWriting ? (
                  <ActivityIndicator size="small" color={colors.surface} />
                ) : (
                  <Ionicons name="send" size={16} color={colors.surface} />
                )}
              </Pressable>
            </View>
          ) : (
            <Pressable
              onPress={() => {
                onClose();
                onRequireLogin();
              }}
              style={styles.loginBar}
            >
              <Text style={styles.loginBarText}>로그인하고 댓글 남기기</Text>
              <Ionicons name="chevron-forward" size={16} color={colors.primary} />
            </Pressable>
          )}
        </View>
      </KeyboardAvoidingView>
    </Modal>
  );
}

const styles = StyleSheet.create({
  container: {
    flex: 1,
    backgroundColor: colors.background,
  },
  header: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingHorizontal: spacing.lg,
    paddingVertical: spacing.md,
    backgroundColor: colors.surface,
    borderBottomWidth: 1,
    borderBottomColor: colors.border,
  },
  headerTitle: {
    fontSize: 17,
    fontWeight: '700',
    color: colors.textPrimary,
  },
  listContent: {
    padding: spacing.lg,
    flexGrow: 1,
  },
  separator: {
    height: spacing.md,
  },
  threadWrap: {
    gap: spacing.xs,
  },
  commentCard: {
    backgroundColor: colors.surface,
    borderRadius: radius.md,
    borderWidth: 1,
    borderColor: colors.border,
    padding: spacing.md,
    gap: 6,
  },
  replyCard: {
    marginLeft: spacing.xl,
    backgroundColor: '#fafafa',
  },
  commentHeader: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
  },
  authorRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 6,
  },
  authorName: {
    fontSize: 13,
    fontWeight: '700',
    color: colors.textPrimary,
  },
  dateText: {
    fontSize: 11,
    color: colors.textPlaceholder,
  },
  editedTag: {
    fontSize: 11,
    color: colors.textMuted,
  },
  commentBody: {
    fontSize: 14,
    lineHeight: 20,
    color: colors.textSecondary,
  },
  removedBody: {
    fontStyle: 'italic',
    color: colors.textPlaceholder,
  },
  loadMoreButton: {
    marginTop: spacing.md,
    paddingVertical: spacing.sm,
    alignItems: 'center',
  },
  loadMoreText: {
    fontSize: 13,
    fontWeight: '600',
    color: colors.primary,
  },
  composerWrap: {
    backgroundColor: colors.surface,
    borderTopWidth: 1,
    borderTopColor: colors.border,
    paddingHorizontal: spacing.lg,
    paddingTop: spacing.md,
    gap: spacing.xs,
  },
  errorText: {
    fontSize: 12,
    color: colors.danger,
  },
  inputRow: {
    flexDirection: 'row',
    alignItems: 'flex-end',
    gap: spacing.sm,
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
  loginBar: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 6,
    paddingVertical: 12,
    borderRadius: radius.md,
    backgroundColor: colors.primarySoft,
  },
  loginBarText: {
    fontSize: 14,
    fontWeight: '600',
    color: colors.primary,
  },
});
