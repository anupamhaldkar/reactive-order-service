import { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { useCart } from '../context/CartContext';
import { ShoppingBag, Search, X, Trash2 } from 'lucide-react';
import Loader from '../components/Loader';

interface Product {
  id: number;
  name: string;
  description: string;
  price: number;
  stock: number;
  category: string;
  variants?: string;
  imageUrl?: string;
}

export default function Catalog() {
  const [allProducts, setAllProducts] = useState<Product[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [placingOrder, setPlacingOrder] = useState(false);
  const [search, setSearch] = useState('');
  const [selectedCategory, setSelectedCategory] = useState<string>('ALL');
  const [sortBy, setSortBy] = useState<string>('DEFAULT');
  const [selectedVariants, setSelectedVariants] = useState<Record<number, string>>({});
  const [viewProductDetails, setViewProductDetails] = useState<any | null>(null);
  const [showAddressForm, setShowAddressForm] = useState(false);
  const [shippingAddress, setShippingAddress] = useState('');
  const [orderNotes, setOrderNotes] = useState('');
  
  const { cart, addToCart, removeFromCart, clearCart, cartTotal } = useCart();
  const { token, isAuthenticated } = useAuth();
  const { showToast } = useToast();
  const navigate = useNavigate();

  useEffect(() => {
    fetchProducts();
  }, []);

  const fetchProducts = async () => {
    setLoading(true);
    setError(null);
    try {
      const response = await fetch('/api/products');
      if (!response.ok) {
        throw new Error(`Failed to fetch products: ${response.status}`);
      }
      const data = await response.json();
      if (data.success) {
        setAllProducts(data.data);
        const initialVariants: Record<number, string> = {};
        data.data.forEach((p: Product) => {
          if (p.variants) {
            initialVariants[p.id] = p.variants.split(',')[0].trim();
          }
        });
        setSelectedVariants(prev => ({ ...prev, ...initialVariants }));
      } else {
        throw new Error(data.message || 'Failed to load products');
      }
    } catch (err) {
      const errorMessage = err instanceof Error ? err.message : 'Failed to load products';
      setError(errorMessage);
      showToast(errorMessage, 'error');
    } finally {
      setLoading(false);
    }
  };

  const filteredProducts = allProducts
    .filter(p => {
      const matchesSearch = p.name.toLowerCase().includes(search.toLowerCase()) || 
                           p.description.toLowerCase().includes(search.toLowerCase());
      const matchesCategory = selectedCategory === 'ALL' || p.category === selectedCategory;
      return matchesSearch && matchesCategory;
    })
    .sort((a, b) => {
      if (sortBy === 'PRICE_ASC') return a.price - b.price;
      if (sortBy === 'PRICE_DESC') return b.price - a.price;
      if (sortBy === 'NAME_ASC') return a.name.localeCompare(b.name);
      return 0;
    });

  const handleClearSearch = () => {
    setSearch('');
  };

  const handleAddToCart = (product: Product) => {
    const selectedVariant = selectedVariants[product.id];
    const { success, message } = addToCart({ 
      productId: product.id, 
      name: product.name, 
      price: product.price, 
      stock: product.stock,
      variant: selectedVariant
    });
    showToast(message, success ? 'success' : 'warning');
  };

  const fetchProductDetails = async (id: number) => {
    try {
      const response = await fetch(`/api/products/${id}`);
      const data = await response.json();
      if (response.ok && data.success) {
        setViewProductDetails(data.data);
      }
    } catch (err) {
      console.error('Failed to load product details:', err);
    }
  };

  const placeOrder = async () => {
    if (!isAuthenticated) {
      navigate('/login');
      return;
    }

    if (cart.length === 0) {
      showToast('Your cart is empty', 'warning');
      return;
    }

    // Show address form if not already shown
    if (!showAddressForm) {
      setShowAddressForm(true);
      return;
    }

    // Validate shipping address
    if (!shippingAddress.trim()) {
      showToast('Please enter a shipping address', 'error');
      return;
    }

    setPlacingOrder(true);
    try {
      const orderPayload = {
        shippingAddress: shippingAddress.trim(),
        notes: orderNotes.trim(),
        items: cart.map(item => ({
          productId: item.productId,
          quantity: item.quantity,
          variant: item.variant
        }))
      };

      const response = await fetch('/api/orders', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          'Authorization': `Bearer ${token}`
        },
        body: JSON.stringify(orderPayload)
      });

      const data = await response.json();
      if (response.ok && data.success) {
        clearCart();
        fetchProducts(); // Refresh stock
        setShowAddressForm(false);
        setShippingAddress('');
        setOrderNotes('');
        showToast('Order placed successfully!', 'success');
      } else {
        const errorMessage = data.message || 'Failed to place order';
        showToast(errorMessage, 'error');
      }
    } catch (err) {
      const errorMessage = err instanceof Error ? err.message : 'Network error while placing order';
      showToast(errorMessage, 'error');
    } finally {
      setPlacingOrder(false);
    }
  };

  return (
    <div className="container py-8">
      <div className="flex justify-between items-center mb-8">
        <div>
          <h1 style={{ fontSize: '2rem', fontWeight: 700 }}>Product Catalog</h1>
          <p style={{ color: 'var(--text-muted)' }}>Discover our premium selection of items.</p>
        </div>
        
        <div style={{ display: 'flex', gap: '0.5rem', position: 'relative', alignItems: 'center' }}>
          <select 
            value={sortBy} 
            onChange={(e) => setSortBy(e.target.value)}
            style={{ padding: '0.65rem', borderRadius: '8px', border: '1px solid var(--glass-border)', background: 'rgba(255, 255, 255, 0.05)', color: 'var(--text-main)', outline: 'none', cursor: 'pointer' }}
          >
            <option value="DEFAULT" style={{ color: 'black' }}>Sort By</option>
            <option value="PRICE_ASC" style={{ color: 'black' }}>Price: Low to High</option>
            <option value="PRICE_DESC" style={{ color: 'black' }}>Price: High to Low</option>
            <option value="NAME_ASC" style={{ color: 'black' }}>Name: A to Z</option>
          </select>
          <select 
            value={selectedCategory} 
            onChange={(e) => setSelectedCategory(e.target.value)}
            style={{ padding: '0.65rem', borderRadius: '8px', border: '1px solid var(--glass-border)', background: 'rgba(255, 255, 255, 0.05)', color: 'var(--text-main)', outline: 'none', cursor: 'pointer' }}
          >
            <option value="ALL" style={{ color: 'black' }}>All Categories</option>
            <option value="ELECTRONICS" style={{ color: 'black' }}>Electronics</option>
            <option value="FURNITURE" style={{ color: 'black' }}>Furniture</option>
            <option value="ACCESSORIES" style={{ color: 'black' }}>Accessories</option>
          </select>
          <div style={{ position: 'relative' }}>
            <Search size={18} style={{ position: 'absolute', left: '1rem', top: '50%', transform: 'translateY(-50%)', color: 'var(--text-muted)' }} />
            <input 
              type="text" 
              className="input-field" 
              placeholder="Search products..." 
              style={{ paddingLeft: '2.5rem', paddingRight: '2.5rem', width: '250px' }}
              value={search}
              onChange={(e) => setSearch(e.target.value)}
            />
            {search && (
              <button 
                onClick={handleClearSearch}
                style={{ position: 'absolute', right: '0.5rem', top: '50%', transform: 'translateY(-50%)', background: 'transparent', border: 'none', color: 'var(--text-muted)', cursor: 'pointer', display: 'flex', alignItems: 'center' }}
                title="Clear search"
              >
                <X size={16} />
              </button>
            )}
          </div>
        </div>
      </div>

      <div style={{ display: 'flex', gap: '2rem', alignItems: 'flex-start' }}>
        <div style={{ flex: 1 }}>
          {loading ? (
            <div style={{ display: 'flex', justifyContent: 'center', alignItems: 'center', minHeight: '40vh' }}>
              <Loader message="Loading our catalog..." />
            </div>
          ) : error ? (
            <div className="glass-panel p-8" style={{ textAlign: 'center' }}>
              <p style={{ color: '#ef4444', marginBottom: '1rem' }}>{error}</p>
              <button className="btn-primary" onClick={fetchProducts}>Retry</button>
            </div>
          ) : (
            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3">
              {filteredProducts.map((product) => (
                <div key={product.id} className="glass-panel product-card p-6">
                  {product.imageUrl ? (
                    <div 
                      style={{ width: '100%', height: '220px', marginBottom: '1.5rem', overflow: 'hidden', borderRadius: '8px', background: 'rgba(255,255,255,0.02)', cursor: 'pointer' }}
                      onClick={() => fetchProductDetails(product.id)}
                    >
                      <img 
                        src={product.imageUrl} 
                        alt={product.name} 
                        loading="lazy"
                        style={{ width: '100%', height: '100%', objectFit: 'cover' }}
                      />
                    </div>
                  ) : (
                    <div 
                      style={{ width: '100%', height: '220px', marginBottom: '1.5rem', background: 'rgba(255,255,255,0.05)', borderRadius: '8px', display: 'flex', alignItems: 'center', justifyContent: 'center', cursor: 'pointer' }}
                      onClick={() => fetchProductDetails(product.id)}
                    >
                      <ShoppingBag size={48} color="var(--text-muted)" opacity={0.3} />
                    </div>
                  )}

                  <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', marginBottom: '1rem' }}>
                    <span style={{ fontSize: '0.8rem', padding: '0.2rem 0.5rem', background: 'rgba(59, 130, 246, 0.2)', color: '#93c5fd', borderRadius: '4px', fontWeight: 600 }}>
                      {product.category}
                    </span>
                    <span style={{ fontSize: '1.25rem', fontWeight: 700, color: 'var(--primary)' }}>
                      ${product.price.toFixed(2)}
                    </span>
                  </div>
                  <h3 
                    style={{ fontSize: '1.1rem', fontWeight: 600, marginBottom: '0.5rem', cursor: 'pointer' }}
                    onClick={() => fetchProductDetails(product.id)}
                  >
                    {product.name}
                  </h3>
                  <p style={{ color: 'var(--text-muted)', fontSize: '0.9rem', marginBottom: '1.5rem', flex: 1 }}>
                    {product.description}
                  </p>
                  
                  {product.variants && (
                    <div style={{ marginBottom: '1.5rem' }}>
                      <select 
                        style={{ padding: '0.4rem 0.8rem', borderRadius: '6px', border: '1px solid var(--glass-border)', background: 'rgba(255, 255, 255, 0.05)', color: 'var(--text-main)', fontSize: '0.9rem', outline: 'none', cursor: 'pointer', appearance: 'none', minWidth: '150px' }}
                        value={selectedVariants[product.id]}
                        onChange={(e) => setSelectedVariants(prev => ({ ...prev, [product.id]: e.target.value }))}
                      >
                        {product.variants.split(',').map(v => (
                          <option key={v.trim()} value={v.trim()} style={{ background: '#1e293b', color: 'white' }}>{v.trim()}</option>
                        ))}
                      </select>
                    </div>
                  )}

                  <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                    <span className="status-badge" style={{ background: 'var(--glass-bg)', color: 'var(--text-main)' }}>
                      {product.stock > 10 ? 'In Stock' : (product.stock > 0 ? `Only ${product.stock} left` : 'Out of stock')}
                    </span>
                    <button 
                      className="btn-outline cart-btn" 
                      style={{ padding: '0.5rem 1rem', borderRadius: '8px', display: 'flex', alignItems: 'center', justifyContent: 'center', gap: '0.5rem', fontWeight: 600 }}
                      disabled={product.stock === 0}
                      onClick={() => handleAddToCart(product)}
                      title="Add to Cart"
                    >
                      <ShoppingBag size={18} /> Add to Cart
                    </button>
                  </div>
                </div>
              ))}
            </div>
          )}
          {!loading && filteredProducts.length === 0 && (
            <p style={{ textAlign: 'center', color: 'var(--text-muted)' }}>No products found matching your filters.</p>
          )}
        </div>

        {/* Cart Sidebar */}
        {cart.length > 0 && (
          <div className="glass-panel p-6 animate-fade-in" style={{ width: '300px', position: 'sticky', top: '2rem' }}>
            <h3 style={{ fontSize: '1.2rem', fontWeight: 600, marginBottom: '1.5rem', display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
              <ShoppingBag size={20} /> Your Cart
            </h3>
            
            <div className="flex flex-col gap-4 mb-6">
              {cart.map((item) => (
                <div key={`${item.productId}-${item.variant || 'default'}`} style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', fontSize: '0.9rem' }}>
                  <div style={{ display: 'flex', flexDirection: 'column' }}>
                    <span style={{ fontWeight: 500 }}>{item.name} {item.variant ? `(${item.variant})` : ''}</span>
                    <span style={{ color: 'var(--text-muted)', fontSize: '0.8rem' }}>{item.quantity} x ${item.price.toFixed(2)}</span>
                  </div>
                  <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
                    <span style={{ fontWeight: 600 }}>${(item.price * item.quantity).toFixed(2)}</span>
                    <button 
                      onClick={() => removeFromCart(item.productId, item.variant)}
                      style={{ background: 'transparent', border: 'none', color: '#ef4444', cursor: 'pointer', display: 'flex', alignItems: 'center', padding: '0.2rem' }}
                      className="hover-scale"
                      title="Remove from cart"
                    >
                      <Trash2 size={16} />
                    </button>
                  </div>
                </div>
              ))}
            </div>
            
            <div style={{ borderTop: '1px solid var(--glass-border)', paddingTop: '1rem', marginBottom: '1.5rem', display: 'flex', justifyContent: 'space-between', fontWeight: 700 }}>
              <span>Total:</span>
              <span style={{ color: 'var(--primary)' }}>
                ${cartTotal.toFixed(2)}
              </span>
            </div>

            {showAddressForm && (
              <div style={{ marginBottom: '1rem' }}>
                <div style={{ marginBottom: '0.5rem' }}>
                  <label style={{ display: 'block', fontSize: '0.85rem', color: 'var(--text-muted)', marginBottom: '0.25rem' }}>
                    Shipping Address *
                  </label>
                  <input
                    type="text"
                    className="input-field"
                    placeholder="Enter your shipping address"
                    value={shippingAddress}
                    onChange={(e) => setShippingAddress(e.target.value)}
                    style={{ width: '100%' }}
                  />
                </div>
                <div style={{ marginBottom: '0.5rem' }}>
                  <label style={{ display: 'block', fontSize: '0.85rem', color: 'var(--text-muted)', marginBottom: '0.25rem' }}>
                    Order Notes (optional)
                  </label>
                  <textarea
                    className="input-field"
                    placeholder="Any special instructions..."
                    value={orderNotes}
                    onChange={(e) => setOrderNotes(e.target.value)}
                    rows={2}
                    style={{ width: '100%', resize: 'vertical' }}
                  />
                </div>
              </div>
            )}

            <button
              className="btn-primary"
              style={{ width: '100%' }}
              onClick={placeOrder}
              disabled={placingOrder}
            >
              {placingOrder ? 'Placing Order...' : (showAddressForm ? 'Confirm Order' : (isAuthenticated ? 'Place Order' : 'Login to Order'))}
            </button>
          </div>
        )}
      </div>

      {viewProductDetails && (
        <div style={{ position: 'fixed', top: 0, left: 0, width: '100%', height: '100%', background: 'rgba(0,0,0,0.6)', display: 'flex', alignItems: 'center', justifyContent: 'center', zIndex: 1000 }} onClick={() => setViewProductDetails(null)}>
          <div className="glass-panel p-8 animate-fade-in" style={{ maxWidth: '500px', width: '90%', position: 'relative' }} onClick={(e) => e.stopPropagation()}>
            <button style={{ position: 'absolute', top: '1rem', right: '1rem', background: 'transparent', border: 'none', color: 'var(--text-main)', cursor: 'pointer' }} onClick={() => setViewProductDetails(null)}>
              <X size={24} />
            </button>
            {viewProductDetails.imageUrl && (
              <img src={viewProductDetails.imageUrl} alt={viewProductDetails.name} style={{ width: '100%', height: '250px', objectFit: 'cover', borderRadius: '8px', marginBottom: '1.5rem' }} />
            )}
            <h2 style={{ fontSize: '1.8rem', fontWeight: 700, marginBottom: '0.5rem' }}>{viewProductDetails.name}</h2>
            <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: '1rem' }}>
              <span style={{ fontSize: '1.2rem', color: 'var(--primary)', fontWeight: 600 }}>${viewProductDetails.price.toFixed(2)}</span>
              <span className="status-badge" style={{ background: 'var(--glass-bg)' }}>{viewProductDetails.category}</span>
            </div>
            <p style={{ color: 'var(--text-muted)', lineHeight: '1.6', marginBottom: '1.5rem' }}>{viewProductDetails.description}</p>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
              <span style={{ fontWeight: 600 }}>
                {viewProductDetails.stock > 10 ? 'In Stock' : (viewProductDetails.stock > 0 ? `Only ${viewProductDetails.stock} left` : 'Out of stock')}
              </span>
              <button 
                className="btn-primary" 
                disabled={viewProductDetails.stock === 0}
                onClick={() => { handleAddToCart(viewProductDetails); setViewProductDetails(null); }}
              >
                Add to Cart
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
