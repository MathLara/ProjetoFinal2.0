import { useEffect, useRef, useState } from "react";
import { Button } from "primereact/button";
import { Card } from "primereact/card";
import { Dropdown } from "primereact/dropdown";
import { Message } from "primereact/message";
import { ProgressSpinner } from "primereact/progressspinner";
import { Toast } from "primereact/toast";
import type { ICategory, IProduct } from "@/commons/types";
import ProductService from "@/services/product-service";
import CategoryService from "@/services/category-service";
import { useNavigate } from "react-router-dom";
import { useCart } from "@/context/hooks/use-cart";
import { productImageUrl } from "@/lib/product-image";

const formatPrice = (price: number) =>
  price.toLocaleString("pt-BR", {
    style: "currency",
    currency: "BRL",
  });

export const ProductListPage = () => {
  const [products, setProducts] = useState<IProduct[]>([]);
  const [categories, setCategories] = useState<ICategory[]>([]);
  const [selectedCategory, setSelectedCategory] = useState<ICategory | null>(
    null,
  );
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const navigate = useNavigate();
  const toast = useRef<Toast>(null);
  const { addItem } = useCart();

  useEffect(() => {
    loadCategories();
    loadProducts();
  }, []);

  const loadCategories = async () => {
    const response = await CategoryService.findAll();
    if (response.success && Array.isArray(response.data)) {
      setCategories(response.data as ICategory[]);
    }
  };

  const loadProducts = async (categoryId?: number) => {
    setLoading(true);
    setError("");

    const response = categoryId
      ? await ProductService.findByCategory(categoryId)
      : await ProductService.findAll();

    if (response.success && Array.isArray(response.data)) {
      setProducts(response.data as IProduct[]);
    } else {
      setProducts([]);
      setError(response.message ?? "Nao foi possivel carregar os produtos.");
    }

    setLoading(false);
  };

  const handleCategoryChange = (category: ICategory | null) => {
    setSelectedCategory(category);
    loadProducts(category?.id);
  };

  const handleAddToCart = (product: IProduct) => {
    addItem(product);
    toast.current?.show({
      severity: "success",
      summary: "Carrinho",
      detail: "Produto adicionado ao carrinho.",
      life: 1200,
    });
  };

  return ( 
    <section className="page-shell">
      <Toast ref={toast} />

      <div className="page-header">
        <div>
          <h1>Produtos</h1>
          <p>Escolha uma categoria ou veja todos os produtos disponiveis.</p>
        </div>
        <Dropdown
          value={selectedCategory}
          options={categories}
          optionLabel="name"
          placeholder="Todas as categorias"
          showClear
          className="category-filter"
          onChange={(event) => handleCategoryChange(event.value ?? null)}
        />
      </div>

      {loading && (
        <div className="center-state">
          <ProgressSpinner />
          <span>Carregando produtos...</span>
        </div>
      )}

      {!loading && error && (
        <Message severity="error" text={error} className="w-full" />
      )}

      {!loading && !error && products.length === 0 && (
        <Message
          severity="info"
          text="Nenhum produto encontrado para este filtro."
          className="w-full"
        />
      )}

      {!loading && !error && products.length > 0 && (
        <div className="product-grid">
          {products.map((product) => (
            <Card
              key={product.id}
              title={product.name}
              subTitle={product.category?.name}
              className="product-card"
              header={
                <img
                  src={productImageUrl(product)}
                  alt={product.name}
                  className="product-card-image"
                />
              }
            >
              <p>{product.description}</p>
              <strong className="product-price">
                {formatPrice(product.price)}
              </strong>
              <div className="card-actions">
                <Button
                  label="Detalhes"
                  icon="pi pi-search"
                  severity="secondary"
                  outlined
                  onClick={() => navigate(`/products/${product.id}`)}
                />
                <Button
                  label="Adicionar"
                  icon="pi pi-shopping-cart"
                  onClick={() => handleAddToCart(product)}
                />
              </div>
            </Card>
          ))}
        </div>
      )}
    </section>
  );
};
