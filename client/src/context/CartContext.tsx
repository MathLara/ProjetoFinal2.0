import { createContext, useEffect, useMemo, useState } from "react";
import type { ReactNode } from "react";
import type { ICartItem, IProduct } from "@/commons/types";

interface CartContextType {
  items: ICartItem[];
  totalItems: number;
  subtotal: number;
  addItem: (product: IProduct) => void;
  removeItem: (productId: number) => void;
  updateQuantity: (productId: number, quantity: number) => void;
  clearCart: () => void;
}

interface CartProviderProps {
  children: ReactNode;
}

const GUEST_CART_KEY = "cart:guest";
const LOGIN_CART_EVENT = "cart:user-login";
const LOGOUT_CART_EVENT = "cart:user-logout";

const getCartKey = (username?: string) => {
  return username ? `cart:${username}` : GUEST_CART_KEY;
};

const getCurrentCartKey = () => {
  const storedUser = localStorage.getItem("user");
  if (!storedUser) {
    return GUEST_CART_KEY;
  }

  try {
    const user = JSON.parse(storedUser) as { username?: string };
    return getCartKey(user.username);
  } catch {
    return GUEST_CART_KEY;
  }
};

const loadCart = (storageKey: string): ICartItem[] => {
  const storedCart = localStorage.getItem(storageKey);
  return storedCart ? JSON.parse(storedCart) : [];
};

const CartContext = createContext({} as CartContextType);

export const CartProvider = ({ children }: CartProviderProps) => {
  const [storageKey, setStorageKey] = useState(getCurrentCartKey);
  const [items, setItems] = useState<ICartItem[]>(() =>
    loadCart(getCurrentCartKey()),
  );

  useEffect(() => {
    localStorage.setItem(storageKey, JSON.stringify(items));
  }, [items, storageKey]);

  useEffect(() => {
    const handleUserLogin = (event: Event) => {
      const username = (event as CustomEvent<{ username?: string }>).detail
        ?.username;
      const nextStorageKey = getCartKey(username);
      setStorageKey(nextStorageKey);
      setItems(loadCart(nextStorageKey));
    };

    const handleUserLogout = () => {
      setStorageKey(GUEST_CART_KEY);
      setItems([]);
    };

    window.addEventListener(LOGIN_CART_EVENT, handleUserLogin);
    window.addEventListener(LOGOUT_CART_EVENT, handleUserLogout);

    return () => {
      window.removeEventListener(LOGIN_CART_EVENT, handleUserLogin);
      window.removeEventListener(LOGOUT_CART_EVENT, handleUserLogout);
    };
  }, []);

  const addItem = (product: IProduct) => {
    if (!product.id) {
      return;
    }

    setItems((currentItems) => {
      const existingItem = currentItems.find(
        (item) => item.product.id === product.id,
      );

      if (existingItem) {
        return currentItems.map((item) =>
          item.product.id === product.id
            ? { ...item, quantity: item.quantity + 1 }
            : item,
        );
      }

      return [...currentItems, { product, quantity: 1 }];
    });
  };

  const removeItem = (productId: number) => {
    setItems((currentItems) =>
      currentItems.filter((item) => item.product.id !== productId),
    );
  };

  const updateQuantity = (productId: number, quantity: number) => {
    if (quantity <= 0) {
      removeItem(productId);
      return;
    }

    setItems((currentItems) =>
      currentItems.map((item) =>
        item.product.id === productId ? { ...item, quantity } : item,
      ),
    );
  };

  const clearCart = () => {
    setItems([]);
  };

  const totalItems = useMemo(
    () => items.reduce((total, item) => total + item.quantity, 0),
    [items],
  );

  const subtotal = useMemo(
    () =>
      items.reduce(
        (total, item) => total + item.product.price * item.quantity,
        0,
      ),
    [items],
  );

  return (
    <CartContext.Provider
      value={{
        items,
        totalItems,
        subtotal,
        addItem,
        removeItem,
        updateQuantity,
        clearCart,
      }}
    >
      {children}
    </CartContext.Provider>
  );
};

export { CartContext };
