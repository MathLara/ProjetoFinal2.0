export interface IUserRegister {
    displayName: string;
    username: string;
    password: string;
}

export interface IResponse {
    status?: number;
    success?: boolean;
    message?: string;
    data?: unknown
}

export interface IUserLogin {
    username: string;
    password: string;
}

export interface Authorities {
  authority: string;
}

export interface AuthenticatedUser {
  displayName: string;
  username: string;
  authorities: Authorities[];
}

export interface AuthenticationResponse {
  token: string;
  user: AuthenticatedUser;
}

export  interface  ICategory {
    id?:  number;
    name:  string;
}

export interface IProduct {
  id?: number;
  name: string;
  description: string;
  price: number;
  category: ICategory;
  imagemUrl?: string;
  imageName?: string;
  contentType?: string;
}

export interface ICartItem {
  product: IProduct;
  quantity: number;
}

export interface IAddress {
  id?: number;
  rua: string;
  numero: string;
  bairro?: string;
  cidade: string;
  estado: string;
  cep: string;
}

export type OrderStatus =
  | "AGUARDANDO_PAGAMENTO"
  | "PAGO"
  | "EM_SEPARACAO"
  | "EM_TRANSPORTE"
  | "ENTREGUE"
  | "CANCELADO";

export type UserProfile = "ADMIN" | "OPERADOR" | "VISUALIZADOR" | "CLIENTE";

export type DocumentType = "NOTA_FISCAL" | "COMPROVANTE_PAGAMENTO" | "OUTRO";

export interface IPage<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface IAdminUser {
  id: number;
  nome: string;
  email: string;
  perfil: UserProfile | null;
  ativo: boolean;
  provider?: string;
}

export interface IOrderSummary {
  id: number;
  data: string;
  status: OrderStatus;
  valorTotal: number;
  clienteId?: number;
  clienteNome?: string;
  clienteEmail?: string;
  codigoRastreio?: string;
}

export interface IOrderDocument {
  id: number;
  tipo: DocumentType;
  nomeArquivo: string;
  contentType: string;
  tamanho: number;
  usuarioNome?: string;
  dataUpload: string;
}

export interface IStatusHistory {
  id: number;
  statusAnterior?: OrderStatus | null;
  statusNovo: OrderStatus;
  observacao?: string | null;
  usuarioNome?: string | null;
  usuarioEmail?: string | null;
  data: string;
}

export interface IOrderDetail extends IOrderSummary {
  formaPagamento: PaymentMethod;
  endereco?: IAddress;
  itens: {
    id: number;
    produtoId?: number;
    produtoNome?: string;
    quantidade: number;
    valorUnitario: number;
    subtotal: number;
  }[];
  documentos: IOrderDocument[];
  historico: IStatusHistory[];
  proximosStatus: OrderStatus[];
}

export interface IChangeStatus {
  status: OrderStatus;
  observacao?: string;
  codigoRastreio?: string;
}

export interface IDashboard {
  totalPedidos: number;
  pedidosPorStatus: Record<OrderStatus, number>;
  valorVendido12Meses: number;
  pedidosVendidos12Meses: number;
  ticketMedio: number;
  vendasMensais: { mes: string; rotulo: string; valor: number; pedidos: number }[];
}

export interface IMusicRequest {
  genre: string;
  theme: string;
}

export interface IMusicResponse {
  title: string;
  music: string;
  genre: string;
  theme: string;
}

export interface IOllamaRequest {
  prompt: string;
}

export type PaymentMethod =
  | "PIX"
  | "CARTAO_DE_CREDITO"
  | "CARTAO_DE_DEBITO"
  | "BOLETO";

export interface IOrderItem {
  id?: number;
  quantidade: number;
  valor?: number;
  produtoId: number;
  produto?: IProduct;
}

export interface IOrder {
  id?: number;
  data?: string;
  valorTotal?: number;
  status?: string;
  formaPagamento: PaymentMethod;
  enderecoId: number;
  endereco?: IAddress;
  itens: IOrderItem[];
}
