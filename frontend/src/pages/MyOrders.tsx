import { useState, useEffect } from 'react';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { Package, Clock, CheckCircle, XCircle } from 'lucide-react';
import Loader from '../components/Loader';
import { useOrderNotifications } from '../hooks/useOrderNotifications';

export default function MyOrders() {
  const [orders, setOrders] = useState<any[]>([]);
  const [loading, setLoading] = useState(true);
  const [orderDetails, setOrderDetails] = useState<any | null>(null);
  const [page, setPage] = useState(1);
  const [pageSize] = useState(10);
  const [totalOrders, setTotalOrders] = useState(0);
  const { token } = useAuth();
  const { showToast } = useToast();

  // Connect to SSE for real-time updates
  useOrderNotifications(token, false);

  useEffect(() => {
    fetchOrders();

    // Listen for real-time status updates
    const handleStatusUpdate = (e: any) => {
      const { orderId, newStatus } = e.detail;
      setOrders(prevOrders => 
        prevOrders.map(order => 
          order.id === orderId ? { ...order, status: newStatus } : order
        )
      );
    };

    window.addEventListener('orderStatusUpdate', handleStatusUpdate);
    return () => window.removeEventListener('orderStatusUpdate', handleStatusUpdate);
  }, []);

  const fetchOrders = async () => {
    setLoading(true);
    try {
      const response = await fetch(`/api/orders/my-orders?page=${page}&size=${pageSize}`, {
        headers: { 'Authorization': `Bearer ${token}` }
      });
      const data = await response.json();
      if (response.ok && data.success) {
        setOrders(data.data.orders || data.data);
        setTotalOrders(data.data.total || data.data.length || 0);
      }
    } catch (err) {
      console.error('Failed to load orders:', err);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchOrders();
  }, [page]);

  const cancelOrder = async (orderId: number) => {
    try {
      const response = await fetch(`/api/orders/${orderId}/cancel`, {
        method: 'PATCH',
        headers: { 'Authorization': `Bearer ${token}` }
      });
      const data = await response.json();
      if (response.ok && data.success) {
        showToast('Order cancelled successfully', 'success');
        fetchOrders();
      } else {
        showToast(data.message || 'Failed to cancel order', 'error');
      }
    } catch (err) {
      showToast('Network error while cancelling order', 'error');
    }
  };

  const fetchOrderDetails = async (orderId: number) => {
    if (orderDetails && orderDetails.id === orderId) {
      setOrderDetails(null);
      return;
    }
    try {
      const response = await fetch(`/api/orders/${orderId}`, {
        headers: { 'Authorization': `Bearer ${token}` }
      });
      const data = await response.json();
      if (response.ok && data.success) {
        setOrderDetails(data.data);
      }
    } catch (err) {
      console.error('Failed to load order details:', err);
    }
  };

  const getStatusIcon = (status: string) => {
    switch (status) {
      case 'DELIVERED': return <CheckCircle size={18} />;
      case 'CANCELLED': return <XCircle size={18} />;
      default: return <Clock size={18} />;
    }
  };

  return (
    <div className="container py-8">
      <div className="mb-8">
        <h1 style={{ fontSize: '2rem', fontWeight: 700, display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
          <Package size={28} /> My Orders
        </h1>
        <p style={{ color: 'var(--text-muted)' }}>View and track your recent orders.</p>
      </div>

      {loading ? (
        <div style={{ display: 'flex', justifyContent: 'center', alignItems: 'center', minHeight: '40vh' }}>
          <Loader message="Tracking your packages..." />
        </div>
      ) : orders.length === 0 ? (
        <div className="glass-panel p-8" style={{ textAlign: 'center' }}>
          <Package size={48} color="var(--text-muted)" style={{ margin: '0 auto 1rem' }} />
          <h2 style={{ fontSize: '1.2rem', fontWeight: 600 }}>No orders yet</h2>
          <p style={{ color: 'var(--text-muted)' }}>Looks like you haven't placed any orders.</p>
        </div>
      ) : (
        <>
          <div className="flex flex-col gap-6">
          {orders.map((order) => (
            <div key={order.id} className="glass-panel p-6 animate-fade-in">
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '1rem', paddingBottom: '1rem', borderBottom: '1px solid var(--glass-border)' }}>
                <div>
                  <h3 style={{ fontSize: '1.1rem', fontWeight: 600 }}>Order #{order.id}</h3>
                  <span style={{ fontSize: '0.85rem', color: 'var(--text-muted)' }}>
                    {new Date(order.createdAt).toLocaleDateString()}
                  </span>
                </div>
                <div style={{ display: 'flex', alignItems: 'center', gap: '1rem' }}>
                  <span className={`status-badge status-${order.status.toLowerCase()}`} style={{ display: 'flex', alignItems: 'center', gap: '0.4rem' }}>
                    {getStatusIcon(order.status)} {order.status}
                  </span>
                  <span style={{ fontSize: '1.25rem', fontWeight: 700, color: 'var(--primary)' }}>
                    ${order.totalAmount.toFixed(2)}
                  </span>
                </div>
              </div>

              <div className="mb-4">
                <h4 style={{ fontSize: '0.9rem', fontWeight: 600, color: 'var(--text-muted)', marginBottom: '0.5rem' }}>Items</h4>
                <ul style={{ listStyle: 'none', padding: 0 }}>
                  {order.items.map((item: any) => (
                    <li key={item.id} style={{ display: 'flex', justifyContent: 'space-between', fontSize: '0.95rem', padding: '0.25rem 0' }}>
                      <span>{item.quantity}x {item.productName}</span>
                      <span>${item.subtotal.toFixed(2)}</span>
                    </li>
                  ))}
                </ul>
              </div>

              {(order.status === 'PENDING' || order.status === 'CONFIRMED') && (
                <div style={{ display: 'flex', justifyContent: 'flex-end', marginTop: '1rem', gap: '1rem' }}>
                  <button 
                    className="btn-outline" 
                    onClick={() => fetchOrderDetails(order.id)}
                  >
                    {orderDetails?.id === order.id ? 'Hide Details' : 'View Details'}
                  </button>
                  <button 
                    className="btn-outline" 
                    style={{ borderColor: 'rgba(239, 68, 68, 0.5)', color: '#fca5a5' }}
                    onClick={() => cancelOrder(order.id)}
                  >
                    Cancel Order
                  </button>
                </div>
              )}
              {(order.status !== 'PENDING' && order.status !== 'CONFIRMED') && (
                <div style={{ display: 'flex', justifyContent: 'flex-end', marginTop: '1rem' }}>
                  <button 
                    className="btn-outline" 
                    onClick={() => fetchOrderDetails(order.id)}
                  >
                    {orderDetails?.id === order.id ? 'Hide Details' : 'View Details'}
                  </button>
                </div>
              )}

              {orderDetails?.id === order.id && (
                <div className="glass-panel p-4 mt-4 animate-fade-in" style={{ background: 'rgba(255,255,255,0.02)' }}>
                  <h4 style={{ fontSize: '1rem', fontWeight: 600, marginBottom: '0.5rem' }}>Shipping Information</h4>
                  <p style={{ color: 'var(--text-muted)', fontSize: '0.9rem', marginBottom: '1rem' }}>{orderDetails.shippingAddress}</p>
                  {orderDetails.notes && (
                    <>
                      <h4 style={{ fontSize: '1rem', fontWeight: 600, marginBottom: '0.5rem' }}>Order Notes</h4>
                      <p style={{ color: 'var(--text-muted)', fontSize: '0.9rem' }}>{orderDetails.notes}</p>
                    </>
                  )}
                </div>
              )}
            </div>
          ))}
        </div>

        {totalOrders > pageSize && (
          <div style={{ display: 'flex', justifyContent: 'center', alignItems: 'center', gap: '1rem', marginTop: '2rem' }}>
            <button
              className="btn-outline"
              onClick={() => setPage(p => Math.max(1, p - 1))}
              disabled={page === 1}
              style={{ opacity: page === 1 ? 0.5 : 1 }}
            >
              Previous
            </button>
            <span style={{ color: 'var(--text-muted)' }}>
              Page {page} of {Math.ceil(totalOrders / pageSize)}
            </span>
            <button
              className="btn-outline"
              onClick={() => setPage(p => Math.min(Math.ceil(totalOrders / pageSize), p + 1))}
              disabled={page >= Math.ceil(totalOrders / pageSize)}
              style={{ opacity: page >= Math.ceil(totalOrders / pageSize) ? 0.5 : 1 }}
            >
              Next
            </button>
          </div>
        )}
        </>
      )}
    </div>
  );
}
