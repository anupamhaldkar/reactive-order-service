import { createContext, useContext, useState, useEffect, ReactNode } from 'react';

interface AuthContextType {
  token: string | null;
  username: string | null;
  role: string | null;
  login: (token: string, username: string, role: string) => void;
  logout: () => void;
  isAuthenticated: boolean;
  isAdmin: boolean;
}

const AuthContext = createContext<AuthContextType | undefined>(undefined);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [token, setToken] = useState<string | null>(localStorage.getItem('token'));
  const [username, setUsername] = useState<string | null>(localStorage.getItem('username'));
  const [role, setRole] = useState<string | null>(localStorage.getItem('role'));

  useEffect(() => {
    if (token) {
      localStorage.setItem('token', token);
      localStorage.setItem('username', username || '');
      localStorage.setItem('role', role || '');
    } else {
      localStorage.removeItem('token');
      localStorage.removeItem('username');
      localStorage.removeItem('role');
    }
  }, [token, username, role]);

  const login = (newToken: string, newUsername: string, newRole: string) => {
    setToken(newToken);
    setUsername(newUsername);
    setRole(newRole);
  };

  const logout = () => {
    setToken(null);
    setUsername(null);
    setRole(null);
    localStorage.removeItem('token');
    localStorage.removeItem('username');
    localStorage.removeItem('role');
  };

  // Global fetch interceptor to handle token expiration (401 Unauthorized)
  useEffect(() => {
    const { fetch: originalFetch } = window;
    
    window.fetch = async (...args) => {
      const response = await originalFetch(...args);
      
      const url = typeof args[0] === 'string' ? args[0] : (args[0] as Request).url;
      const isAuthRequest = url.includes('/api/auth/');

      if (response.status === 401 && !isAuthRequest) {
        // If we get a 401, the token is likely expired or invalid
        // We only trigger auto-logout if we were actually logged in
        if (localStorage.getItem('token')) {
          logout();
          window.dispatchEvent(new CustomEvent('auth-expired', { 
            detail: { message: 'Your session has expired. Please log in again.' } 
          }));
        }
      }
      
      return response;
    };

    return () => {
      window.fetch = originalFetch;
    };
  }, []);

  return (
    <AuthContext.Provider value={{
      token,
      username,
      role,
      login,
      logout,
      isAuthenticated: !!token,
      isAdmin: role === 'ADMIN'
    }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (context === undefined) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return context;
}
