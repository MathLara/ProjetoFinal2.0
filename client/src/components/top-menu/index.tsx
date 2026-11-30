import { useEffect, useRef, useState } from "react";
import { Avatar } from "primereact/avatar";
import { Badge } from "primereact/badge";
import { Button } from "primereact/button";
import { InputSwitch } from "primereact/inputswitch";
import { Menubar } from "primereact/menubar";
import { Menu } from "primereact/menu";
import type { MenuItem } from "primereact/menuitem";
import { useNavigate } from "react-router-dom";
import { useAuth } from "@/context/hooks/use-auth";
import { useCart } from "@/context/hooks/use-cart";
import { ROLES, STAFF_ROLES } from "@/commons/roles";

const TopMenu = () => {
  const navigate = useNavigate();
  const profileMenu = useRef<Menu>(null);
  const [darkMode, setDarkMode] = useState<boolean>(() => {
    return localStorage.getItem("theme") === "dark";
  });
  const { authenticated, authenticatedUser, handleLogout, hasPermission } =
    useAuth();
  const { totalItems } = useCart();

  useEffect(() => {
    const themeLink = document.getElementById("theme-link") as HTMLLinkElement;
    themeLink.href = darkMode
      ? "https://unpkg.com/primereact/resources/themes/lara-dark-blue/theme.css"
      : "https://unpkg.com/primereact/resources/themes/lara-light-blue/theme.css";
    localStorage.setItem("theme", darkMode ? "dark" : "light");
  }, [darkMode]);

  const handleLogoutClick = () => {
    handleLogout();
    navigate("/login");
  };

  const isStaff = STAFF_ROLES.some((role) => hasPermission(role));
  const adminOnlyItems: MenuItem[] = hasPermission(ROLES.Admin)
    ? [
        {
          label: "Usuários",
          icon: "pi pi-users",
          command: () => navigate("/admin/users"),
        },
        {
          label: "Categorias",
          icon: "pi pi-tags",
          command: () => navigate("/admin/categories"),
        },
        {
          label: "Produtos",
          icon: "pi pi-box",
          command: () => navigate("/admin/products"),
        },
      ]
    : [];
  const adminItems: MenuItem[] = isStaff
    ? [
        {
          label: "Administração",
          icon: "pi pi-cog",
          items: [
            {
              label: "Painel",
              icon: "pi pi-chart-bar",
              command: () => navigate("/admin/dashboard"),
            },
            {
              label: "Pedidos",
              icon: "pi pi-shopping-bag",
              command: () => navigate("/admin/orders"),
            },
            ...adminOnlyItems,
          ],
        },
      ]
    : [];

  const aiItems: MenuItem[] = authenticated
    ? [
        {
          label: "Inteligência Artificial",
          icon: "pi pi-sparkles",
          items: [
            {
              label: "Gerar música",
              icon: "pi pi-headphones",
              command: () => navigate("/music"),
            },
            {
              label: "Perguntar ao Ollama",
              icon: "pi pi-comments",
              command: () => navigate("/ollama"),
            },
          ],
        },
      ]
    : [];

  const items: MenuItem[] = [...aiItems, ...adminItems];

  const profileItems: MenuItem[] = [
    {
      label: "Meus enderecos",
      icon: "pi pi-map-marker",
      command: () => navigate("/addresses"),
    },
    {
      label: "Meus pedidos",
      icon: "pi pi-receipt",
      command: () => navigate("/orders"),
    },
  ];

  const start = (
    <button className="brand-button" onClick={() => navigate("/products")}>
      <img src="/assets/images/utfpr-logo-nb.png" alt="Logo" height={32} />
      <span>PW44S</span>
    </button>
  );

  const end = (
    <div className="menu-end">
      <div className="theme-toggle">
        <i className="pi pi-sun" />
        <InputSwitch
          checked={darkMode}
          onChange={(event) => setDarkMode(event.value ?? false)}
        />
        <i className="pi pi-moon" />
      </div>

      <Button
        icon="pi pi-shopping-cart"
        text
        rounded
        tooltip="Carrinho"
        onClick={() => navigate("/cart")}
      >
        {totalItems > 0 && <Badge value={totalItems} />}
      </Button>

      {authenticated ? (
        <>
          <span className="user-name">{authenticatedUser?.displayName}</span>
          <Menu model={profileItems} popup ref={profileMenu} />
          <Button
            type="button"
            className="profile-button"
            text
            rounded
            onClick={(event) => profileMenu.current?.toggle(event)}
          >
            <Avatar
              label={authenticatedUser?.displayName?.charAt(0).toUpperCase()}
              shape="circle"
            />
            <i className="pi pi-angle-down" />
          </Button>
          <Button
            icon="pi pi-sign-out"
            text
            rounded
            tooltip="Sair"
            onClick={handleLogoutClick}
          />
        </>
      ) : (
        <div className="auth-actions">
          <Button
            label="Entrar"
            icon="pi pi-sign-in"
            text
            onClick={() => navigate("/login")}
          />
          <Button
            label="Cadastrar"
            icon="pi pi-user-plus"
            onClick={() => navigate("/register")}
          />
        </div>
      )}
    </div>
  );

  return (
    <header className="app-menu">
      <Menubar model={items} start={start} end={end} />
    </header>
  );
};

export default TopMenu;
