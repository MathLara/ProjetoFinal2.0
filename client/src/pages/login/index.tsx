import { useRef, useState } from "react";
import { Controller, useForm } from "react-hook-form";
import { Button } from "primereact/button";
import { Card } from "primereact/card";
import { InputText } from "primereact/inputtext";
import { Password } from "primereact/password";
import { Toast } from "primereact/toast";
import { Link, useLocation, useNavigate } from "react-router-dom";
import { GoogleLogin } from "@react-oauth/google";
import type { CredentialResponse } from "@react-oauth/google";
import type { AuthenticationResponse, IUserLogin } from "@/commons/types";
import AuthService from "@/services/auth-service";
import { useAuth } from "@/context/hooks/use-auth";
import { STAFF_ROLES } from "@/commons/roles";

const homeFor = (auth: AuthenticationResponse) =>
  auth.user.authorities.some((a) => STAFF_ROLES.includes(a.authority))
    ? "/admin/dashboard"
    : "/products";

export const LoginPage = () => {
  const {
    control,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<IUserLogin>({ defaultValues: { username: "", password: "" } });
  const navigate = useNavigate();
  const location = useLocation();
  const toast = useRef<Toast>(null);
  const [loading, setLoading] = useState(false);
  const { handleLogin } = useAuth();

  const googleEnabled = Boolean(import.meta.env.VITE_GOOGLE_CLIENT_ID);

  const onGoogleSuccess = async (credentialResponse: CredentialResponse) => {
    if (!credentialResponse.credential) {
      toast.current?.show({
        severity: "error",
        summary: "Erro",
        detail: "O Google não retornou as credenciais.",
        life: 3000,
      });
      return;
    }

    setLoading(true);
    const response = await AuthService.loginWithGoogle(
      credentialResponse.credential,
    );

    if (response.success && response.data) {
      await handleLogin(response.data as AuthenticationResponse);
      toast.current?.show({
        severity: "success",
        summary: "Sucesso",
        detail: "Login efetuado com sucesso.",
        life: 1000,
      });
      setTimeout(() => {
        const state = location.state as { from?: { pathname?: string } } | null;
        navigate(
          state?.from?.pathname ?? homeFor(response.data as AuthenticationResponse),
          { replace: true },
        );
      }, 1000);
    } else {
      toast.current?.show({
        severity: "error",
        summary: "Erro",
        detail: response.message ?? "Falha ao entrar com o Google.",
        life: 4000,
      });
      setLoading(false);
    }
  };

  const onSubmit = async (userLogin: IUserLogin) => {
    setLoading(true);
    const response = await AuthService.login(userLogin);

    if (response.success && response.data) {
      await handleLogin(response.data as AuthenticationResponse);
      
      toast.current?.show({
        severity: "success",
        summary: "Sucesso",
        detail: "Login efetuado com sucesso.",
        life: 1000,
      });

      setTimeout(() => {
        const state = location.state as { from?: { pathname?: string } } | null;
        navigate(
          state?.from?.pathname ?? homeFor(response.data as AuthenticationResponse),
          { replace: true },
        );
      }, 1000); 

    } else {
      toast.current?.show({
        severity: "error",
        summary: "Erro",
        detail: response.message ?? "Falha ao efetuar login.",
        life: 5000,
      });
      setLoading(false);
    }
  };

  return (
    <section className="page-shell form-page">
      <Toast ref={toast} />
      <Card title="Login">
        <form onSubmit={handleSubmit(onSubmit)} className="p-fluid">
          
          <div className="flex gap-3 mb-3">
            <div className="field flex-1 mb-0">
              <label htmlFor="username">E-mail</label>
              <Controller
                name="username"
                control={control}
                rules={{ required: "Informe o e-mail" }}
                render={({ field }) => (
                  <InputText id="username" className="w-full" {...field} />
                )}
              />
              {errors.username && (
                <small className="p-error block mt-1">{errors.username.message}</small>
              )}
            </div>

            <div className="field flex-1 mb-0">
              <label htmlFor="password">Senha</label>
              <Controller
                name="password"
                control={control}
                rules={{ required: "Informe a senha" }}
                render={({ field }) => (
                  <Password
                    id="password"
                    {...field}
                    toggleMask
                    feedback={false}
                    className="w-full"
                    inputClassName="w-full"
                  />
                )}
              />
              {errors.password && (
                <small className="p-error block mt-1">{errors.password.message}</small>
              )}
            </div>
          </div>

          <div className="form-actions w-full mt-4" style={{ gridColumn: '1 / -1' }}>
            <Button
              type="submit"
              label="Entrar"
              loading={loading || isSubmitting}
              disabled={loading || isSubmitting}
              className="w-full"
            />
          </div>
        </form>

        {googleEnabled && (
          <div className="flex flex-column align-items-center gap-2 mt-4">
            <small className="text-color-secondary">ou</small>
            <GoogleLogin
              locale="pt-BR"
              onSuccess={onGoogleSuccess}
              onError={() =>
                toast.current?.show({
                  severity: "error",
                  summary: "Erro",
                  detail: "Falha ao efetuar autenticação com o Google.",
                  life: 3000,
                })
              }
            />
          </div>
        )}

        <div className="text-center mt-3">
          <small>
            Nao tem uma conta? <Link to="/register">Criar conta</Link>
          </small>
        </div>
      </Card>
    </section>
  );
};
