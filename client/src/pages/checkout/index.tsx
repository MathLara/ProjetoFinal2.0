import { useEffect, useRef, useState } from "react";
import { Button } from "primereact/button";
import { Message } from "primereact/message";
import { ProgressSpinner } from "primereact/progressspinner";
import { RadioButton } from "primereact/radiobutton";
import { Toast } from "primereact/toast";
import { useLocation, useNavigate } from "react-router-dom";
import type { IAddress, PaymentMethod } from "@/commons/types";
import AddressService from "@/services/address-service";
import OrderService from "@/services/order-service";
import { useCart } from "@/context/hooks/use-cart";

const freightValue = 0;

const paymentLabels: Record<PaymentMethod, string> = {
  PIX: "PIX",
  CARTAO_DE_CREDITO: "Cartao de credito",
  CARTAO_DE_DEBITO: "Cartao de debito",
  BOLETO: "Boleto",
};

const formatPrice = (price: number) =>
  price.toLocaleString("pt-BR", {
    style: "currency",
    currency: "BRL",
  });

export const CheckoutPage = () => {
  const [addresses, setAddresses] = useState<IAddress[]>([]);
  const [selectedAddressId, setSelectedAddressId] = useState<number>();
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const location = useLocation();
  const navigate = useNavigate();
  const toast = useRef<Toast>(null);
  const { items, subtotal, clearCart } = useCart();
  const selectedPaymentMethod =
    ((location.state as { paymentMethod?: PaymentMethod } | null)
      ?.paymentMethod ??
      (sessionStorage.getItem("checkoutPaymentMethod") as PaymentMethod | null) ??
      "PIX") as PaymentMethod;

  useEffect(() => {
    loadAddresses();
  }, []);

  const loadAddresses = async () => {
    setLoading(true);
    setError("");

    const response = await AddressService.findAll();
    if (response.success && Array.isArray(response.data)) {
      const loadedAddresses = response.data as IAddress[];
      setAddresses(loadedAddresses);
      setSelectedAddressId(loadedAddresses[0]?.id);
    } else {
      setError(response.message ?? "Nao foi possivel carregar os enderecos.");
    }

    setLoading(false);
  };

  const handleFinishOrder = async () => {
    if (!selectedAddressId) {
      toast.current?.show({
        severity: "warn",
        summary: "Endereco",
        detail: "Selecione um endereco para entrega.",
        life: 3000,
      });
      return;
    }

    if (items.length === 0) {
      navigate("/cart");
      return;
    }

    setSaving(true);
    const response = await OrderService.finish({
      formaPagamento: selectedPaymentMethod,
      enderecoId: selectedAddressId,
      itens: items.map((item) => ({
        produtoId: item.product.id!,
        quantidade: item.quantity,
      })),
    });

    if (response.success) {
      clearCart();
      sessionStorage.removeItem("checkoutPaymentMethod");
      toast.current?.show({
        severity: "success",
        summary: "Pedido",
        detail: "Pedido finalizado com sucesso.",
        life: 2500,
      });
      setTimeout(() => navigate("/orders"), 800);
    } else {
      toast.current?.show({
        severity: "error",
        summary: "Erro",
        detail: response.message ?? "Nao foi possivel finalizar o pedido.",
        life: 3500,
      });
    }

    setSaving(false);
  };

  const total = subtotal + freightValue;

  return (
    <section className="page-shell checkout-page">
      <Toast ref={toast} />
      <div className="page-header">
        <div>
          <span className="page-kicker">Finalizacao</span>
          <h1>Finalizar pedido</h1>
          <p>Confirme o pagamento e selecione o endereco de entrega.</p>
        </div>
      </div>

      {items.length === 0 ? (
        <div className="empty-cart">
          <Message severity="info" text="Seu carrinho esta vazio." />
          <Button
            label="Voltar aos produtos"
            icon="pi pi-shopping-bag"
            onClick={() => navigate("/products")}
          />
        </div>
      ) : (
        <div className="checkout-layout">
          <div className="checkout-panel">
            <div className="checkout-section">
              <h2>Forma de pagamento</h2>
              <div className="selected-payment">
                <i className="pi pi-credit-card" />
                <span>{paymentLabels[selectedPaymentMethod]}</span>
              </div>
            </div>

            <div className="checkout-section">
              <div className="checkout-section-header">
                <h2>Endereco de entrega</h2>
                <Button
                  label="Novo endereco"
                  icon="pi pi-plus"
                  text
                  onClick={() => navigate("/addresses/new")}
                />
              </div>

              {loading && (
                <div className="center-state checkout-loading">
                  <ProgressSpinner />
                  <span>Carregando enderecos...</span>
                </div>
              )}

              {!loading && error && (
                <Message severity="error" text={error} className="w-full" />
              )}

              {!loading && !error && addresses.length === 0 && (
                <Message
                  severity="info"
                  text="Cadastre um endereco antes de finalizar o pedido."
                  className="w-full"
                />
              )}

              {!loading && !error && addresses.length > 0 && (
                <div className="address-options">
                  {addresses.map((address) => (
                    <label
                      className={`address-option ${
                        selectedAddressId === address.id ? "is-selected" : ""
                      }`}
                      key={address.id}
                    >
                      <RadioButton
                        inputId={`address-${address.id}`}
                        name="address"
                        value={address.id}
                        checked={selectedAddressId === address.id}
                        onChange={(event) => setSelectedAddressId(event.value)}
                      />
                      <div>
                        <strong>
                          {address.rua}, {address.numero}
                        </strong>
                        <span>
                          {address.bairro ? `${address.bairro}, ` : ""}
                          {address.cidade} - {address.estado}
                        </span>
                        <small>CEP {address.cep}</small>
                      </div>
                    </label>
                  ))}
                </div>
              )}
            </div>
          </div>

          <aside className="cart-summary">
            <div className="summary-header">
              <strong>Resumo do pedido</strong>
              <span>{items.length} produto(s)</span>
            </div>
            <div className="summary-lines">
              <div>
                <span>Subtotal</span>
                <strong>{formatPrice(subtotal)}</strong>
              </div>
              <div>
                <span>Frete simulado</span>
                <strong>{formatPrice(freightValue)}</strong>
              </div>
            </div>
            <div className="summary-total">
              <span>Total</span>
              <strong>{formatPrice(total)}</strong>
            </div>
            <Button
              label="Confirmar pedido"
              icon="pi pi-check"
              className="checkout-button"
              loading={saving}
              disabled={saving || !selectedAddressId}
              onClick={handleFinishOrder}
            />
            <Button
              label="Voltar ao carrinho"
              icon="pi pi-arrow-left"
              severity="secondary"
              outlined
              onClick={() => navigate("/cart")}
            />
          </aside>
        </div>
      )}
    </section>
  );
};
