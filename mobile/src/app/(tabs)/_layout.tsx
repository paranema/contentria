import { useCoffeeChatUnreadCount } from '@/features/coffeechat/hooks/useCoffeeChats';
import { useAuth } from '@/features/member/providers/AuthProvider';
import { useUnreadNotificationCount } from '@/features/notification/hooks/useNotifications';
import { colors } from '@/shared/theme/tokens';
import { Ionicons } from '@expo/vector-icons';
import { Tabs } from 'expo-router';
import { useSafeAreaInsets } from 'react-native-safe-area-context';

function formatBadge(count: number | undefined): number | string | undefined {
  if (!count || count <= 0) return undefined;
  return count > 99 ? '99+' : count;
}

export default function TabsLayout() {
  const insets = useSafeAreaInsets();
  const bottomPadding = Math.max(insets.bottom, 8);
  const { isAuthenticated } = useAuth();

  const unreadNotifications = useUnreadNotificationCount(isAuthenticated);
  const unreadCoffeeChats = useCoffeeChatUnreadCount(isAuthenticated);

  return (
    <Tabs
      screenOptions={{
        tabBarActiveTintColor: colors.primary,
        tabBarInactiveTintColor: colors.textPlaceholder,
        tabBarStyle: {
          backgroundColor: colors.surface,
          borderTopColor: colors.border,
          height: 56 + bottomPadding,
          paddingBottom: bottomPadding,
          paddingTop: 6,
        },
        tabBarLabelStyle: {
          fontSize: 11,
          fontWeight: '600',
        },
        headerStyle: {
          backgroundColor: colors.surface,
        },
        headerTitleStyle: {
          fontWeight: '800',
          fontSize: 18,
          color: colors.textPrimary,
        },
        headerShadowVisible: false,
      }}
    >
      <Tabs.Screen
        name="index"
        options={{
          title: 'Contentria',
          tabBarLabel: '홈',
          tabBarIcon: ({ size, focused }) => (
            <Ionicons
              name={focused ? 'home' : 'home-outline'}
              size={size}
              color={focused ? colors.primary : colors.textPlaceholder}
            />
          ),
        }}
      />
      <Tabs.Screen
        name="subscriptions"
        options={{
          title: '구독',
          tabBarLabel: '구독',
          tabBarIcon: ({ size, focused }) => (
            <Ionicons
              name={focused ? 'bookmark' : 'bookmark-outline'}
              size={size}
              color={focused ? colors.primary : colors.textPlaceholder}
            />
          ),
        }}
      />
      <Tabs.Screen
        name="coffeechats"
        options={{
          title: '커피챗',
          tabBarLabel: '커피챗',
          tabBarBadge: formatBadge(unreadCoffeeChats.data),
          tabBarIcon: ({ size, focused }) => (
            <Ionicons
              name={focused ? 'cafe' : 'cafe-outline'}
              size={size}
              color={focused ? colors.primary : colors.textPlaceholder}
            />
          ),
        }}
      />
      <Tabs.Screen
        name="notifications"
        options={{
          title: '알림',
          tabBarLabel: '알림',
          tabBarBadge: formatBadge(unreadNotifications.data),
          tabBarIcon: ({ size, focused }) => (
            <Ionicons
              name={focused ? 'notifications' : 'notifications-outline'}
              size={size}
              color={focused ? colors.primary : colors.textPlaceholder}
            />
          ),
        }}
      />
      <Tabs.Screen
        name="profile"
        options={{
          title: '내 정보',
          tabBarLabel: '내 정보',
          tabBarIcon: ({ size, focused }) => (
            <Ionicons
              name={focused ? 'person' : 'person-outline'}
              size={size}
              color={focused ? colors.primary : colors.textPlaceholder}
            />
          ),
        }}
      />
    </Tabs>
  );
}
