import React, { createContext, useContext, useState, useEffect, useCallback, ReactNode } from 'react';
import { api, setAccessToken, registerLogoutCallback } from '../api/axiosClient';
import { UserSummary, AuthResponse, ApiResponse } from '../types';

interface AuthContextType {
  user: UserSummary | null;
  role: string | null;
  isAuthenticated: boolean;
  isLoading: boolean;
  login: (email: string, password: string) => Promise<UserSummary | null>;
  register: (fullName: string, email: string, phoneNumber: string, password: string) => Promise<UserSummary | null>;
  logout: () => Promise<void>;
  quickLogin: (roleKey: 'admin' | 'analyst' | 'customer1' | 'customer2') => Promise<UserSummary | null>;
  refreshUser: () => Promise<void>;
}

const AuthContext = createContext<AuthContextType | undefined>(undefined);

export const AuthProvider: React.FC<{ children: ReactNode }> = ({ children }) => {
  const [user, setUser] = useState<UserSummary | null>(null);
  const [isLoading, setIsLoading] = useState<boolean>(true);

  const clearSession = useCallback(() => {
    setUser(null);
    setAccessToken(null);
  }, []);

  const refreshUser = useCallback(async () => {
    try {
      const res = await api.get<ApiResponse<UserSummary>>('/auth/me');
      if (res.data?.data) {
        setUser(res.data.data);
      }
    } catch {
      clearSession();
    }
  }, [clearSession]);

  // Silent refresh on initial page mount (PRD Section 9 requirement)
  useEffect(() => {
    registerLogoutCallback(clearSession);

    const performSilentRefresh = async () => {
      try {
        const refreshRes = await api.post<ApiResponse<AuthResponse>>('/auth/refresh');
        if (refreshRes.data?.data) {
          const authData = refreshRes.data.data;
          setAccessToken(authData.accessToken);
          setUser(authData.user);
        }
      } catch {
        // No active refresh session or invalid token - user remains unauthenticated
        clearSession();
      } finally {
        setIsLoading(false);
      }
    };

    performSilentRefresh();
  }, [clearSession]);

  const login = async (email: string, password: string): Promise<UserSummary | null> => {
    const res = await api.post<ApiResponse<AuthResponse>>('/auth/login', { email, password });
    const authData = res.data?.data;
    if (authData?.accessToken && authData?.user) {
      setAccessToken(authData.accessToken);
      setUser(authData.user);
      return authData.user;
    }
    throw new Error('Backend API is unreachable or misconfigured. Verify VITE_API_BASE_URL is set.');
  };

  const register = async (fullName: string, email: string, phoneNumber: string, password: string): Promise<UserSummary | null> => {
    const res = await api.post<ApiResponse<AuthResponse>>('/auth/register', {
      fullName,
      email,
      phoneNumber,
      password,
    });
    const authData = res.data?.data;
    if (authData?.accessToken && authData?.user) {
      setAccessToken(authData.accessToken);
      setUser(authData.user);
      return authData.user;
    }
    throw new Error('Backend API is unreachable or misconfigured. Verify VITE_API_BASE_URL is set.');
  };

  const logout = async () => {
    try {
      await api.post('/auth/logout');
    } catch {
      // Ignore network errors on logout
    } finally {
      clearSession();
    }
  };

  const quickLogin = async (roleKey: 'admin' | 'analyst' | 'customer1' | 'customer2'): Promise<UserSummary | null> => {
    let email = '';
    const password = import.meta.env.VITE_DEMO_SEED_PASSWORD || 'DemoSeedPassword123!';

    switch (roleKey) {
      case 'admin':
        email = 'admin@trustpay.internal';
        break;
      case 'analyst':
        email = 'analyst@trustpay.internal';
        break;
      case 'customer1':
        email = 'john.doe@example.com';
        break;
      case 'customer2':
        email = 'jane.smith@example.com';
        break;
    }

    return await login(email, password);
  };

  return (
    <AuthContext.Provider
      value={{
        user,
        role: user?.role || null,
        isAuthenticated: !!user,
        isLoading,
        login,
        register,
        logout,
        quickLogin,
        refreshUser,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
};

export const useAuth = (): AuthContextType => {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return context;
};
