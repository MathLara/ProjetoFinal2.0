import type {
  DocumentType,
  OrderStatus,
  PaymentMethod,
  UserProfile,
} from "@/commons/types";

export const STATUS_LABELS: Record<OrderStatus, string> = {
  AGUARDANDO_PAGAMENTO: "Aguardando pagamento",
  PAGO: "Pago",
  EM_SEPARACAO: "Em separação",
  EM_TRANSPORTE: "Em transporte",
  ENTREGUE: "Entregue",
  CANCELADO: "Cancelado",
};

export const STATUS_SEVERITY: Record<
  OrderStatus,
  "success" | "info" | "warning" | "danger"
> = {
  AGUARDANDO_PAGAMENTO: "warning",
  PAGO: "info",
  EM_SEPARACAO: "info",
  EM_TRANSPORTE: "info",
  ENTREGUE: "success",
  CANCELADO: "danger",
};

export const STATUS_ORDER: OrderStatus[] = [
  "AGUARDANDO_PAGAMENTO",
  "PAGO",
  "EM_SEPARACAO",
  "EM_TRANSPORTE",
  "ENTREGUE",
  "CANCELADO",
];

export const PROFILE_LABELS: Record<UserProfile, string> = {
  ADMIN: "Administrador",
  OPERADOR: "Operador",
  VISUALIZADOR: "Visualizador",
  CLIENTE: "Cliente",
};

export const DOCUMENT_LABELS: Record<DocumentType, string> = {
  NOTA_FISCAL: "Nota fiscal",
  COMPROVANTE_PAGAMENTO: "Comprovante de pagamento",
  OUTRO: "Outro documento",
};

export const PAYMENT_LABELS: Record<PaymentMethod, string> = {
  PIX: "PIX",
  CARTAO_DE_CREDITO: "Cartão de crédito",
  CARTAO_DE_DEBITO: "Cartão de débito",
  BOLETO: "Boleto",
};

export const formatCurrency = (value?: number | null) =>
  (value ?? 0).toLocaleString("pt-BR", { style: "currency", currency: "BRL" });

export const formatDateTime = (value?: string | null) =>
  value ? new Date(value).toLocaleString("pt-BR") : "-";

export const formatDate = (value?: string | null) =>
  value ? new Date(value).toLocaleDateString("pt-BR") : "-";

export const formatBytes = (bytes: number) =>
  bytes < 1024 * 1024
    ? `${(bytes / 1024).toFixed(1)} KB`
    : `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
