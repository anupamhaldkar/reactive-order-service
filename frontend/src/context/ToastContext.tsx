import { createContext, useContext, useState, useEffect, ReactNode } from 'react';
import { useAuth } from './AuthContext';

interface Toast {
  id: number;
  message: string;
  type: 'info' | 'success' | 'warning' | 'error';
}

interface ToastContextType {
  showToast: (message: string, type?: Toast['type']) => void;
}

const ToastContext = createContext<ToastContextType | undefined>(undefined);

export function ToastProvider({ children }: { children: ReactNode }) {
  const [toasts, setToasts] = useState<Toast[]>([]);
  const { token, isAuthenticated } = useAuth();

  const showToast = (message: string, type: Toast['type'] = 'info') => {
    const id = Date.now();
    setToasts((prev) => [...prev, { id, message, type }]);
    setTimeout(() => {
      setToasts((prev) => prev.filter((t) => t.id !== id));
    }, 5000);
  };

  useEffect(() => {
    if (!isAuthenticated || !token) return;

    // Connect to SSE for order notifications
    const eventSource = new EventSource(`/api/notifications/orders?access_token=${token}`);

    eventSource.onmessage = (event) => {
      try {
        const data = JSON.parse(event.data);
        if (data.eventType === 'STATUS_CHANGED') {
          showToast(`Order #${data.orderId} status changed to ${data.newStatus}`, 'info');
          // Dispatch custom event for dynamic UI updates
          window.dispatchEvent(new CustomEvent('orderStatusUpdate', { detail: data }));
        } else if (data.eventType === 'ORDER_CREATED') {
          showToast(`Order #${data.orderId} was successfully placed!`, 'success');
        } else if (data.eventType === 'ORDER_CANCELLED') {
          showToast(`Order #${data.orderId} has been cancelled.`, 'warning');
        }
      } catch (e) {
        console.error('Failed to parse SSE message', e);
      }
    };

    eventSource.onerror = () => {
      console.error('SSE connection error');
      eventSource.close();
    };

    return () => {
      eventSource.close();
    };
  }, [isAuthenticated, token]);

  // Listen for session expiration events
  useEffect(() => {
    const handleAuthExpired = (event: any) => {
      showToast(event.detail.message || 'Session expired. Please log in.', 'error');
    };

    window.addEventListener('auth-expired' as any, handleAuthExpired);
    return () => window.removeEventListener('auth-expired' as any, handleAuthExpired);
  }, []);

  return (
    <ToastContext.Provider value={{ showToast }}>
      {children}
      <div className="toast-container">
        {toasts.map((toast) => (
          <div key={toast.id} className={`glass-panel toast ${toast.type}`}>
            {toast.message}
          </div>
        ))}
      </div>
    </ToastContext.Provider>
  );
}

export function useToast() {
  const context = useContext(ToastContext);
  if (context === undefined) {
    throw new Error('useToast must be used within a ToastProvider');
  }
  return context;
}
