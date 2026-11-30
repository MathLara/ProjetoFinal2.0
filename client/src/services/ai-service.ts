import type { IResponse } from "@/commons/types";
import { api } from "@/lib/axios";

const musicURL = "/music";
const ollamaURL = "/ai/ollama";

const getErrorResponse = (err: any): IResponse => {
  const status: number = err.response?.status ?? 0;
  const reasons: Record<number, string> = {
    400: "Dados inválidos. Confira o que foi digitado.",
    401: "Sessão expirada. Entre novamente.",
    503: "O modelo de IA não está disponível. Abra o Ollama e confirme que o modelo llama3.2 foi baixado.",
  };
  return {
    status,
    success: false,
    message: reasons[status] ?? "Não foi possível obter a resposta.",
    data: err.response?.data,
  };
};

const getMusicWithParameters = async (
  genre: string,
  theme: string,
): Promise<IResponse> => {
  try {
    const data = await api.get(`${musicURL}/parameters`, {
      params: { genre, theme },
    });
    return {
      status: data.status,
      success: true,
      message: "Música gerada com sucesso!",
      data: data.data,
    };
  } catch (err: any) {
    return getErrorResponse(err);
  }
};

const askOllama = async (prompt: string): Promise<IResponse> => {
  try {
    const data = await api.get(`${ollamaURL}/ask`, { params: { prompt } });
    return {
      status: data.status,
      success: true,
      message: "Resposta recebida com sucesso!",
      data: data.data,
    };
  } catch (err: any) {
    return getErrorResponse(err);
  }
};

const AIService = {
  getMusicWithParameters,
  askOllama,
};

export default AIService;
