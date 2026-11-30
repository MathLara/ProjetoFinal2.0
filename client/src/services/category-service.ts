import type { ICategory, IResponse } from "@/commons/types";
import { api } from "@/lib/axios";

const categoryURL = "/categories";

const getErrorResponse = (err: any, message: string): IResponse => ({
  status: err.response?.status ?? 0,
  success: false,
  message,
  data: err.response?.data,
});

const save = async (category: ICategory): Promise<IResponse> => {
  try {
    const request = category.id
      ? api.put(`${categoryURL}/${category.id}`, category)
      : api.post(categoryURL, category);
    const data = await request;
    return {
      status: data.status,
      success: true,
      message: "Categoria salva com sucesso!",
      data: data.data,
    };
  } catch (err: any) {
    return getErrorResponse(err, "Falha ao salvar categoria");
  }
};

const findAll = async (): Promise<IResponse> => {
  try {
    const data = await api.get(categoryURL);
    return {
      status: data.status,
      success: true,
      message: "Lista de categorias carregada com sucesso!",
      data: data.data,
    };
  } catch (err: any) {
    return getErrorResponse(err, "Falha ao carregar a lista de categorias");
  }
};

const remove = async (id: number): Promise<IResponse> => {
  try {
    const data = await api.delete(`${categoryURL}/${id}`);
    return {
      status: data.status,
      success: true,
      message: "Categoria removida com sucesso!",
      data: data.data,
    };
  } catch (err: any) {
    return getErrorResponse(err, "Falha ao remover categoria");
  }
};

const findById = async (id: number): Promise<IResponse> => {
  try {
    const data = await api.get(`${categoryURL}/${id}`);
    return {
      status: data.status,
      success: true,
      message: "Categoria carregada com sucesso!",
      data: data.data,
    };
  } catch (err: any) {
    return getErrorResponse(err, "Falha ao carregar categoria");
  }
};

const CategoryService = {
  save,
  findAll,
  remove,
  findById,
};

export default CategoryService;
