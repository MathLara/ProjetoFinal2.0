import { useState } from "react";
import { Button } from "primereact/button";
import { Message } from "primereact/message";
import { RadioButton } from "primereact/radiobutton";
import { useNavigate } from "react-router-dom";
import type { PaymentMethod } from "@/commons/types";
import { useCart } from "@/context/hooks/use-cart";

const paymentMethods = [
  { value: "PIX", label: "PIX", icon: "pi pi-qrcode" },
  {
    value: "CARTAO_DE_CREDITO",
    label: "Credito",
    icon: "pi pi-credit-card",
  },
  {
    value: "CARTAO_DE_DEBITO",
    label: "Debito",
    icon: "pi pi-credit-card",
  },
  {
    value: "BOLETO",
    label: "Boleto",
    icon: "pi pi-file",
  },
];

const formatPrice = (price: number) =>
  price.toLocaleString("pt-BR", {
    style: "currency",
    currency: "BRL",
  });

export const CartPage = () => {
  const { items, subtotal, removeItem, updateQuantity, clearCart } = useCart();
  const [paymentMethod, setPaymentMethod] = useState<PaymentMethod>("PIX");
  const navigate = useNavigate();
  const itemCount = items.reduce((total, item) => total + item.quantity, 0);

  const handleFinish = () => {
    sessionStorage.setItem("checkoutPaymentMethod", paymentMethod);
    navigate("/checkout", {
      state: { paymentMethod },
    });
  };

  return (
    <section className="page-shell cart-page">
      <div className="page-header cart-header">
        <div>
          <span className="page-kicker">Minha compra</span>
          <h1>Carrinho</h1>
          <p>Confira os itens e simule a forma de pagamento.</p>
        </div>
        {items.length > 0 && (
          <Button
            label="Limpar carrinho"
            icon="pi pi-trash"
            severity="danger"
            outlined
            className="clear-cart-button"
            onClick={clearCart}
          />
        )}
      </div>

      {items.length === 0 ? (
        <div className="empty-cart">
          <Message severity="info" text="Seu carrinho esta vazio." />
          <Button
            label="Ver produtos"
            icon="pi pi-shopping-bag"
            onClick={() => navigate("/products")}
          />
        </div>
      ) : (
        <div className="cart-layout">
          <div className="cart-panel">
            <div className="cart-panel-title">
              <div>
                <strong>Produtos selecionados</strong>
                <span>
                  {itemCount} {itemCount === 1 ? "item" : "itens"} no carrinho
                </span>
              </div>
              <Button
                label="Adicionar mais"
                icon="pi pi-plus"
                severity="secondary"
                text
                onClick={() => navigate("/products")}
              />
            </div>

            <div className="cart-items">
              {items.map((item) => (
                <article className="cart-item" key={item.product.id}>
                  <div className="cart-product-icon">
                    <i className="pi pi-box" />
                  </div>

                  <div className="cart-product">
                    <strong>{item.product.name}</strong>
                    <span>{item.product.category?.name}</span>
                    <small>{formatPrice(item.product.price)} cada</small>
                  </div>

                  <div className="quantity-control" aria-label="Quantidade">
                    <Button
                      icon="pi pi-minus"
                      severity="secondary"
                      text
                      onClick={() =>
                        updateQuantity(item.product.id!, item.quantity - 1)
                      }
                    />
                    <span>{item.quantity}</span>
                    <Button
                      icon="pi pi-plus"
                      severity="secondary"
                      text
                      onClick={() =>
                        updateQuantity(item.product.id!, item.quantity + 1)
                      }
                    />
                  </div>

                  <div className="cart-item-total">
                    <span>Total</span>
                    <strong>{formatPrice(item.product.price * item.quantity)}</strong>
                  </div>

                  <Button
                    icon="pi pi-times"
                    severity="danger"
                    text
                    rounded
                    tooltip="Remover"
                    className="cart-remove-button"
                    onClick={() => removeItem(item.product.id!)}
                  />
                </article>
              ))}
            </div>
          </div>

          <aside className="cart-summary">
            <div className="summary-header">
              <strong>Resumo</strong>
              <span>Compra simulada</span>
            </div>

            <div className="summary-lines">
              <div>
                <span>Itens</span>
                <strong>{itemCount}</strong>
              </div>
              <div>
                <span>Subtotal</span>
                <strong>{formatPrice(subtotal)}</strong>
              </div>
              <div>
                <span>Frete</span>
                <strong>Nao calculado</strong>
              </div>
            </div>

            <div className="summary-total">
              <span>Total da simulacao</span>
              <strong>{formatPrice(subtotal)}</strong>
            </div>

            <div className="payment-methods">
              <span>Forma de pagamento</span>
              <div className="payment-grid">
                {paymentMethods.map((method) => (
                  <label
                    className={`payment-option ${
                      paymentMethod === method.value ? "is-selected" : ""
                    }`}
                    key={method.value}
                    htmlFor={method.value}
                  >
                    <RadioButton
                      inputId={method.value}
                      name="paymentMethod"
                      value={method.value}
                      checked={paymentMethod === method.value}
                      onChange={(event) => setPaymentMethod(event.value)}
                    />
                    <i className={method.icon} />
                    <span>{method.label}</span>
                  </label>
                ))}
              </div>
            </div>

            <Button
              label="Finalizar compra"
              icon="pi pi-check"
              className="checkout-button"
              onClick={handleFinish}
            />
            <Button
              label="Continuar comprando"
              icon="pi pi-arrow-left"
              severity="secondary"
              outlined
              onClick={() => navigate("/products")}
            />
          </aside>
        </div>
      )}
    </section>
  );
};
