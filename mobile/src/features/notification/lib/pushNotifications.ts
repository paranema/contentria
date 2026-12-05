import Constants from 'expo-constants';
import * as Device from 'expo-device';
import * as Notifications from 'expo-notifications';
import { Platform } from 'react-native';
import { PushPlatform } from '../types';

Notifications.setNotificationHandler({
  handleNotification: async () => ({
    shouldPlaySound: true,
    shouldSetBadge: true,
    shouldShowBanner: true,
    shouldShowList: true,
  }),
});

export interface PushTokenResult {
  token: string;
  platform: PushPlatform;
}

export interface PushNotificationTarget {
  kind?: string;
  coffeeChatId?: string;
  postId?: string;
}

export async function acquireExpoPushToken(): Promise<PushTokenResult | null> {
  if (Platform.OS === 'web' || !Device.isDevice) {
    return null;
  }

  try {
    if (Platform.OS === 'android') {
      await Notifications.setNotificationChannelAsync('default', {
        name: '기본 알림',
        importance: Notifications.AndroidImportance.MAX,
        vibrationPattern: [0, 250, 250, 250],
      });
    }

    const existing = await Notifications.getPermissionsAsync();
    let status = existing.status;
    if (status !== 'granted') {
      const requested = await Notifications.requestPermissionsAsync();
      status = requested.status;
    }
    if (status !== 'granted') {
      return null;
    }

    const extra = Constants.expoConfig?.extra as { eas?: { projectId?: string } } | undefined;
    const projectId =
      extra?.eas?.projectId ??
      Constants.easConfig?.projectId ??
      process.env.EXPO_PUBLIC_EAS_PROJECT_ID;

    const tokenResponse = await Notifications.getExpoPushTokenAsync(
      projectId ? { projectId } : undefined
    );

    const platform: PushPlatform = Platform.OS === 'ios' ? 'IOS' : 'ANDROID';
    return { token: tokenResponse.data, platform };
  } catch {
    return null;
  }
}

export function subscribeToNotificationResponses(
  onSelect: (target: PushNotificationTarget) => void
): () => void {
  const subscription = Notifications.addNotificationResponseReceivedListener((response) => {
    const raw = response.notification.request.content.data as Record<string, unknown> | undefined;
    if (!raw) {
      onSelect({});
      return;
    }
    onSelect({
      kind: typeof raw.kind === 'string' ? raw.kind : undefined,
      coffeeChatId: typeof raw.coffeeChatId === 'string' ? raw.coffeeChatId : undefined,
      postId: typeof raw.postId === 'string' ? raw.postId : undefined,
    });
  });

  return () => {
    subscription.remove();
  };
}
