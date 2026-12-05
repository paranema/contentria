import { LoginPrompt } from '@/features/member/components/LoginPrompt';
import { useAuth } from '@/features/member/providers/AuthProvider';
import { colors, radius, spacing } from '@/shared/theme/tokens';
import { LoadingView } from '@/shared/ui/StateViews';
import { Ionicons } from '@expo/vector-icons';
import { Image } from 'expo-image';
import { useRouter } from 'expo-router';
import { Alert, Pressable, ScrollView, StyleSheet, Text, View } from 'react-native';

export default function ProfileScreen() {
  const router = useRouter();
  const { user, isAuthenticated, isInitializing, logout } = useAuth();

  if (isInitializing) {
    return <LoadingView message="계정 정보를 불러오는 중..." />;
  }

  if (!isAuthenticated || !user) {
    return (
      <LoginPrompt
        icon="person-outline"
        title="로그인하고 Contentria를 이용해보세요"
        description="구독, 좋아요, 댓글과 내 프로필 정보를 확인할 수 있습니다."
        onPressLogin={() => router.push('/auth/login')}
        onPressSignUp={() => router.push('/auth/signup')}
      />
    );
  }

  const handleLogout = () => {
    Alert.alert('로그아웃', '현재 기기에서 로그아웃할까요?', [
      { text: '취소', style: 'cancel' },
      {
        text: '로그아웃',
        style: 'destructive',
        onPress: () => {
          void logout();
        },
      },
    ]);
  };

  return (
    <ScrollView contentContainerStyle={styles.container}>
      <View style={styles.profileCard}>
        {user.pictureUrl ? (
          <Image source={{ uri: user.pictureUrl }} style={styles.avatarImage} contentFit="cover" />
        ) : (
          <View style={styles.avatarFallback}>
            <Text style={styles.avatarText}>
              {(user.displayName || user.email).charAt(0).toUpperCase()}
            </Text>
          </View>
        )}
        <View style={styles.profileMeta}>
          <Text style={styles.displayName}>{user.displayName}</Text>
          <Text style={styles.email}>{user.email}</Text>
        </View>
      </View>

      <View style={styles.menuCard}>
        <Pressable
          onPress={() => router.push('/(tabs)/subscriptions')}
          style={({ pressed }) => [styles.menuItem, pressed && styles.menuItemPressed]}
        >
          <View style={styles.menuLeft}>
            <Ionicons name="bookmark-outline" size={18} color={colors.textSecondary} />
            <Text style={styles.menuLabel}>구독 중인 블로그</Text>
          </View>
          <Ionicons name="chevron-forward" size={18} color={colors.textPlaceholder} />
        </Pressable>

        <View style={styles.divider} />

        <Pressable
          onPress={handleLogout}
          style={({ pressed }) => [styles.menuItem, pressed && styles.menuItemPressed]}
        >
          <View style={styles.menuLeft}>
            <Ionicons name="log-out-outline" size={18} color={colors.danger} />
            <Text style={[styles.menuLabel, styles.dangerLabel]}>로그아웃</Text>
          </View>
        </Pressable>
      </View>
    </ScrollView>
  );
}

const styles = StyleSheet.create({
  container: {
    padding: spacing.lg,
    gap: spacing.lg,
    backgroundColor: colors.background,
    flexGrow: 1,
  },
  profileCard: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: spacing.md,
    backgroundColor: colors.surface,
    borderRadius: radius.lg,
    borderWidth: 1,
    borderColor: colors.border,
    padding: spacing.lg,
  },
  avatarImage: {
    width: 56,
    height: 56,
    borderRadius: radius.full,
    backgroundColor: colors.borderSubtle,
  },
  avatarFallback: {
    width: 56,
    height: 56,
    borderRadius: radius.full,
    backgroundColor: colors.primarySoft,
    alignItems: 'center',
    justifyContent: 'center',
  },
  avatarText: {
    fontSize: 22,
    fontWeight: '700',
    color: colors.primary,
  },
  profileMeta: {
    flex: 1,
    gap: 4,
  },
  displayName: {
    fontSize: 18,
    fontWeight: '700',
    color: colors.textPrimary,
  },
  email: {
    fontSize: 13,
    color: colors.textMuted,
  },
  menuCard: {
    backgroundColor: colors.surface,
    borderRadius: radius.lg,
    borderWidth: 1,
    borderColor: colors.border,
    overflow: 'hidden',
  },
  menuItem: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingHorizontal: spacing.lg,
    paddingVertical: 15,
  },
  menuItemPressed: {
    backgroundColor: '#fafafa',
  },
  menuLeft: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: spacing.md,
  },
  menuLabel: {
    fontSize: 15,
    fontWeight: '600',
    color: colors.textPrimary,
  },
  dangerLabel: {
    color: colors.danger,
  },
  divider: {
    height: 1,
    backgroundColor: colors.borderSubtle,
    marginHorizontal: spacing.lg,
  },
});
