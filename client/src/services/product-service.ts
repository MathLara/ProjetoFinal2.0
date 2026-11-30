import type { IProduct, IResponse } from "@/commons/types";
import { api } from "@/lib/axios";

const productURL = "/products";

const getErrorResponse = (err: any, message: string): IResponse => ({
  status: err.response?.status ?? 0,
  success: false,
  message,
  data: err.response?.data,
});

const save = async (product: IProduct): Promise<IResponse> => {
  try {
    const request = product.id
      ? api.put(productURL, product)
      : api.post(productURL, product);
    const data = await request;
    return {
      status: data.status,
      success: true,
      message: "Produto salvo com sucesso!",
      data: data.data,
    };
  } catch (err: any) {
    return getErrorResponse(err, "Falha ao salvar produto");
  }
};

const findAll = async (): Promise<IResponse> => {
  try {
    const data = await api.get(productURL);
    return {
      status: data.status,
      success: true,
      message: "Lista de produtos carregada com sucesso!",
      data: data.data,
    };
  } catch (err: any) {
    return getErrorResponse(err, "Falha ao carregar a lista de produtos");
  }
};

const findByCategory = async (categoryId: number): Promise<IResponse> => {
  try {
    const data = await api.get(`${productURL}/category/${categoryId}`);
    return {
      status: data.status,
      success: true,
      message: "Produtos da categoria carregados com sucesso!",
      data: data.data,
    };
  } catch (err: any) {
    return getErrorResponse(err, "Falha ao filtrar produtos por categoria");
  }
};

const remove = async (id: number): Promise<IResponse> => {
  try {
    const data = await api.delete(`${productURL}/${id}`);
    return {
      status: data.status,
      success: true,
      message: "Produto removido com sucesso!",
      data: data.data,
    };
  } catch (err: any) {
    return getErrorResponse(err, "Falha ao remover o produto");
  }
};

const findById = async (id: number): Promise<IResponse> => {
  try {
    const data = await api.get(`${productURL}/${id}`);
    return {
      status: data.status,
      success: true,
      message: "Produto carregado com sucesso!",
      data: data.data,
    };
  } catch (err: any) {
    return getErrorResponse(err, "Falha ao carregar o produto");
  }
};

const uploadImage = async (id: number, file: File): Promise<IResponse> => {
  try {
    const formData = new FormData();
    formData.append("image", file);
    const data = await api.post(`${productURL}/${id}/image`, formData);
    return {
      status: data.status,
      success: true,
      message: "Imagem enviada com sucesso!",
      data: data.data,
    };
  } catch (err: any) {
    const reasons: Record<number, string> = {
      400: "envie uma imagem JPEG, PNG, GIF ou WEBP",
      403: "você não tem permissão para enviar imagens",
      413: "a imagem excede 5 MB",
      503: "o armazenamento de imagens está indisponível",
    };
    return getErrorResponse(
      err,
      reasons[err.response?.status] ?? "falha ao enviar a imagem",
    );
  }
};

const ProductService = {
  save,
  findAll,
  findByCategory,
  remove,
  findById,
  uploadImage,
};

export default ProductService;
