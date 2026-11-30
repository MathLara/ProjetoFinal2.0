import { createContext, useState } from "react";
import type { ReactNode } from "react";
import type {
  AuthenticatedUser,
  AuthenticationResponse,
} from "@/commons/types";
import { api } from "@/lib/axios";

interface AuthContextType {
  authenticated: boolean;
  authenticatedUser?: AuthenticatedUser;
  handleLogin: (authenticationResponse: AuthenticationResponse) => Promise<void>;
  handleLogout: () => void;
  hasPermission: (permission: string) => boolean;
}

interface AuthProviderProps {
  children: ReactNode;
}

const AuthContext = createContext({} as AuthContextType);

const getStoredAuth = () => {
  const storedUser = localStorage.getItem("user");
  const storedToken = localStorage.getItem("token");

  if (!storedUser || !storedToken) {
    return {
      authenticated: false,
      user: undefined,
      token: undefined,
    };
  }

  return {
    authenticated: true,
    user: JSON.parse(storedUser) as AuthenticatedUser,
    token: JSON.parse(storedToken) as string,
  };
};

export const AuthProvider = ({ children }: AuthProviderProps) => {
  const storedAuth = getStoredAuth();
  const [authenticated, setAuthenticated] = useState(storedAuth.authenticated);
  const [authenticatedUser, setAuthenticatedUser] =
    useState<AuthenticatedUser | undefined>(storedAuth.user);

  const handleLogin = async (
    authenticationResponse: AuthenticationResponse,
  ) => {
    localStorage.setItem("token", JSON.stringify(authenticationResponse.token));
    localStorage.setItem("user", JSON.stringify(authenticationResponse.user));
    api.defaults.headers.common.Authorization =
      `Bearer ${authenticationResponse.token}`;

    setAuthenticatedUser(authenticationResponse.user);
    setAuthenticated(true);
    window.dispatchEvent(
      new CustomEvent("cart:user-login", {
        detail: { username: authenticationResponse.user.username },
      }),
    );
  };

  const handleLogout = () => {
    localStorage.removeItem("token");
    localStorage.removeItem("user");
    window.dispatchEvent(new Event("cart:user-logout"));
    delete api.defaults.headers.common.Authorization;

    setAuthenticated(false);
    setAuthenticatedUser(undefined);
  };

  const hasPermission = (authority: string): boolean => {
    if (!authenticatedUser?.authorities) {
      return false;
    }

    return authenticatedUser.authorities.some(
      (auth) => auth.authority === authority,
    );
  };

  return (
    <AuthContext.Provider
      value={{
        authenticated,
        authenticatedUser,
        handleLogin,
        handleLogout,
        hasPermission,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
};

export { AuthContext };
