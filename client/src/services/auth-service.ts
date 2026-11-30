import type { IUserLogin, IUserRegister, IResponse } from "@/commons/types";
import { api } from "@/lib/axios";

const getErrorResponse = (err: any, message: string): IResponse => ({
  status: err.response?.status ?? 0,
  success: false,
  message,
  data: err.response?.data,
});

const signup = async (user: IUserRegister): Promise<IResponse> => {
  try {
    const data = await api.post("/users", user);
    return {
      status: data.status,
      success: true,
      message: "Usuario cadastrado com sucesso",
      data: data.data,
    };
  } catch (err: any) {
    const status = err.response?.status;
    if (status === 409) {
      return getErrorResponse(err, err.response.data?.message ?? "E-mail ja cadastrado");
    }
    if (status === 400) {
      return getErrorResponse(
        err,
        "Verifique os campos: o e-mail deve ser valido e a senha precisa ter letra maiuscula, minuscula e numero.",
      );
    }
    return getErrorResponse(err, "Usuario nao pode ser cadastrado");
  }
};

const login = async (user: IUserLogin): Promise<IResponse> => {
  try {
    const data = await api.post("/login", user);
    return {
      status: data.status,
      success: true,
      message: "Login bem-sucedido",
      data: data.data,
    };
  } catch (err: any) {
    return getErrorResponse(
      err,
      err.response?.data?.message ?? "Usuario ou senha invalidos",
    );
  }
};

const loginWithGoogle = async (idToken: string): Promise<IResponse> => {
  try {
    const data = await api.post("/auth-social", null, {
      headers: { "Auth-Id-Token": `Bearer ${idToken}` },
    });
    return {
      status: data.status,
      success: true,
      message: "Login bem-sucedido",
      data: data.data,
    };
  } catch (err: any) {
    return getErrorResponse(
      err,
      err.response?.data?.message ?? "Nao foi possivel entrar com o Google",
    );
  }
};

const AuthService = {
  signup,
  login,
  loginWithGoogle,
};

export default AuthService;
