import { onSessionExpired } from '@/shared/api/client';
import { clearTokens, getTokens, saveTokens } from '@/shared/api/tokenStore';
import { useQueryClient } from '@tanstack/react-query';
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
  mobileLogin,
  mobileLogout,
} from '../api/memberApi';
import { MobileSession, MyProfile } from '../types';

interface AuthContextValue {
  user: MyProfile | null;
  isAuthenticated: boolean;
  isInitializing: boolean;
  login: (email: string, password: string) => Promise<void>;
  completeSignUp: (attemptId: string, code: string, password: string) => Promise<void>;
  logout: () => Promise<void>;
  refreshProfile: () => Promise<void>;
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

  const value = useMemo<AuthContextValue>(
    () => ({
      user,
      isAuthenticated: Boolean(user),
      isInitializing,
      login,
      completeSignUp,
      logout,
      refreshProfile,
    }),
    [user, isInitializing, login, completeSignUp, logout, refreshProfile]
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
