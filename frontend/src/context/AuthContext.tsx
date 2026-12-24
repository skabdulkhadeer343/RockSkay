import { createContext, useCallback, useContext, useEffect, useState, type ReactNode } from 'react';
import { useQueryClient } from '@tanstack/react-query';
import { authApi } from '../api/auth';
import { getStoredSession, onSessionExpired, setStoredSession, type StoredSession } from '../lib/apiClient';
import { hasRole } from '../lib/utils';
import type { AuthResponse, UserDto } from '../types/api';

interface AuthContextValue {
  session: StoredSession | null;
  user: UserDto | null;
  isAuthenticated: boolean;
  isRecruiter: boolean;
  setAuth: (auth: AuthResponse) => void;
  logout: () => Promise<void>;
  clearSession: () => void;
}

const AuthContext = createContext<AuthContextValue | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [session, setSession] = useState<StoredSession | null>(() => getStoredSession());
  const queryClient = useQueryClient();

  const clearSession = useCallback(() => {
    setStoredSession(null);
    setSession(null);
    queryClient.clear();
  }, [queryClient]);

  useEffect(() => {
    onSessionExpired(clearSession);
    return () => onSessionExpired(null);
  }, [clearSession]);

  const setAuth = useCallback((auth: AuthResponse) => {
    const next: StoredSession = {
      accessToken: auth.accessToken,
      refreshToken: auth.refreshToken,
      user: auth.user,
      expiresAt: auth.expiresAt,
    };
    setStoredSession(next);
    setSession(next);
  }, []);

  const logout = useCallback(async () => {
    const refreshToken = getStoredSession()?.refreshToken;
    try {
      if (refreshToken) {
        await authApi.logout(refreshToken);
      }
    } catch {
      // Clear local session regardless of server revoke status
    } finally {
      clearSession();
    }
  }, [clearSession]);

  return (
    <AuthContext.Provider
      value={{
        session,
        user: session?.user ?? null,
        isAuthenticated: Boolean(session?.accessToken),
        isRecruiter: hasRole(session?.user?.roles, 'ROLE_RECRUITER') || hasRole(session?.user?.roles, 'ROLE_ADMIN'),
        setAuth,
        logout,
        clearSession,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used inside AuthProvider');
  return ctx;
}
