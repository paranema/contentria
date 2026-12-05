import * as SecureStore from 'expo-secure-store';
import { Platform } from 'react-native';

export interface StoredTokens {
  accessToken: string;
  refreshToken: string;
  accessTokenExpiresAt: string;
  refreshTokenExpiresAt: string;
}

const STORAGE_KEY = 'contentria.auth.tokens';

let cachedTokens: StoredTokens | null | undefined;

export async function getTokens(): Promise<StoredTokens | null> {
  if (cachedTokens !== undefined) {
    return cachedTokens;
  }
  if (Platform.OS === 'web') {
    cachedTokens = null;
    return null;
  }
  try {
    const raw = await SecureStore.getItemAsync(STORAGE_KEY);
    if (!raw) {
      cachedTokens = null;
      return null;
    }
    const parsed = JSON.parse(raw) as Partial<StoredTokens>;
    if (!parsed.accessToken || !parsed.refreshToken) {
      cachedTokens = null;
      return null;
    }
    cachedTokens = {
      accessToken: parsed.accessToken,
      refreshToken: parsed.refreshToken,
      accessTokenExpiresAt: parsed.accessTokenExpiresAt ?? '',
      refreshTokenExpiresAt: parsed.refreshTokenExpiresAt ?? '',
    };
    return cachedTokens;
  } catch {
    cachedTokens = null;
    return null;
  }
}

export async function saveTokens(tokens: StoredTokens): Promise<void> {
  cachedTokens = tokens;
  if (Platform.OS === 'web') return;
  await SecureStore.setItemAsync(STORAGE_KEY, JSON.stringify(tokens));
}

export async function clearTokens(): Promise<void> {
  cachedTokens = null;
  if (Platform.OS === 'web') return;
  await SecureStore.deleteItemAsync(STORAGE_KEY);
}
