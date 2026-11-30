import type {
  DocumentType,
  IChangeStatus,
  IResponse,
  OrderStatus,
  UserProfile,
} from "@/commons/types";
import { api } from "@/lib/axios";

const errorResponse = (err: any, fallback: string): IResponse => ({
  status: err.response?.status ?? 0,
  success: false,
  message: err.response?.data?.message ?? fallback,
  data: err.response?.data,
});

const ok = (status: number, data: unknown): IResponse => ({
  status,
  success: true,
  data: data as object,
});

const ORDER_SORT: Record<string, string> = {
  id: "id",
  data: "data",
  status: "status",
  valorTotal: "valor",
  clienteNome: "cliente",
};
const USER_SORT: Record<string, string> = {
  id: "id",
  nome: "nome",
  email: "email",
  ativo: "ativo",
};

interface PageParams {
  page: number;
  size: number;
  sortField?: string;
  sortOrder?: number | null;
}

const pageQuery = (p: PageParams, map: Record<string, string>) => {
  const params: Record<string, string | number> = { page: p.page, size: p.size };
  const field = p.sortField ? map[p.sortField] : undefined;
  if (field) {
    params.sort = `${field},${p.sortOrder === -1 ? "desc" : "asc"}`;
  }
  return params;
};

const getDashboard = async (): Promise<IResponse> => {
  try {
    const r = await api.get("/admin/dashboard");
    return ok(r.status, r.data);
  } catch (err: any) {
    return errorResponse(err, "Não foi possível carregar o painel.");
  }
};

export interface OrderFilters extends PageParams {
  status?: OrderStatus | null;
  cliente?: string;
  dataInicio?: string;
  dataFim?: string;
}

const listOrders = async (f: OrderFilters): Promise<IResponse> => {
  try {
    const params: Record<string, string | number> = pageQuery(f, ORDER_SORT);
    if (f.status) params.status = f.status;
    if (f.cliente?.trim()) params.cliente = f.cliente.trim();
    if (f.dataInicio) params.dataInicio = f.dataInicio;
    if (f.dataFim) params.dataFim = f.dataFim;
    const r = await api.get("/admin/pedidos", { params });
    return ok(r.status, r.data);
  } catch (err: any) {
    return errorResponse(err, "Não foi possível carregar os pedidos.");
  }
};

const getOrder = async (id: number): Promise<IResponse> => {
  try {
    const r = await api.get(`/admin/pedidos/${id}`);
    return ok(r.status, r.data);
  } catch (err: any) {
    return errorResponse(err, "Não foi possível carregar o pedido.");
  }
};

const changeOrderStatus = async (
  id: number,
  body: IChangeStatus,
): Promise<IResponse> => {
  try {
    const r = await api.put(`/admin/pedidos/${id}/status`, body);
    return ok(r.status, r.data);
  } catch (err: any) {
    return errorResponse(err, "Não foi possível alterar o status.");
  }
};

const uploadDocument = async (
  orderId: number,
  tipo: DocumentType,
  file: File,
): Promise<IResponse> => {
  try {
    const form = new FormData();
    form.append("tipo", tipo);
    form.append("arquivo", file);
    const r = await api.post(`/admin/pedidos/${orderId}/documentos`, form);
    return ok(r.status, r.data);
  } catch (err: any) {
    return errorResponse(err, "Não foi possível anexar o documento.");
  }
};

const openDocument = async (
  orderId: number,
  documentId: number,
  fileName: string,
  view: boolean,
): Promise<IResponse> => {
  try {
    const r = await api.get(
      `/admin/pedidos/${orderId}/documentos/${documentId}/arquivo`,
      { responseType: "blob", params: { visualizar: view } },
    );
    const url = URL.createObjectURL(r.data as Blob);
    if (view) {
      window.open(url, "_blank", "noopener");
    } else {
      const link = document.createElement("a");
      link.href = url;
      link.download = fileName;
      link.click();
    }
    setTimeout(() => URL.revokeObjectURL(url), 60_000);
    return ok(r.status, null);
  } catch (err: any) {
    return {
      status: err.response?.status ?? 0,
      success: false,
      message: "Não foi possível abrir o documento.",
    };
  }
};

export interface UserFilters extends PageParams {
  busca?: string;
  ativo?: boolean | null;
}

const listUsers = async (f: UserFilters): Promise<IResponse> => {
  try {
    const params: Record<string, string | number | boolean> = pageQuery(f, USER_SORT);
    if (f.busca?.trim()) params.busca = f.busca.trim();
    if (f.ativo !== null && f.ativo !== undefined) params.ativo = f.ativo;
    const r = await api.get("/admin/usuarios", { params });
    return ok(r.status, r.data);
  } catch (err: any) {
    return errorResponse(err, "Não foi possível carregar os usuários.");
  }
};

const setUserActive = async (id: number, ativo: boolean): Promise<IResponse> => {
  try {
    const r = await api.put(`/admin/usuarios/${id}/ativo`, { ativo });
    return ok(r.status, r.data);
  } catch (err: any) {
    return errorResponse(err, "Não foi possível alterar o usuário.");
  }
};

const setUserProfile = async (id: number, perfil: UserProfile): Promise<IResponse> => {
  try {
    const r = await api.put(`/admin/usuarios/${id}/perfil`, { perfil });
    return ok(r.status, r.data);
  } catch (err: any) {
    return errorResponse(err, "Não foi possível alterar o perfil.");
  }
};

const AdminService = {
  getDashboard,
  listOrders,
  getOrder,
  changeOrderStatus,
  uploadDocument,
  openDocument,
  listUsers,
  setUserActive,
  setUserProfile,
};

export default AdminService;
