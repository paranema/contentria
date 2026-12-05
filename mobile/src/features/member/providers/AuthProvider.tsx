import { onSessionExpired } from '@/shared/api/client';
import { clearTokens, getTokens, saveTokens } from '@/shared/api/tokenStore';
import { API_BASE_URL } from '@/shared/config/env';
import { useQueryClient } from '@tanstack/react-query';
import Constants, { ExecutionEnvironment } from 'expo-constants';
import * as Linking from 'expo-linking';
import * as WebBrowser from 'expo-web-browser';
import {
  createContext,
  PropsWithChildren,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useState,
} from 'react';
import {
  fetchMyProfile,
  mobileCompleteSignUp,
  mobileExchangeSocialCode,
  mobileLogin,
  mobileLogout,
  renameMyProfile,
} from '../api/memberApi';
import { MobileSession, MyProfile } from '../types';

WebBrowser.maybeCompleteAuthSession();

function buildGoogleRedirectUri(): string {
  const hostUri = Constants.expoConfig?.hostUri;
  const isExpoGo =
    Constants.executionEnvironment === ExecutionEnvironment.StoreClient ||
    Boolean(Constants.expoGoConfig);
  if (isExpoGo && hostUri) {
    return `exp://${hostUri}/--/auth/callback`;
  }
  return Linking.createURL('auth/callback');
}

function socialErrorMessage(code: string): string {
  switch (code) {
    case 'SOCIAL_EMAIL_MISSING':
      return 'Google 계정에서 이메일 정보를 확인할 수 없습니다.';
    case 'SOCIAL_EMAIL_NOT_VERIFIED':
      return '이메일 인증이 완료된 Google 계정만 로그인할 수 있습니다.';
    case 'ACCOUNT_NOT_ACTIVE':
      return '현재 이용할 수 없는 계정 상태입니다.';
    default:
      return 'Google 로그인에 실패했습니다. 잠시 후 다시 시도해주세요.';
  }
}

interface AuthContextValue {
  user: MyProfile | null;
  isAuthenticated: boolean;
  isInitializing: boolean;
  login: (email: string, password: string) => Promise<void>;
  loginWithGoogle: () => Promise<boolean>;
  completeSignUp: (attemptId: string, code: string, password: string) => Promise<void>;
  logout: () => Promise<void>;
  refreshProfile: () => Promise<void>;
  renameProfile: (displayName: string) => Promise<void>;
}

const AuthContext = createContext<AuthContextValue | null>(null);

export function AuthProvider({ children }: PropsWithChildren) {
  const queryClient = useQueryClient();
  const [user, setUser] = useState<MyProfile | null>(null);
  const [isInitializing, setIsInitializing] = useState(true);

  const applySession = useCallback(
    async (session: MobileSession) => {
      await saveTokens({
        accessToken: session.accessToken,
        refreshToken: session.refreshToken,
        accessTokenExpiresAt: session.accessTokenExpiresAt,
        refreshTokenExpiresAt: session.refreshTokenExpiresAt,
      });
      const profile = await fetchMyProfile();
      setUser(profile);
      void queryClient.invalidateQueries();
    },
    [queryClient]
  );

  useEffect(() => {
    let active = true;

    async function restore() {
      try {
        const tokens = await getTokens();
        if (!tokens) return;
        const profile = await fetchMyProfile();
        if (active) {
          setUser(profile);
        }
      } catch {
        await clearTokens();
        if (active) {
          setUser(null);
        }
      } finally {
        if (active) {
          setIsInitializing(false);
        }
      }
    }

    void restore();

    const unsubscribe = onSessionExpired(() => {
      setUser(null);
      void queryClient.invalidateQueries();
    });

    return () => {
      active = false;
      unsubscribe();
    };
  }, [queryClient]);

  const login = useCallback(
    async (email: string, password: string) => {
      const session = await mobileLogin(email.trim(), password);
      await applySession(session);
    },
    [applySession]
  );

  const loginWithGoogle = useCallback(async (): Promise<boolean> => {
    const redirectUri = buildGoogleRedirectUri();
    const authUrl = `${API_BASE_URL}/api/oauth2/authorization/google?redirect_uri=${encodeURIComponent(redirectUri)}`;
    const result = await WebBrowser.openAuthSessionAsync(authUrl, redirectUri);

    if (result.type !== 'success' || !result.url) {
      return false;
    }

    const parsed = Linking.parse(result.url);
    const errorParam = parsed.queryParams?.error;
    if (typeof errorParam === 'string' && errorParam.length > 0) {
      throw new Error(socialErrorMessage(errorParam));
    }

    const codeParam = parsed.queryParams?.code;
    if (typeof codeParam !== 'string' || codeParam.length === 0) {
      throw new Error('Google 로그인 응답에 인증 코드가 없습니다.');
    }

    const session = await mobileExchangeSocialCode(codeParam);
    await applySession(session);
    return true;
  }, [applySession]);

  const completeSignUp = useCallback(
    async (attemptId: string, code: string, password: string) => {
      const session = await mobileCompleteSignUp(attemptId, code.trim(), password);
      await applySession(session);
    },
    [applySession]
  );

  const logout = useCallback(async () => {
    const tokens = await getTokens();
    try {
      await mobileLogout(tokens?.refreshToken);
    } catch {
      // 서버 로그아웃 실패 시에도 로컬 토큰은 정리합니다.
    } finally {
      await clearTokens();
      setUser(null);
      void queryClient.invalidateQueries();
    }
  }, [queryClient]);

  const refreshProfile = useCallback(async () => {
    const profile = await fetchMyProfile();
    setUser(profile);
  }, []);

  const renameProfile = useCallback(
    async (displayName: string) => {
      const updated = await renameMyProfile(displayName.trim());
      setUser(updated);
      void queryClient.invalidateQueries({ queryKey: ['member', 'publicProfiles'] });
    },
    [queryClient]
  );

  const value = useMemo<AuthContextValue>(
    () => ({
      user,
      isAuthenticated: Boolean(user),
      isInitializing,
      login,
      loginWithGoogle,
      completeSignUp,
      logout,
      refreshProfile,
      renameProfile,
    }),
    [user, isInitializing, login, loginWithGoogle, completeSignUp, logout, refreshProfile, renameProfile]
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error('useAuth must be used within AuthProvider');
  }
  return ctx;
}
