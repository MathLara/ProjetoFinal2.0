import { Route, Routes } from "react-router-dom";
import { LoginPage } from "@/pages/login";
import { RegisterPage } from "@/pages/register";
import { HomePage } from "@/pages/home";
import { RequireAuth } from "@/components/require-auth";
import { ROLES, STAFF_ROLES } from "@/commons/roles";
import { AdminDashboardPage } from "@/pages/admin-dashboard";
import { AdminOrderListPage } from "@/pages/admin-order-list";
import { AdminOrderDetailPage } from "@/pages/admin-order-detail";
import { AdminUserListPage } from "@/pages/admin-user-list";
import { Layout } from "@/components/layout";
import { ProductListPage } from "@/pages/product-list";
import { NotFound } from "@/pages/not-found";
import { Unauthorized } from "@/pages/unauthorized";
import { ProductDetailPage } from "@/pages/product-detail";
import { CartPage } from "@/pages/cart";
import { CheckoutPage } from "@/pages/checkout";
import { AddressListPage } from "@/pages/address-list";
import { AddressFormPage } from "@/pages/address-form";
import { OrderListPage } from "@/pages/order-list";
import { MusicFormPage } from "@/pages/music-form";
import { OllamaFormPage } from "@/pages/ollama-form";
import { AdminCategoryListPage } from "@/pages/admin-category-list";
import { AdminCategoryFormPage } from "@/pages/admin-category-form";
import { AdminProductListPage } from "@/pages/admin-product-list";
import { AdminProductFormPage } from "@/pages/admin-product-form";

export function AppRoutes() {
  return (
    <Routes>
      <Route path="/" element={<Layout />}>
        <Route path="login" element={<LoginPage />} />
        <Route path="register" element={<RegisterPage />} />
        <Route path="unauthorized" element={<Unauthorized />} />
        <Route index element={<ProductListPage />} />
        <Route path="/home" element={<HomePage />} />
        <Route path="/products" element={<ProductListPage />} />
        <Route path="/products/:id" element={<ProductDetailPage />} />
        <Route path="/cart" element={<CartPage />} />

        <Route
          element={<RequireAuth allowedRoles={[ROLES.User, ROLES.Admin]} />}
        >
          <Route path="/checkout" element={<CheckoutPage />} />
          <Route path="/orders" element={<OrderListPage />} />
          <Route path="/addresses" element={<AddressListPage />} />
          <Route path="/addresses/new" element={<AddressFormPage />} />
          <Route path="/addresses/:id" element={<AddressFormPage />} />
          <Route path="/music" element={<MusicFormPage />} />
          <Route path="/ollama" element={<OllamaFormPage />} />
        </Route>

        <Route element={<RequireAuth allowedRoles={STAFF_ROLES} />}>
          <Route path="/admin/dashboard" element={<AdminDashboardPage />} />
          <Route path="/admin/orders" element={<AdminOrderListPage />} />
          <Route path="/admin/orders/:id" element={<AdminOrderDetailPage />} />
        </Route>

        <Route element={<RequireAuth allowedRoles={[ROLES.Admin]} />}>
          <Route path="/admin/users" element={<AdminUserListPage />} />
          <Route path="/admin/categories" element={<AdminCategoryListPage />} />
          <Route
            path="/admin/categories/new"
            element={<AdminCategoryFormPage />}
          />
          <Route
            path="/admin/categories/:id"
            element={<AdminCategoryFormPage />}
          />
          <Route path="/admin/products" element={<AdminProductListPage />} />
          <Route
            path="/admin/products/new"
            element={<AdminProductFormPage />}
          />
          <Route
            path="/admin/products/:id"
            element={<AdminProductFormPage />}
          />
        </Route>

        <Route path="*" element={<NotFound />} />
      </Route>
    </Routes>
  );
}
