import { createContext, useContext, useState, useEffect, ReactNode } from 'react';

export interface CartItem {
  productId: number;
  quantity: number;
  name: string;
  price: number;
  variant?: string;
}

interface CartContextType {
  cart: CartItem[];
  addToCart: (item: { productId: number; name: string; price: number; stock: number; variant?: string }) => { success: boolean; message: string };
  removeFromCart: (productId: number, variant?: string) => void;
  clearCart: () => void;
  cartCount: number;
  cartTotal: number;
}

const CART_STORAGE_KEY = 'reactive-store-cart';

const CartContext = createContext<CartContextType | undefined>(undefined);

export function CartProvider({ children }: { children: ReactNode }) {
  const [cart, setCart] = useState<CartItem[]>([]);

  // Load cart from localStorage on mount
  useEffect(() => {
    const savedCart = localStorage.getItem(CART_STORAGE_KEY);
    if (savedCart) {
      try {
        setCart(JSON.parse(savedCart));
      } catch (error) {
        console.error('Failed to parse saved cart:', error);
        localStorage.removeItem(CART_STORAGE_KEY);
      }
    }
  }, []);

  // Save cart to localStorage whenever it changes
  useEffect(() => {
    localStorage.setItem(CART_STORAGE_KEY, JSON.stringify(cart));
  }, [cart]);

  const addToCart = (product: { productId: number; name: string; price: number; stock: number; variant?: string }) => {
    let result = { success: true, message: `Added ${product.name}${product.variant ? ` (${product.variant})` : ''} to cart` };
    
    setCart((prev) => {
      // Find item with same ID AND same variant
      const existing = prev.find((item) => item.productId === product.productId && item.variant === product.variant);
      if (existing) {
        if (existing.quantity >= product.stock) {
          result = { success: false, message: `Only ${product.stock} items available in stock` };
          return prev;
        }
        return prev.map((item) => 
          (item.productId === product.productId && item.variant === product.variant) 
            ? { ...item, quantity: item.quantity + 1 } : item
        );
      }
      return [...prev, { productId: product.productId, quantity: 1, name: product.name, price: product.price, variant: product.variant }];
    });
    
    return result;
  };

  const removeFromCart = (productId: number, variant?: string) => {
    setCart((prev) => prev.map(item => {
      if (item.productId === productId && item.variant === variant) {
        return { ...item, quantity: item.quantity - 1 };
      }
      return item;
    }).filter(item => item.quantity > 0));
  };

  const clearCart = () => {
    setCart([]);
    localStorage.removeItem(CART_STORAGE_KEY);
  };

  const cartCount = cart.reduce((sum, item) => sum + item.quantity, 0);
  const cartTotal = cart.reduce((sum, item) => sum + item.price * item.quantity, 0);

  return (
    <CartContext.Provider value={{ cart, addToCart, removeFromCart, clearCart, cartCount, cartTotal }}>
      {children}
    </CartContext.Provider>
  );
}

export function useCart() {
  const context = useContext(CartContext);
  if (context === undefined) {
    throw new Error('useCart must be used within a CartProvider');
  }
  return context;
}
