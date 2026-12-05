import { formatDuration, formatPublishedDate } from '@/shared/lib/formatDate';
import { colors, radius, spacing } from '@/shared/theme/tokens';
import { Ionicons } from '@expo/vector-icons';
import { Image } from 'expo-image';
import { Pressable, StyleSheet, Text, View } from 'react-native';
import { PostListItem } from '../types';

export interface PostCardCounts {
  likes: number;
  comments: number;
}

export interface PostCardMedia {
  thumbnailUrl: string | null;
  hasVideo: boolean;
  videoDurationMs: number | null;
}

interface PostCardProps {
  post: PostListItem;
  categoryName?: string;
  showBlogSlug?: boolean;
  counts?: PostCardCounts;
  media?: PostCardMedia;
  onPressPost: () => void;
  onPressBlog?: () => void;
}

export function PostCard({
  post,
  categoryName,
  showBlogSlug = false,
  counts,
  media,
  onPressPost,
  onPressBlog,
}: PostCardProps) {
  const durationLabel = media?.hasVideo ? formatDuration(media.videoDurationMs) : null;
  const dateLabel = formatPublishedDate(post.publishedAt ?? post.updatedAt);

  return (
    <Pressable
      onPress={onPressPost}
      style={({ pressed }) => [styles.card, pressed && styles.cardPressed]}
    >
      <View style={styles.metaRow}>
        {showBlogSlug && (
          <Pressable
            onPress={(e) => {
              e.stopPropagation();
              onPressBlog?.();
            }}
            hitSlop={6}
            style={styles.blogChip}
          >
            <Text style={styles.blogChipText}>@{post.blogSlug}</Text>
          </Pressable>
        )}
        {categoryName && (
          <View style={styles.categoryChip}>
            <Text style={styles.categoryChipText} numberOfLines={1}>
              {categoryName}
            </Text>
          </View>
        )}
        {dateLabel ? <Text style={styles.dateText}>{dateLabel}</Text> : null}
      </View>

      <View style={styles.bodyRow}>
        <View style={styles.textCol}>
          <Text style={styles.title} numberOfLines={2}>
            {post.title}
          </Text>
          {post.summary ? (
            <Text style={styles.summary} numberOfLines={2}>
              {post.summary}
            </Text>
          ) : null}
        </View>

        {media?.thumbnailUrl && (
          <View style={styles.thumbWrap}>
            <Image
              source={{ uri: media.thumbnailUrl }}
              style={styles.thumb}
              contentFit="cover"
              transition={150}
            />
            {media.hasVideo && (
              <View style={styles.videoBadge}>
                <Ionicons name="play" size={10} color="#ffffff" />
                {durationLabel && <Text style={styles.videoBadgeText}>{durationLabel}</Text>}
              </View>
            )}
          </View>
        )}
      </View>

      <View style={styles.footerRow}>
        <View style={styles.statGroup}>
          <View style={styles.statItem}>
            <Ionicons name="heart-outline" size={14} color={colors.textMuted} />
            <Text style={styles.statText}>{counts?.likes ?? 0}</Text>
          </View>
          <View style={styles.statItem}>
            <Ionicons name="chatbubble-outline" size={13} color={colors.textMuted} />
            <Text style={styles.statText}>{counts?.comments ?? 0}</Text>
          </View>
        </View>
        <Text style={styles.readMore}>글 읽기 →</Text>
      </View>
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
  cardPressed: {
    backgroundColor: '#fafafa',
  },
  metaRow: {
    flexDirection: 'row',
    alignItems: 'center',
    flexWrap: 'wrap',
    gap: 6,
  },
  blogChip: {
    backgroundColor: colors.borderSubtle,
    paddingHorizontal: 8,
    paddingVertical: 3,
    borderRadius: radius.full,
  },
  blogChipText: {
    fontSize: 11,
    fontWeight: '600',
    color: colors.textSecondary,
  },
  categoryChip: {
    backgroundColor: colors.primarySoft,
    paddingHorizontal: 8,
    paddingVertical: 3,
    borderRadius: radius.full,
    maxWidth: 160,
  },
  categoryChipText: {
    fontSize: 11,
    fontWeight: '600',
    color: colors.primaryText,
  },
  dateText: {
    fontSize: 11,
    color: colors.textPlaceholder,
  },
  bodyRow: {
    flexDirection: 'row',
    gap: spacing.md,
    alignItems: 'flex-start',
  },
  textCol: {
    flex: 1,
    gap: 4,
  },
  title: {
    fontSize: 16,
    fontWeight: '700',
    lineHeight: 22,
    color: colors.textPrimary,
  },
  summary: {
    fontSize: 13,
    lineHeight: 19,
    color: colors.textMuted,
  },
  thumbWrap: {
    width: 96,
    height: 68,
    borderRadius: radius.md,
    overflow: 'hidden',
    backgroundColor: colors.borderSubtle,
    position: 'relative',
  },
  thumb: {
    width: '100%',
    height: '100%',
  },
  videoBadge: {
    position: 'absolute',
    right: 5,
    bottom: 5,
    flexDirection: 'row',
    alignItems: 'center',
    gap: 3,
    backgroundColor: 'rgba(17, 24, 39, 0.78)',
    paddingHorizontal: 5,
    paddingVertical: 2,
    borderRadius: 6,
  },
  videoBadgeText: {
    fontSize: 10,
    fontWeight: '600',
    color: '#ffffff',
  },
  footerRow: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingTop: spacing.sm,
    borderTopWidth: 1,
    borderTopColor: colors.borderSubtle,
  },
  statGroup: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: spacing.md,
  },
  statItem: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 4,
  },
  statText: {
    fontSize: 12,
    color: colors.textMuted,
  },
  readMore: {
    fontSize: 12,
    fontWeight: '600',
    color: colors.textMuted,
  },
});
