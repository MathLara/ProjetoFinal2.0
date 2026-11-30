import type { IAddress, IResponse } from "@/commons/types";
import { api } from "@/lib/axios";

const addressURL = "/enderecos";

const getErrorResponse = (err: any, message: string): IResponse => ({
  status: err.response?.status ?? 0,
  success: false,
  message,
  data: err.response?.data,
});

const findAll = async (): Promise<IResponse> => {
  try {
    const data = await api.get(addressURL);
    return {
      status: data.status,
      success: true,
      message: "Enderecos carregados com sucesso!",
      data: data.data,
    };
  } catch (err: any) {
    return getErrorResponse(err, "Falha ao carregar enderecos");
  }
};

const findById = async (id: number): Promise<IResponse> => {
  try {
    const data = await api.get(`${addressURL}/${id}`);
    return {
      status: data.status,
      success: true,
      message: "Endereco carregado com sucesso!",
      data: data.data,
    };
  } catch (err: any) {
    return getErrorResponse(err, "Falha ao carregar endereco");
  }
};

const save = async (address: IAddress): Promise<IResponse> => {
  try {
    const request = address.id
      ? api.put(`${addressURL}/${address.id}`, address)
      : api.post(addressURL, address);
    const data = await request;
    return {
      status: data.status,
      success: true,
      message: "Endereco salvo com sucesso!",
      data: data.data,
    };
  } catch (err: any) {
    return getErrorResponse(err, "Falha ao salvar endereco");
  }
};

const remove = async (id: number): Promise<IResponse> => {
  try {
    const data = await api.delete(`${addressURL}/${id}`);
    return {
      status: data.status,
      success: true,
      message: "Endereco removido com sucesso!",
      data: data.data,
    };
  } catch (err: any) {
    return getErrorResponse(err, "Falha ao remover endereco");
  }
};

const AddressService = {
  findAll,
  findById,
  save,
  remove,
};

export default AddressService;
