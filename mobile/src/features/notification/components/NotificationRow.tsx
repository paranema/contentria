import { formatPublishedDate } from '@/shared/lib/formatDate';
import { colors, radius, spacing } from '@/shared/theme/tokens';
import { Ionicons } from '@expo/vector-icons';
import { ComponentProps } from 'react';
import { Pressable, StyleSheet, Text, View } from 'react-native';
import { NotificationKind, NotificationView } from '../types';

interface NotificationRowProps {
  notification: NotificationView;
  actorName: string | null;
  postTitle: string | null;
  onPress: () => void;
}

function iconForKind(kind: NotificationKind): ComponentProps<typeof Ionicons>['name'] {
  switch (kind) {
    case 'NEW_POST':
      return 'document-text-outline';
    case 'COMMENT_ON_POST':
    case 'REPLY_TO_COMMENT':
      return 'chatbubble-outline';
    case 'COFFEE_CHAT_REQUESTED':
    case 'COFFEE_CHAT_ACCEPTED':
    case 'COFFEE_CHAT_DECLINED':
      return 'cafe-outline';
  }
}

function messageForNotification(
  kind: NotificationKind,
  actorName: string | null,
  postTitle: string | null
): string {
  const actor = actorName ?? '회원';
  const postLabel = postTitle ? `"${postTitle}"` : '게시글';

  switch (kind) {
    case 'NEW_POST':
      return `${actor}님이 새 글 ${postLabel}을 발행했습니다.`;
    case 'COMMENT_ON_POST':
      return `${actor}님이 ${postLabel}에 댓글을 남겼습니다.`;
    case 'REPLY_TO_COMMENT':
      return `${actor}님이 내 댓글에 답글을 남겼습니다.`;
    case 'COFFEE_CHAT_REQUESTED':
      return `${actor}님이 커피챗을 신청했습니다.`;
    case 'COFFEE_CHAT_ACCEPTED':
      return `${actor}님이 커피챗 신청을 수락했습니다.`;
    case 'COFFEE_CHAT_DECLINED':
      return `${actor}님이 커피챗 신청을 거절했습니다.`;
  }
}

export function NotificationRow({
  notification,
  actorName,
  postTitle,
  onPress,
}: NotificationRowProps) {
  return (
    <Pressable
      onPress={onPress}
      style={({ pressed }) => [
        styles.row,
        !notification.read && styles.rowUnread,
        pressed && styles.rowPressed,
      ]}
    >
      <View style={[styles.iconWrap, !notification.read && styles.iconWrapUnread]}>
        <Ionicons
          name={iconForKind(notification.kind)}
          size={18}
          color={notification.read ? colors.textMuted : colors.primary}
        />
      </View>

      <View style={styles.content}>
        <Text style={[styles.message, !notification.read && styles.messageUnread]}>
          {messageForNotification(notification.kind, actorName, postTitle)}
        </Text>
        <Text style={styles.date}>{formatPublishedDate(notification.createdAt)}</Text>
      </View>

      {!notification.read && <View style={styles.unreadDot} />}
    </Pressable>
  );
}

const styles = StyleSheet.create({
  row: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: spacing.md,
    backgroundColor: colors.surface,
    borderRadius: radius.lg,
    borderWidth: 1,
    borderColor: colors.border,
    padding: spacing.lg,
  },
  rowUnread: {
    borderColor: '#c7d2fe',
    backgroundColor: '#f8f9ff',
  },
  rowPressed: {
    opacity: 0.88,
  },
  iconWrap: {
    width: 38,
    height: 38,
    borderRadius: radius.full,
    backgroundColor: colors.borderSubtle,
    alignItems: 'center',
    justifyContent: 'center',
  },
  iconWrapUnread: {
    backgroundColor: colors.primarySoft,
  },
  content: {
    flex: 1,
    gap: 4,
  },
  message: {
    fontSize: 14,
    lineHeight: 20,
    color: colors.textSecondary,
  },
  messageUnread: {
    fontWeight: '600',
    color: colors.textPrimary,
  },
  date: {
    fontSize: 12,
    color: colors.textPlaceholder,
  },
  unreadDot: {
    width: 8,
    height: 8,
    borderRadius: radius.full,
    backgroundColor: colors.primary,
  },
});
