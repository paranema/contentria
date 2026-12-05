import { formatPublishedDate } from '@/shared/lib/formatDate';
import { colors, radius, spacing } from '@/shared/theme/tokens';
import { Image } from 'expo-image';
import { Pressable, StyleSheet, Text, View } from 'react-native';
import { CoffeeChatSessionItem, CoffeeChatStatus } from '../types';

export function statusLabel(status: CoffeeChatStatus): string {
  switch (status) {
    case 'PENDING':
      return '대기 중';
    case 'ACTIVE':
      return '대화 중';
    case 'COMPLETED':
      return '완료';
    case 'DECLINED':
      return '거절됨';
    case 'CANCELED':
      return '취소됨';
    case 'EXPIRED':
      return '만료됨';
  }
}

export function statusColors(status: CoffeeChatStatus): { bg: string; fg: string } {
  switch (status) {
    case 'ACTIVE':
      return { bg: '#ecfdf5', fg: '#047857' };
    case 'PENDING':
      return { bg: '#fffbeb', fg: '#b45309' };
    case 'DECLINED':
      return { bg: '#fef2f2', fg: '#b91c1c' };
    default:
      return { bg: colors.borderSubtle, fg: colors.textMuted };
  }
}

interface CoffeeChatSessionCardProps {
  session: CoffeeChatSessionItem;
  onPress: () => void;
}

export function CoffeeChatSessionCard({ session, onPress }: CoffeeChatSessionCardProps) {
  const badge = statusColors(session.status);
  const roleLabel = session.viewerRole === 'HOST' ? '받은 신청' : '보낸 신청';
  const preview = session.lastMessagePreview || session.applicationMessage;

  return (
    <Pressable
      onPress={onPress}
      style={({ pressed }) => [
        styles.card,
        session.unread && styles.cardUnread,
        pressed && styles.cardPressed,
      ]}
    >
      <View style={styles.topRow}>
        {session.counterpart.pictureUrl ? (
          <Image
            source={{ uri: session.counterpart.pictureUrl }}
            style={styles.avatarImage}
            contentFit="cover"
          />
        ) : (
          <View style={styles.avatarFallback}>
            <Text style={styles.avatarText}>
              {(session.counterpart.displayName || '?').charAt(0).toUpperCase()}
            </Text>
          </View>
        )}

        <View style={styles.metaCol}>
          <View style={styles.nameRow}>
            <Text style={styles.name} numberOfLines={1}>
              {session.counterpart.displayName}
            </Text>
            <View style={[styles.statusBadge, { backgroundColor: badge.bg }]}>
              <Text style={[styles.statusText, { color: badge.fg }]}>
                {statusLabel(session.status)}
              </Text>
            </View>
          </View>
          <Text style={styles.blogText} numberOfLines={1}>
            {session.blog.title} · {roleLabel}
          </Text>
        </View>

        <View style={styles.rightCol}>
          <Text style={styles.dateText}>{formatPublishedDate(session.lastMessageAt)}</Text>
          {session.unread && <View style={styles.unreadDot} />}
        </View>
      </View>

      <Text style={styles.preview} numberOfLines={2}>
        {preview}
      </Text>
    </Pressable>
  );
}

const styles = StyleSheet.create({
  card: {
    backgroundColor: colors.surface,
    borderRadius: radius.lg,
    borderWidth: 1,
    borderColor: colors.border,
    padding: spacing.lg,
    gap: spacing.sm,
  },
  cardUnread: {
    borderColor: '#c7d2fe',
    backgroundColor: '#f8f9ff',
  },
  cardPressed: {
    opacity: 0.88,
  },
  topRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: spacing.md,
  },
  avatarImage: {
    width: 42,
    height: 42,
    borderRadius: radius.full,
    backgroundColor: colors.borderSubtle,
  },
  avatarFallback: {
    width: 42,
    height: 42,
    borderRadius: radius.full,
    backgroundColor: colors.primarySoft,
    alignItems: 'center',
    justifyContent: 'center',
  },
  avatarText: {
    fontSize: 16,
    fontWeight: '700',
    color: colors.primary,
  },
  metaCol: {
    flex: 1,
    gap: 3,
  },
  nameRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 6,
  },
  name: {
    fontSize: 15,
    fontWeight: '700',
    color: colors.textPrimary,
    flexShrink: 1,
  },
  statusBadge: {
    paddingHorizontal: 8,
    paddingVertical: 2,
    borderRadius: radius.full,
  },
  statusText: {
    fontSize: 11,
    fontWeight: '700',
  },
  blogText: {
    fontSize: 12,
    color: colors.textMuted,
  },
  rightCol: {
    alignItems: 'flex-end',
    gap: 6,
  },
  dateText: {
    fontSize: 11,
    color: colors.textPlaceholder,
  },
  unreadDot: {
    width: 8,
    height: 8,
    borderRadius: radius.full,
    backgroundColor: colors.primary,
  },
  preview: {
    fontSize: 13,
    lineHeight: 19,
    color: colors.textSecondary,
  },
});
