import { useEffect, useRef, useState } from "react";
import { Controller, useForm } from "react-hook-form";
import { Button } from "primereact/button";
import { Card } from "primereact/card";
import { InputText } from "primereact/inputtext";
import { Toast } from "primereact/toast";
import { useNavigate, useParams } from "react-router-dom";
import type { IAddress } from "@/commons/types";
import AddressService from "@/services/address-service";

export const AddressFormPage = () => {
  const { id } = useParams<{ id: string }>();
  const isEdit = Boolean(id);
  const navigate = useNavigate();
  const toast = useRef<Toast>(null);
  const [loading, setLoading] = useState(false);
  const {
    control,
    handleSubmit,
    reset,
    formState: { errors, isSubmitting },
  } = useForm<IAddress>({
    defaultValues: {
      rua: "",
      numero: "",
      bairro: "",
      cidade: "",
      estado: "",
      cep: "",
    },
  });

  useEffect(() => {
    const loadAddress = async () => {
      const addressId = Number(id);
      if (!addressId) {
        return;
      }

      setLoading(true);
      const directResponse = await AddressService.findById(addressId);
      if (directResponse.success && directResponse.data) {
        reset(directResponse.data as IAddress);
        setLoading(false);
        return;
      }

      const listResponse = await AddressService.findAll();
      if (listResponse.success && Array.isArray(listResponse.data)) {
        const address = (listResponse.data as IAddress[]).find(
          (item) => item.id === addressId,
        );
        if (address) {
          reset(address);
        }
      }
      setLoading(false);
    };

    loadAddress();
  }, [id, reset]);

  const onSubmit = async (address: IAddress) => {
    setLoading(true);
    const payload = isEdit ? { ...address, id: Number(id) } : address;
    const response = await AddressService.save(payload);

    if (response.success) {
      toast.current?.show({
        severity: "success",
        summary: "Sucesso",
        detail: "Endereco salvo com sucesso.",
        life: 2500,
      });
      setTimeout(() => navigate("/addresses"), 800);
    } else {
      toast.current?.show({
        severity: "error",
        summary: "Erro",
        detail:
          isEdit && (response.status === 404 || response.status === 405)
            ? "O servidor ainda nao possui rota de edicao de enderecos."
            : response.message,
        life: 3500,
      });
    }

    setLoading(false);
  };

  return (
    <section className="page-shell form-page">
      <Toast ref={toast} />
      <Card title={isEdit ? "Editar endereco" : "Novo endereco"}>
        <form onSubmit={handleSubmit(onSubmit)} className="form-grid">
          <div className="field">
            <label htmlFor="rua">Rua</label>
            <Controller
              name="rua"
              control={control}
              rules={{ required: "Informe a rua" }}
              render={({ field }) => <InputText id="rua" {...field} />}
            />
            {errors.rua && <small className="p-error">{errors.rua.message}</small>}
          </div>

          <div className="field">
            <label htmlFor="numero">Numero</label>
            <Controller
              name="numero"
              control={control}
              rules={{ required: "Informe o numero" }}
              render={({ field }) => <InputText id="numero" {...field} />}
            />
            {errors.numero && (
              <small className="p-error">{errors.numero.message}</small>
            )}
          </div>

          <div className="field">
            <label htmlFor="bairro">Bairro</label>
            <Controller
              name="bairro"
              control={control}
              render={({ field }) => <InputText id="bairro" {...field} />}
            />
          </div>

          <div className="field">
            <label htmlFor="cidade">Cidade</label>
            <Controller
              name="cidade"
              control={control}
              rules={{ required: "Informe a cidade" }}
              render={({ field }) => <InputText id="cidade" {...field} />}
            />
            {errors.cidade && (
              <small className="p-error">{errors.cidade.message}</small>
            )}
          </div>

          <div className="field">
            <label htmlFor="estado">Estado</label>
            <Controller
              name="estado"
              control={control}
              rules={{
                required: "Informe o estado",
                minLength: { value: 2, message: "Use a sigla com 2 letras" },
                maxLength: { value: 2, message: "Use a sigla com 2 letras" },
              }}
              render={({ field }) => (
                <InputText
                  id="estado"
                  {...field}
                  onChange={(event) => field.onChange(event.target.value.toUpperCase())}
                />
              )}
            />
            {errors.estado && (
              <small className="p-error">{errors.estado.message}</small>
            )}
          </div>

          <div className="field">
            <label htmlFor="cep">CEP</label>
            <Controller
              name="cep"
              control={control}
              rules={{ required: "Informe o CEP" }}
              render={({ field }) => <InputText id="cep" {...field} />}
            />
            {errors.cep && <small className="p-error">{errors.cep.message}</small>}
          </div>

          <div className="form-actions">
            <Button
              type="button"
              label="Cancelar"
              icon="pi pi-times"
              severity="secondary"
              outlined
              onClick={() => navigate("/addresses")}
            />
            <Button
              type="submit"
              label="Salvar"
              icon="pi pi-check"
              loading={loading || isSubmitting}
              disabled={loading || isSubmitting}
            />
          </div>
        </form>
      </Card>
    </section>
  );
};
