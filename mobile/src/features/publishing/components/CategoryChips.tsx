import { colors, radius, spacing } from '@/shared/theme/tokens';
import { Pressable, ScrollView, StyleSheet, Text } from 'react-native';
import { CategoryView } from '../types';

interface CategoryChipsProps {
  categories: CategoryView[];
  selectedSlug: string | null;
  onSelect: (slug: string | null) => void;
}

export function CategoryChips({ categories, selectedSlug, onSelect }: CategoryChipsProps) {
  if (categories.length === 0) return null;

  return (
    <ScrollView
      horizontal
      showsHorizontalScrollIndicator={false}
      contentContainerStyle={styles.container}
    >
      <Pressable
        onPress={() => onSelect(null)}
        style={[styles.chip, selectedSlug === null && styles.chipActive]}
      >
        <Text style={[styles.chipText, selectedSlug === null && styles.chipTextActive]}>전체</Text>
      </Pressable>
      {categories.map((cat) => {
        const active = selectedSlug === cat.slug;
        return (
          <Pressable
            key={cat.id}
            onPress={() => onSelect(cat.slug)}
            style={[styles.chip, active && styles.chipActive]}
          >
            <Text style={[styles.chipText, active && styles.chipTextActive]}>{cat.name}</Text>
          </Pressable>
        );
      })}
    </ScrollView>
  );
}

const styles = StyleSheet.create({
  container: {
    paddingVertical: spacing.xs,
    gap: spacing.sm,
  },
  chip: {
    paddingHorizontal: 14,
    paddingVertical: 7,
    borderRadius: radius.full,
    backgroundColor: colors.surface,
    borderWidth: 1,
    borderColor: colors.border,
  },
  chipActive: {
    backgroundColor: colors.primary,
    borderColor: colors.primary,
  },
  chipText: {
    fontSize: 12,
    fontWeight: '600',
    color: colors.textSecondary,
  },
  chipTextActive: {
    color: colors.surface,
  },
});
