import { createContext, useContext, useEffect, useState } from 'react';
import { tokenStorage } from '../services/apiClient';
import { authService, userService } from '../services/domainServices';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => tokenStorage.getUser());
  const [initializing, setInitializing] = useState(() => Boolean(tokenStorage.getAccessToken()));

  useEffect(() => {
    let active = true;
    const syncSession = async () => {
      if (!tokenStorage.getAccessToken()) {
        setInitializing(false);
        return;
      }
      try {
        const me = await userService.getMe();
        if (active) setUser(me);
      } catch {
        if (active) {
          tokenStorage.clear();
          setUser(null);
        }
      } finally {
        if (active) setInitializing(false);
      }
    };

    syncSession();

    const onExpired = () => {
      setUser(null);
    };
    window.addEventListener('blanket-run:session-expired', onExpired);
    return () => {
      active = false;
      window.removeEventListener('blanket-run:session-expired', onExpired);
    };
  }, []);

  const login = async (email, password) => {
    const data = await authService.login({ email, password });
    tokenStorage.setSession(data);
    setUser(data.user);
    return data.user;
  };

  const register = async (payload) => {
    const data = await authService.register(payload);
    tokenStorage.setSession(data);
    setUser(data.user);
    return data.user;
  };

  const logout = async () => {
    const refreshToken = tokenStorage.getRefreshToken();
    try {
      if (refreshToken) {
        await authService.logout(refreshToken);
      }
    } catch {
      // Ignore logout network errors; clear local session regardless
    } finally {
      tokenStorage.clear();
      setUser(null);
    }
  };

  return (
    <AuthContext.Provider
      value={{
        user,
        initializing,
        isAuthenticated: Boolean(user),
        login,
        register,
        logout,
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
