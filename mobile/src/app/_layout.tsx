import { AuthProvider } from '@/features/member/providers/AuthProvider';
import { QueryProvider } from '@/shared/providers/QueryProvider';
import { colors } from '@/shared/theme/tokens';
import { Stack } from 'expo-router';
import { StatusBar } from 'expo-status-bar';
import { SafeAreaProvider } from 'react-native-safe-area-context';

export default function RootLayout() {
  return (
    <SafeAreaProvider>
      <QueryProvider>
        <AuthProvider>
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
