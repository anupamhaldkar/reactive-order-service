import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { useCart } from '../context/CartContext';
import { LogOut, ShoppingCart, Package, ShoppingBag } from 'lucide-react';

export default function Navbar() {
  const { isAuthenticated, isAdmin, username, logout } = useAuth();
  const { cartCount } = useCart();
  const navigate = useNavigate();

  const handleLogout = () => {
    logout();
    navigate('/login');
  };

  return (
    <nav className="glass-panel" style={{ margin: '1rem', padding: '1rem 2rem', display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
      <div className="flex items-center gap-2">
        <Package size={28} color="var(--primary)" />
        <Link to="/" style={{ fontSize: '1.5rem', fontWeight: 700, color: 'var(--text-main)', textDecoration: 'none' }}>
          ReactiveStore
        </Link>
      </div>

      <div className="flex items-center gap-4">
        <Link to="/" style={{ color: 'var(--text-main)', textDecoration: 'none', fontWeight: 500 }}>Catalog</Link>
        
        <div style={{ position: 'relative', display: 'flex', alignItems: 'center', marginLeft: '0.5rem', marginRight: '0.5rem' }}>
          <ShoppingBag size={20} color="var(--primary)" />
          {cartCount > 0 && (
            <span style={{ position: 'absolute', top: '-8px', right: '-8px', background: 'var(--primary)', color: 'white', borderRadius: '50%', padding: '0.1rem 0.4rem', fontSize: '0.7rem', fontWeight: 700 }}>
              {cartCount}
            </span>
          )}
        </div>

        {isAuthenticated ? (
          <>
            <Link to="/orders" style={{ color: 'var(--text-main)', textDecoration: 'none', fontWeight: 500, display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
              <ShoppingCart size={18} /> My Orders
            </Link>
            {isAdmin && (
              <Link to="/admin" style={{ color: 'var(--primary)', textDecoration: 'none', fontWeight: 600 }}>Admin Dashboard</Link>
            )}
            <div style={{ width: '1px', height: '24px', background: 'var(--glass-border)', margin: '0 0.5rem' }}></div>
            <span style={{ color: 'var(--text-muted)' }}>Hi, {username}</span>
            <button onClick={handleLogout} className="btn-outline" style={{ padding: '0.5rem 1rem', display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
              <LogOut size={16} /> Logout
            </button>
          </>
        ) : (
          <>
            <Link to="/login" className="btn-outline" style={{ padding: '0.5rem 1rem', textDecoration: 'none' }}>Login</Link>
            <Link to="/register" className="btn-primary" style={{ padding: '0.5rem 1rem', textDecoration: 'none' }}>Sign Up</Link>
          </>
        )}
      </div>
    </nav>
  );
}
