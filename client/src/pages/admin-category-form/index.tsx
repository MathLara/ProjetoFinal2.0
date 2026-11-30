import { useEffect, useRef, useState } from "react";
import { useNavigate, useParams } from "react-router-dom";
import { Controller, useForm } from "react-hook-form";
import { Button } from "primereact/button";
import { Card } from "primereact/card";
import { InputText } from "primereact/inputtext";
import { Toast } from "primereact/toast";
import type { ICategory } from "@/commons/types";
import CategoryService from "@/services/category-service";

export const AdminCategoryFormPage = () => {
  const { id } = useParams<{ id: string }>();
  const isEdit = !!id;
  const navigate = useNavigate();
  const toast = useRef<Toast>(null);
  const [loading, setLoading] = useState(false);

  const {
    control,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm<ICategory>({ defaultValues: { name: "" } });

  useEffect(() => {
    const loadCategory = async () => {
      if (!id) return;
      setLoading(true);
      const response = await CategoryService.findById(parseInt(id));
      if (response.success && response.data) {
        reset(response.data as ICategory);
      } else {
        toast.current?.show({
          severity: "error",
          summary: "Erro",
          detail: "Falha ao carregar a categoria.",
          life: 3000,
        });
      }
      setLoading(false);
    };
    loadCategory();
  }, [id, reset]);

  const onSubmit = async (category: ICategory) => {
    setLoading(true);
    const response = await CategoryService.save(category);
    setLoading(false);

    if (response.success) {
      toast.current?.show({
        severity: "success",
        summary: "Sucesso",
        detail: "Categoria salva com sucesso.",
        life: 1500,
      });
      setTimeout(() => navigate("/admin/categories"), 1000);
    } else {
      toast.current?.show({
        severity: "error",
        summary: "Erro",
        detail: response.message ?? "Não foi possível salvar a categoria.",
        life: 3000,
      });
    }
  };

  return (
    <section className="page-shell form-page">
      <Toast ref={toast} />
      <Card title={isEdit ? "Editar categoria" : "Nova categoria"}>
        <form onSubmit={handleSubmit(onSubmit)} className="p-fluid">
          <div className="field">
            <label htmlFor="name">Nome</label>
            <Controller
              name="name"
              control={control}
              rules={{
                required: "Informe o nome",
                minLength: { value: 2, message: "Mínimo de 2 caracteres" },
                maxLength: { value: 50, message: "Máximo de 50 caracteres" },
              }}
              render={({ field }) => <InputText id="name" {...field} />}
            />
            {errors.name && (
              <small className="p-error block mt-1">{errors.name.message}</small>
            )}
          </div>

          <div className="flex justify-content-end gap-2 mt-4">
            <Button
              type="button"
              label="Cancelar"
              severity="secondary"
              onClick={() => navigate("/admin/categories")}
              disabled={loading}
            />
            <Button
              type="submit"
              label={isEdit ? "Atualizar" : "Salvar"}
              loading={loading}
              disabled={loading}
            />
          </div>
        </form>
      </Card>
    </section>
  );
};
