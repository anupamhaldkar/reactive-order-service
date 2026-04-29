import { useEffect, useRef } from 'react';

interface OrderEvent {
  eventType: string;
  orderId: number;
  userId: number;
  oldStatus?: string;
  newStatus: string;
  message: string;
  timestamp: string;
}

export function useOrderNotifications(token: string | null, isAdmin: boolean = false) {
  const eventSourceRef = useRef<EventSource | null>(null);

  useEffect(() => {
    if (!token) return;

    // Close existing connection
    if (eventSourceRef.current) {
      eventSourceRef.current.close();
    }

    // Create new SSE connection
    const eventSource = new EventSource('/api/notifications/orders', {
      withCredentials: true,
    });

    eventSourceRef.current = eventSource;

    eventSource.onmessage = (event) => {
      try {
        const data: OrderEvent = JSON.parse(event.data);

        // Dispatch custom event for components to listen to
        window.dispatchEvent(new CustomEvent('orderStatusUpdate', {
          detail: {
            orderId: data.orderId,
            newStatus: data.newStatus,
            oldStatus: data.oldStatus,
            eventType: data.eventType,
          },
        }));
      } catch (error) {
        console.error('Failed to parse SSE event:', error);
      }
    };

    eventSource.onerror = (error) => {
      console.error('SSE connection error:', error);
      // EventSource will automatically try to reconnect
    };

    return () => {
      eventSource.close();
      eventSourceRef.current = null;
    };
  }, [token, isAdmin]);

  return eventSourceRef.current;
}
