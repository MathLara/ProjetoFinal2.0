import { useEffect, useRef, useState } from "react";
import { Button } from "primereact/button";
import { Column } from "primereact/column";
import { DataTable } from "primereact/datatable";
import { Message } from "primereact/message";
import { ProgressSpinner } from "primereact/progressspinner";
import { Toast } from "primereact/toast";
import { useNavigate } from "react-router-dom";
import { Tag } from "primereact/tag";
import type { IOrder, OrderStatus, PaymentMethod } from "@/commons/types";
import { STATUS_LABELS, STATUS_SEVERITY } from "@/lib/labels";
import OrderService from "@/services/order-service";

const paymentLabels: Record<PaymentMethod, string> = {
  PIX: "PIX",
  CARTAO_DE_CREDITO: "Cartao de credito",
  CARTAO_DE_DEBITO: "Cartao de debito",
  BOLETO: "Boleto",
};

const formatPrice = (price?: number) =>
  (price ?? 0).toLocaleString("pt-BR", {
    style: "currency",
    currency: "BRL",
  });

const formatDate = (date?: string) => {
  if (!date) {
    return "-";
  }

  return new Date(date).toLocaleDateString("pt-BR");
};

const truncateText = (text: string, maxLength = 42) => {
  if (text.length <= maxLength) {
    return text;
  }

  return `${text.slice(0, maxLength - 3)}...`;
};

export const OrderListPage = () => {
  const [orders, setOrders] = useState<IOrder[]>([]);
  const [expandedRows, setExpandedRows] = useState<IOrder[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const toast = useRef<Toast>(null);
  const navigate = useNavigate();

  useEffect(() => {
    loadOrders();
  }, []);

  const loadOrders = async () => {
    setLoading(true);
    setError("");

    const response = await OrderService.findAll();
    if (response.success && Array.isArray(response.data)) {
      setOrders(response.data as IOrder[]);
    } else {
      setOrders([]);
      setError(response.message ?? "Nao foi possivel carregar os pedidos.");
      toast.current?.show({
        severity: "error",
        summary: "Erro",
        detail: "Nao foi possivel carregar os pedidos.",
        life: 3000,
      });
    }

    setLoading(false);
  };

  const itemsTemplate = (order: IOrder) => {
    const totalItems = order.itens?.reduce(
      (total, item) => total + item.quantidade,
      0,
    );
    return totalItems ?? 0;
  };

  const paymentTemplate = (order: IOrder) =>
    paymentLabels[order.formaPagamento] ?? order.formaPagamento;

  const getAddressText = (order: IOrder) => {
    if (!order.endereco) {
      return "-";
    }

    return `${order.endereco.rua}, ${order.endereco.numero}`;
  };

  const productsTemplate = (order: IOrder) => {
    const productNames =
      order.itens
        ?.map((item) => item.produto?.name ?? `Produto ${item.produtoId}`)
        .join(", ") ?? "-";

    return truncateText(productNames);
  };

  const rowExpansionTemplate = (order: IOrder) => (
    <div className="order-products-card">
      <div className="order-details-grid">
        <div>
          <span>Forma de pagamento</span>
          <strong>{paymentTemplate(order)}</strong>
        </div>
        <div>
          <span>Endereco de entrega</span>
          <strong>{getAddressText(order)}</strong>
        </div>
      </div>

      <strong>Produtos do pedido</strong>
      <div className="order-products-list">
        {order.itens?.map((item) => (
          <div className="order-product-item" key={item.id ?? item.produtoId}>
            <div>
              <span>{item.produto?.name ?? `Produto ${item.produtoId}`}</span>
              <small>{item.produto?.category?.name}</small>
            </div>
            <span>{item.quantidade} un</span>
            <strong>
              {formatPrice(
                (item.valor ?? item.produto?.price ?? 0) * item.quantidade,
              )}
            </strong>
          </div>
        ))}
      </div>
    </div>
  );

  return (
    <section className="page-shell">
      <Toast ref={toast} />
      <div className="page-header">
        <div>
          <h1>Pedidos realizados</h1>
          <p>Acompanhe os pedidos finalizados pelo usuario autenticado.</p>
        </div>
        <Button
          label="Comprar novamente"
          icon="pi pi-shopping-bag"
          onClick={() => navigate("/products")}
        />
      </div>

      {loading && (
        <div className="center-state">
          <ProgressSpinner />
          <span>Carregando pedidos...</span>
        </div>
      )}

      {!loading && error && (
        <Message severity="error" text={error} className="w-full" />
      )}

      {!loading && !error && (
        <DataTable
          value={orders}
          stripedRows
          expandedRows={expandedRows}
          onRowToggle={(event) => setExpandedRows(event.data as IOrder[])}
          rowExpansionTemplate={rowExpansionTemplate}
          dataKey="id"
          emptyMessage="Nenhum pedido realizado."
        >
          <Column expander style={{ width: "4rem" }} />
          <Column header="Produtos" body={productsTemplate} />
          <Column header="Itens" body={itemsTemplate} />
          <Column header="Data" body={(order) => formatDate(order.data)} />
        <Column
          header="Situação"
          body={(order: IOrder) => {
            const status = order.status as OrderStatus | undefined;
            return status && STATUS_LABELS[status] ? (
              <Tag severity={STATUS_SEVERITY[status]} value={STATUS_LABELS[status]} />
            ) : (
              "-"
            );
          }}
        />
          <Column
            header="Total"
            body={(order) => formatPrice(order.valorTotal)}
          />
        </DataTable>
      )}
    </section>
  );
};
