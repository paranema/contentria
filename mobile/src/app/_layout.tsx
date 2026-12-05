import { AuthProvider, useAuth } from '@/features/member/providers/AuthProvider';
import { registerPushToken } from '@/features/notification/api/notificationApi';
import {
  acquireExpoPushToken,
  subscribeToNotificationResponses,
} from '@/features/notification/lib/pushNotifications';
import { QueryProvider } from '@/shared/providers/QueryProvider';
import { colors } from '@/shared/theme/tokens';
import { Stack, useRouter } from 'expo-router';
import { StatusBar } from 'expo-status-bar';
import { useEffect } from 'react';
import { SafeAreaProvider } from 'react-native-safe-area-context';

function PushNotificationBridge() {
  const router = useRouter();
  const { isAuthenticated } = useAuth();

  useEffect(() => {
    if (!isAuthenticated) return;
    let cancelled = false;

    async function syncToken() {
      const result = await acquireExpoPushToken();
      if (!result || cancelled) return;
      try {
        await registerPushToken(result.token, result.platform);
      } catch {
        // 푸시 토큰 등록 실패가 앱 이용을 방해하지 않도록 무시합니다.
      }
    }

    void syncToken();
    return () => {
      cancelled = true;
    };
  }, [isAuthenticated]);

  useEffect(() => {
    return subscribeToNotificationResponses((target) => {
      if (target.coffeeChatId) {
        router.push({
          pathname: '/coffeechats/[sessionId]',
          params: { sessionId: target.coffeeChatId },
        });
        return;
      }
      router.push('/(tabs)/notifications');
    });
  }, [router]);

  return null;
}

export default function RootLayout() {
  return (
    <SafeAreaProvider>
      <QueryProvider>
        <AuthProvider>
          <PushNotificationBridge />
          <StatusBar style="dark" />
          <Stack
            screenOptions={{
              headerStyle: { backgroundColor: colors.surface },
              headerTintColor: colors.textPrimary,
              headerTitleStyle: { fontWeight: '700', fontSize: 16 },
              headerShadowVisible: false,
              contentStyle: { backgroundColor: colors.background },
            }}
          >
            <Stack.Screen name="(tabs)" options={{ headerShown: false }} />
            <Stack.Screen name="blogs/[blogSlug]/index" options={{ title: '블로그' }} />
            <Stack.Screen name="blogs/[blogSlug]/[postSlug]" options={{ title: '게시글' }} />
            <Stack.Screen name="coffeechats/[sessionId]" options={{ title: '커피챗' }} />
            <Stack.Screen name="auth/login" options={{ title: '로그인' }} />
            <Stack.Screen name="auth/signup" options={{ title: '회원가입' }} />
          </Stack>
        </AuthProvider>
      </QueryProvider>
    </SafeAreaProvider>
  );
}
