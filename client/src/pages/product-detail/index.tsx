import { useEffect, useRef, useState } from "react";
import { Button } from "primereact/button";
import { Message } from "primereact/message";
import { ProgressSpinner } from "primereact/progressspinner";
import { Toast } from "primereact/toast";
import { useNavigate, useParams } from "react-router-dom";
import type { IProduct } from "@/commons/types";
import ProductService from "@/services/product-service";
import { useCart } from "@/context/hooks/use-cart";
import { productImageUrl } from "@/lib/product-image";

const formatPrice = (price: number) =>
  price.toLocaleString("pt-BR", {
    style: "currency",
    currency: "BRL",
  });

export const ProductDetailPage = () => {
  const { id } = useParams<{ id: string }>();
  const [product, setProduct] = useState<IProduct>();
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const navigate = useNavigate();
  const toast = useRef<Toast>(null);
  const { addItem } = useCart();

  useEffect(() => {
    const loadProduct = async () => {
      const productId = Number(id);

      if (!productId) {
        setError("Produto invalido.");
        setLoading(false);
        return;
      }

      const response = await ProductService.findById(productId);
      if (response.success && response.data) {
        setProduct(response.data as IProduct);
      } else {
        setError(response.message ?? "Nao foi possivel carregar o produto.");
      }

      setLoading(false);
    };

    loadProduct();
  }, [id]);

  const handleAddToCart = () => {
    if (!product) {
      return;
    }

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

      {loading && (
        <div className="center-state">
          <ProgressSpinner />
          <span>Carregando produto...</span>
        </div>
      )}

      {!loading && error && (
        <Message severity="error" text={error} className="w-full" />
      )}

      {!loading && product && (
        <div className="detail-card">
          <div className="detail-layout">
            <div className="product-media">
              <img
                src={productImageUrl(product)}
                alt={product.name}
              />
            </div>

            <div className="detail-content">
              <div className="detail-topbar">
                <Button
                  label="Voltar"
                  icon="pi pi-arrow-left"
                  className="p-button-text"
                  onClick={() => navigate("/products")}
                />
                <span className="category-chip">{product.category?.name}</span>
              </div>

              <div className="detail-main">
                <h1>{product.name}</h1>
                <p>{product.description}</p>
              </div>

              <div className="detail-footer">
                <strong className="detail-price">{formatPrice(product.price)}</strong>
                <Button
                  label="Adicionar ao carrinho"
                  icon="pi pi-shopping-cart"
                  className="detail-button"
                  onClick={handleAddToCart}
                />
              </div>
            </div>
          </div>
        </div>
      )}
    </section>
  );
};
