import { useRef, useState } from "react";
import { Controller, useForm } from "react-hook-form";
import { Button } from "primereact/button";
import { Card } from "primereact/card";
import { InputText } from "primereact/inputtext";
import { Password } from "primereact/password";
import { Toast } from "primereact/toast";
import { Link, useNavigate } from "react-router-dom";
import type { IUserRegister } from "@/commons/types";
import AuthService from "@/services/auth-service";

export const RegisterPage = () => {
  const {
    control,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<IUserRegister>({
    defaultValues: { username: "", password: "", displayName: "" },
  });
  const [loading, setLoading] = useState(false);
  const navigate = useNavigate();
  const toast = useRef<Toast>(null);

  const onSubmit = async (data: IUserRegister) => {
    setLoading(true);
    const response = await AuthService.signup(data);

    if (response.success) {
      toast.current?.show({
        severity: "success",
        summary: "Sucesso",
        detail:
          "Cadastro realizado! Sua conta ficara inativa ate um administrador ativa-la; voce recebera um e-mail.",
        life: 6000,
      });
      setTimeout(() => navigate("/login"), 4000);
    } else {
      toast.current?.show({
        severity: "error",
        summary: "Erro",
        detail:
          response.message ??
          "Verifique os campos. A senha precisa ter letra maiuscula, minuscula e numero.",
        life: 3500,
      });
    }

    setLoading(false);
  };

  return (
    <section className="page-shell form-page">
      <Toast ref={toast} />
      <Card title="Criar conta">
        <form onSubmit={handleSubmit(onSubmit)} className="p-fluid">
          
          <div className="flex gap-3 mb-3">
            <div className="field flex-1 mb-0">
              <label htmlFor="displayName">Nome de exibicao</label>
              <Controller
                name="displayName"
                control={control}
                rules={{
                  required: "Informe o nome",
                  minLength: { value: 4, message: "Minimo 4 caracteres" },
                  maxLength: { value: 50, message: "Maximo 50 caracteres" },
                }}
                render={({ field }) => <InputText id="displayName" className="w-full" {...field} />}
              />
              {errors.displayName && (
                <small className="p-error block mt-1">{errors.displayName.message}</small>
              )}
            </div>

            <div className="field flex-1 mb-0">
              <label htmlFor="username">E-mail</label>
              <Controller
                name="username"
                control={control}
                rules={{
                  required: "Informe o e-mail",
                  maxLength: { value: 255, message: "Maximo 255 caracteres" },
                  pattern: {
                    value: /^[^\s@]+@[^\s@]+\.[^\s@]+$/,
                    message: "Informe um e-mail valido",
                  },
                }}
                render={({ field }) => <InputText id="username" className="w-full" {...field} />}
              />
              {errors.username && (
                <small className="p-error block mt-1">{errors.username.message}</small>
              )}
            </div>
          </div>

          <div className="field mb-3">
            <label htmlFor="password">Senha</label>
            <Controller
              name="password"
              control={control}
              rules={{
                required: "Informe a senha",
                minLength: { value: 6, message: "Minimo 6 caracteres" },
                maxLength: { value: 20, message: "Maximo 20 caracteres" },
                pattern: {
                  value: /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d).*$/,
                  message: "Use letra maiuscula, minuscula e numero",
                },
              }}
              render={({ field }) => (
                <Password
                  id="password"
                  {...field}
                  toggleMask
                  className="w-full"
                  inputClassName="w-full"
                />
              )}
            />
            {errors.password && (
              <small className="p-error block mt-1">{errors.password.message}</small>
            )}
          </div>

          <div className="form-actions w-full mt-4">
            <Button
              type="submit"
              label="Cadastrar"
              icon="pi pi-user-plus"
              loading={loading || isSubmitting}
              disabled={loading || isSubmitting}
              className="w-full"
            />
          </div>
        </form>
        
        <div className="text-center mt-3">
          <small>
            Ja tem uma conta? <Link to="/login">Fazer login</Link>
          </small>
        </div>
      </Card>
    </section>
  );
};
