import type { IOrder, IResponse } from "@/commons/types";
import { api } from "@/lib/axios";

const orderURL = "/pedidos";

const getErrorResponse = (err: any, message: string): IResponse => ({
  status: err.response?.status ?? 0,
  success: false,
  message,
  data: err.response?.data,
});

const findAll = async (): Promise<IResponse> => {
  try {
    const data = await api.get(orderURL);
    return {
      status: data.status,
      success: true,
      message: "Pedidos carregados com sucesso!",
      data: data.data,
    };
  } catch (err: any) {
    return getErrorResponse(err, "Falha ao carregar pedidos");
  }
};

const finish = async (order: IOrder): Promise<IResponse> => {
  try {
    const data = await api.post(orderURL, order);
    return {
      status: data.status,
      success: true,
      message: "Pedido finalizado com sucesso!",
      data: data.data,
    };
  } catch (err: any) {
    return getErrorResponse(err, "Falha ao finalizar pedido");
  }
};

const OrderService = {
  findAll,
  finish,
};

export default OrderService;
