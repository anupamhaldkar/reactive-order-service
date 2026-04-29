import { useState, useEffect } from 'react';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { ShieldAlert, Package, CheckCircle, Clock, Truck, XCircle, RefreshCw, Plus, Edit2, Trash2, List } from 'lucide-react';
import Loader from '../components/Loader';
import { useOrderNotifications } from '../hooks/useOrderNotifications';

export default function AdminDashboard() {
  const [orders, setOrders] = useState<any[]>([]);
  const [lowStock, setLowStock] = useState<any[]>([]);
  const [products, setProducts] = useState<any[]>([]);
  const [loading, setLoading] = useState(true);
  const [activeTab, setActiveTab] = useState<'orders' | 'inventory' | 'products'>('orders');
  const [orderStatusFilter, setOrderStatusFilter] = useState<string>('ALL');

  // Product Form State
  const [showProductForm, setShowProductForm] = useState(false);
  const [editingProduct, setEditingProduct] = useState<any>(null);
  const [formData, setFormData] = useState({ name: '', description: '', price: 0, stock: 0, category: '', imageUrl: '', variants: '' });
  const [logs, setLogs] = useState<any[]>([]);
  const [viewingLogsFor, setViewingLogsFor] = useState<number | null>(null);
  const [processingOrderId, setProcessingOrderId] = useState<number | null>(null);

  const { token, isAdmin } = useAuth();
  const { showToast } = useToast();

  // Connect to SSE for real-time updates (admin sees all orders)
  useOrderNotifications(token, true);

  useEffect(() => {
    fetchData();
  }, [activeTab]);

  const fetchData = async () => {
    setLoading(true);
    try {
      if (activeTab === 'orders') {
        const res = await fetch('/api/admin/orders', { headers: { 'Authorization': `Bearer ${token}` } });
        const data = await res.json();
        if (res.ok && data.success) setOrders(data.data);
      } else if (activeTab === 'inventory') {
        const res = await fetch('/api/products/low-stock?threshold=15', { headers: { 'Authorization': `Bearer ${token}` } });
        const data = await res.json();
        if (res.ok && data.success) setLowStock(data.data);
      } else if (activeTab === 'products') {
        const res = await fetch('/api/products');
        const data = await res.json();
        if (res.ok && data.success) setProducts(data.data);
      }
    } catch (err) {
      console.error('Failed to fetch admin data:', err);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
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

  const updateOrderStatus = async (orderId: number, newStatus: string) => {
    setProcessingOrderId(orderId);
    try {
      const response = await fetch(`/api/admin/orders/${orderId}/status?status=${newStatus}`, {
        method: 'PATCH',
        headers: { 'Authorization': `Bearer ${token}` }
      });
      const data = await response.json();
      
      if (response.ok && data.success) {
        // Update local state immediately for snappy UI
        setOrders(prevOrders => 
          prevOrders.map(order => 
            order.id === orderId ? { ...order, status: newStatus } : order
          )
        );
      } else {
        showToast(data.message || 'Failed to update order status', 'error');
      }
    } catch (err) {
      showToast('Network error while updating status', 'error');
    } finally {
      setProcessingOrderId(null);
    }
  };

  const saveProduct = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      const { id, ...cleanData } = formData as any;
      const url = editingProduct ? `/api/products/${editingProduct.id}` : '/api/products';
      const method = editingProduct ? 'PUT' : 'POST';
      const response = await fetch(url, {
        method,
        headers: { 'Authorization': `Bearer ${token}`, 'Content-Type': 'application/json' },
        body: JSON.stringify(cleanData)
      });
      const data = await response.json();
      if (response.ok && data.success) {
        showToast(editingProduct ? 'Product updated' : 'Product created', 'success');
        setShowProductForm(false);
        setEditingProduct(null);
        fetchData();
      } else {
        showToast(data.message || 'Failed to save product', 'error');
      }
    } catch (err) {
      showToast('Network error', 'error');
    }
  };

  const deleteProduct = async (id: number) => {
    if (!confirm('Are you sure you want to delete this product?')) return;
    try {
      const response = await fetch(`/api/products/${id}`, { method: 'DELETE', headers: { 'Authorization': `Bearer ${token}` } });
      if (response.ok) {
        showToast('Product deleted', 'success');
        fetchData();
      }
    } catch (err) {
      console.error('Failed to delete product:', err);
    }
  };

  const handleFileUpload = async (file: File) => {
    const formData = new FormData();
    formData.append('file', file);
    try {
      const response = await fetch('/api/products/upload', {
        method: 'POST',
        headers: { 'Authorization': `Bearer ${token}` },
        body: formData
      });
      const data = await response.json();
      if (response.ok && data.success) {
        setFormData(prev => ({ ...prev, imageUrl: data.data }));
        showToast('Image uploaded', 'success');
      } else {
        showToast('Upload failed', 'error');
      }
    } catch (err) {
      showToast('Upload error', 'error');
    }
  };

  const fetchLogs = async (id: number) => {
    if (viewingLogsFor === id) {
      setViewingLogsFor(null);
      return;
    }
    try {
      const response = await fetch(`/api/products/${id}/inventory-log`, { headers: { 'Authorization': `Bearer ${token}` } });
      const data = await response.json();
      if (response.ok && data.success) {
        setLogs(data.data);
        setViewingLogsFor(id);
      }
    } catch (err) {
      console.error('Failed to fetch inventory logs:', err);
    }
  };

  const availableTransitions = (currentStatus: string) => {
    switch(currentStatus) {
      case 'PENDING': return ['CONFIRMED', 'CANCELLED'];
      case 'CONFIRMED': return ['PROCESSING', 'CANCELLED'];
      case 'PROCESSING': return ['SHIPPED', 'CANCELLED'];
      case 'SHIPPED': return ['DELIVERED'];
      case 'DELIVERED': return ['REFUNDED'];
      default: return [];
    }
  };

  const getStatusIcon = (status: string) => {
    switch (status) {
      case 'DELIVERED': return <CheckCircle size={16} />;
      case 'SHIPPED': return <Truck size={16} />;
      case 'PROCESSING': return <RefreshCw size={16} />;
      case 'CANCELLED': return <XCircle size={16} />;
      default: return <Clock size={16} />;
    }
  };

  const filteredOrders = orders.filter(o => 
    orderStatusFilter === 'ALL' || o.status === orderStatusFilter
  );

  return (
    <div className="container py-8">
      <div className="mb-8">
        <h1 style={{ fontSize: '2rem', fontWeight: 700, display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
          <ShieldAlert size={28} color="var(--primary)" /> Admin Dashboard
        </h1>
        <p style={{ color: 'var(--text-muted)' }}>Manage orders and monitor inventory.</p>
      </div>

      <div style={{ display: 'flex', gap: '1rem', marginBottom: '2rem' }}>
        <button 
          className={activeTab === 'orders' ? 'btn-primary' : 'btn-outline'} 
          onClick={() => setActiveTab('orders')}
        >
          Manage Orders
        </button>
        <button 
          className={activeTab === 'inventory' ? 'btn-primary' : 'btn-outline'} 
          onClick={() => setActiveTab('inventory')}
        >
          Low Stock Alerts
        </button>
        <button 
          className={activeTab === 'products' ? 'btn-primary' : 'btn-outline'} 
          onClick={() => { setActiveTab('products'); setShowProductForm(false); }}
        >
          Manage Products
        </button>
      </div>

      {loading ? (
        <div style={{ display: 'flex', justifyContent: 'center', alignItems: 'center', minHeight: '40vh' }}>
          <Loader message="Synchronizing dashboard data..." />
        </div>
      ) : activeTab === 'orders' ? (
        <div className="grid grid-cols-1">
          <div style={{ marginBottom: '1rem', display: 'flex', justifyContent: 'flex-end' }}>
            <select 
              value={orderStatusFilter} 
              onChange={(e) => setOrderStatusFilter(e.target.value)}
              style={{ padding: '0.4rem', borderRadius: '4px', background: 'rgba(255,255,255,0.1)', color: 'white' }}
            >
              <option value="ALL" style={{ color: 'black' }}>All Statuses</option>
              <option value="PENDING" style={{ color: 'black' }}>Pending</option>
              <option value="CONFIRMED" style={{ color: 'black' }}>Confirmed</option>
              <option value="PROCESSING" style={{ color: 'black' }}>Processing</option>
              <option value="SHIPPED" style={{ color: 'black' }}>Shipped</option>
              <option value="DELIVERED" style={{ color: 'black' }}>Delivered</option>
              <option value="CANCELLED" style={{ color: 'black' }}>Cancelled</option>
            </select>
          </div>
          {filteredOrders.length === 0 ? (
             <p style={{ color: 'var(--text-muted)' }}>No orders found matching this status.</p>
          ) : (
            filteredOrders.map(order => (
              <div key={order.id} className="glass-panel p-6 animate-fade-in" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start' }}>
                <div style={{ flex: 1 }}>
                  <div style={{ display: 'flex', alignItems: 'center', gap: '1rem', marginBottom: '0.5rem' }}>
                    <h3 style={{ fontSize: '1.2rem', fontWeight: 700 }}>Order #{order.id}</h3>
                    <span className={`status-badge status-${order.status.toLowerCase()}`} style={{ display: 'flex', alignItems: 'center', gap: '0.4rem' }}>
                      {getStatusIcon(order.status)} {order.status}
                    </span>
                  </div>
                  <p style={{ fontSize: '0.9rem', color: 'var(--text-muted)', marginBottom: '0.5rem' }}>
                    User ID: {order.userId} • Total: <span style={{ color: 'var(--primary)', fontWeight: 600 }}>${order.totalAmount.toFixed(2)}</span>
                  </p>
                  <p style={{ fontSize: '0.9rem', color: 'var(--text-muted)' }}>Date: {new Date(order.createdAt).toLocaleString()}</p>
                </div>

                <div style={{ display: 'flex', flexDirection: 'column', gap: '0.5rem', minWidth: '150px' }}>
                  <p style={{ fontSize: '0.8rem', fontWeight: 600, color: 'var(--text-muted)', textAlign: 'right' }}>Update Status:</p>
                  {availableTransitions(order.status).length > 0 ? (
                    availableTransitions(order.status).map(status => (
                      <button 
                        key={status} 
                        className="btn-outline" 
                        disabled={processingOrderId === order.id}
                        style={{ 
                          fontSize: '0.8rem', 
                          padding: '0.4rem', 
                          width: '100%',
                          opacity: processingOrderId === order.id ? 0.5 : 1,
                          cursor: processingOrderId === order.id ? 'not-allowed' : 'pointer'
                        }}
                        onClick={() => updateOrderStatus(order.id, status)}
                      >
                        {processingOrderId === order.id ? 'Updating...' : `→ ${status}`}
                      </button>
                    ))
                  ) : (
                    <span style={{ fontSize: '0.8rem', color: 'var(--text-muted)', textAlign: 'right' }}>Terminal State</span>
                  )}
                </div>
              </div>
            ))
          )}
        </div>
      ) : activeTab === 'inventory' ? (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3">
          {lowStock.length === 0 ? (
            <p style={{ color: 'var(--text-muted)' }}>No low stock items. Inventory looks good!</p>
          ) : (
            lowStock.map(product => (
              <div key={product.id} className="glass-panel p-6 animate-fade-in">
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', marginBottom: '1rem' }}>
                  <Package size={24} color="#fca5a5" />
                  <span style={{ background: 'rgba(239, 68, 68, 0.2)', color: '#fca5a5', padding: '0.2rem 0.6rem', borderRadius: '4px', fontSize: '0.8rem', fontWeight: 700 }}>
                    {product.stock} left
                  </span>
                </div>
                <h3 style={{ fontSize: '1.1rem', fontWeight: 600, marginBottom: '0.5rem' }}>{product.name}</h3>
                <p style={{ fontSize: '0.9rem', color: 'var(--text-muted)' }}>{product.category} • ${product.price}</p>
              </div>
            ))
          )}
        </div>
      ) : (
        <div>
          <div style={{ display: 'flex', justifyContent: 'flex-end', marginBottom: '1rem' }}>
            <button className="btn-primary" onClick={() => { setFormData({ name: '', description: '', price: 0, stock: 0, category: '', imageUrl: '', variants: '' }); setEditingProduct(null); setShowProductForm(true); }}>
              <Plus size={16} style={{ display: 'inline', marginRight: '4px' }} /> Add Product
            </button>
          </div>

          {showProductForm && (
            <div className="glass-panel p-6 mb-8 animate-fade-in">
              <h2 style={{ fontSize: '1.5rem', marginBottom: '1rem' }}>{editingProduct ? 'Edit Product' : 'New Product'}</h2>
              <form onSubmit={saveProduct} className="grid grid-cols-2 gap-4">
                <input required className="input-field" placeholder="Name" value={formData.name} onChange={e => setFormData({...formData, name: e.target.value})} />
                <input required className="input-field" placeholder="Category" value={formData.category} onChange={e => setFormData({...formData, category: e.target.value})} />
                <input required type="number" step="0.01" className="input-field" placeholder="Price" value={formData.price} onChange={e => setFormData({...formData, price: parseFloat(e.target.value)})} />
                <input required type="number" className="input-field" placeholder="Stock" value={formData.stock} onChange={e => setFormData({...formData, stock: parseInt(e.target.value)})} />
                
                <div className="col-span-2">
                  <label style={{ display: 'block', fontSize: '0.85rem', color: 'var(--text-muted)', marginBottom: '0.5rem' }}>Product Image</label>
                  <div style={{ display: 'flex', gap: '1rem', alignItems: 'center' }}>
                    <input type="file" accept="image/*" onChange={e => e.target.files?.[0] && handleFileUpload(e.target.files[0])} style={{ fontSize: '0.9rem' }} />
                    {formData.imageUrl && (
                      <div style={{ position: 'relative', width: '60px', height: '60px', borderRadius: '4px', overflow: 'hidden' }}>
                        <img src={formData.imageUrl} alt="Preview" style={{ width: '100%', height: '100%', objectFit: 'cover' }} />
                      </div>
                    )}
                  </div>
                </div>

                <input className="input-field col-span-2" placeholder="Variants (comma separated)" value={formData.variants} onChange={e => setFormData({...formData, variants: e.target.value})} />
                <textarea className="input-field col-span-2" placeholder="Description" value={formData.description} onChange={e => setFormData({...formData, description: e.target.value})} />
                <div className="col-span-2 flex gap-4 mt-2">
                  <button type="submit" className="btn-primary">Save Product</button>
                  <button type="button" className="btn-outline" onClick={() => setShowProductForm(false)}>Cancel</button>
                </div>
              </form>
            </div>
          )}

          <div className="grid grid-cols-1 gap-4">
            {products.map(product => (
              <div key={product.id} className="glass-panel p-4 animate-fade-in flex justify-between items-center">
                <div>
                  <h3 style={{ fontWeight: 600 }}>{product.name}</h3>
                  <p style={{ fontSize: '0.85rem', color: 'var(--text-muted)' }}>Stock: {product.stock} | ${product.price.toFixed(2)}</p>
                </div>
                <div className="flex gap-2">
                  <button className="btn-outline hover-scale" style={{ padding: '0.4rem' }} onClick={() => fetchLogs(product.id)} title="Inventory Logs"><List size={16}/></button>
                  <button className="btn-outline hover-scale" style={{ padding: '0.4rem', color: '#93c5fd', borderColor: 'rgba(59,130,246,0.5)' }} onClick={() => { 
                    setEditingProduct(product); 
                    setFormData({
                      name: product.name,
                      description: product.description || '',
                      price: product.price,
                      stock: product.stock,
                      category: product.category || '',
                      imageUrl: product.imageUrl || '',
                      variants: product.variants || ''
                    }); 
                    setShowProductForm(true); 
                  }}><Edit2 size={16}/></button>
                  <button className="btn-outline hover-scale" style={{ padding: '0.4rem', color: '#fca5a5', borderColor: 'rgba(239,68,68,0.5)' }} onClick={() => deleteProduct(product.id)}><Trash2 size={16}/></button>
                </div>
              </div>
            ))}
          </div>

          {viewingLogsFor && (
            <div className="glass-panel p-6 mt-8 animate-fade-in">
              <h3 style={{ fontSize: '1.2rem', marginBottom: '1rem' }}>Inventory Logs for Product #{viewingLogsFor}</h3>
              {logs.length === 0 ? <p>No logs found.</p> : (
                <ul style={{ listStyle: 'none', padding: 0 }}>
                  {logs.map(log => (
                    <li key={log.id} style={{ borderBottom: '1px solid var(--glass-border)', padding: '0.5rem 0' }}>
                      <span style={{ color: log.changeQty > 0 ? '#86efac' : '#fca5a5', fontWeight: 600, display: 'inline-block', width: '50px' }}>
                        {log.changeQty > 0 ? '+' : ''}{log.changeQty}
                      </span>
                      <span>{log.reason}</span>
                      <span style={{ float: 'right', fontSize: '0.8rem', color: 'var(--text-muted)' }}>{new Date(log.createdAt).toLocaleString()}</span>
                    </li>
                  ))}
                </ul>
              )}
            </div>
          )}
        </div>
      )}
    </div>
  );
}
