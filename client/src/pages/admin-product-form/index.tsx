import { useEffect, useMemo, useRef, useState } from "react";
import type { ChangeEvent } from "react";
import { useNavigate, useParams } from "react-router-dom";
import { Controller, useForm } from "react-hook-form";
import { Button } from "primereact/button";
import { Card } from "primereact/card";
import { Dropdown } from "primereact/dropdown";
import { InputNumber } from "primereact/inputnumber";
import { InputText } from "primereact/inputtext";
import { Toast } from "primereact/toast";
import type { ICategory, IProduct } from "@/commons/types";
import CategoryService from "@/services/category-service";
import ProductService from "@/services/product-service";
import { productImageUrl } from "@/lib/product-image";

const ALLOWED_IMAGE_TYPES = ["image/jpeg", "image/png", "image/gif", "image/webp"];
const MAX_IMAGE_SIZE = 5 * 1024 * 1024;

export const AdminProductFormPage = () => {
  const { id } = useParams<{ id: string }>();
  const isEdit = !!id;
  const navigate = useNavigate();
  const toast = useRef<Toast>(null);
  const [loading, setLoading] = useState(false);
  const [categories, setCategories] = useState<ICategory[]>([]);
  const [loaded, setLoaded] = useState<IProduct>();
  const [imageFile, setImageFile] = useState<File | null>(null);
  const [createdId, setCreatedId] = useState<number>();

  const previewUrl = useMemo(
    () => (imageFile ? URL.createObjectURL(imageFile) : undefined),
    [imageFile],
  );
  useEffect(
    () => () => {
      if (previewUrl) URL.revokeObjectURL(previewUrl);
    },
    [previewUrl],
  );
  const currentImage =
    loaded && (loaded.imageName || loaded.imagemUrl)
      ? productImageUrl(loaded)
      : undefined;
  const shownImage = previewUrl ?? currentImage;

  const {
    control,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm<IProduct>({
    defaultValues: { name: "", description: "", price: 0, imagemUrl: "" },
  });

  useEffect(() => {
    const loadData = async () => {
      setLoading(true);

      const categoriesResponse = await CategoryService.findAll();
      if (categoriesResponse.success && Array.isArray(categoriesResponse.data)) {
        setCategories(categoriesResponse.data as ICategory[]);
      }

      if (id) {
        const response = await ProductService.findById(parseInt(id));
        if (response.success && response.data) {
          reset(response.data as IProduct);
          setLoaded(response.data as IProduct);
        } else {
          toast.current?.show({
            severity: "error",
            summary: "Erro",
            detail: "Falha ao carregar o produto.",
            life: 3000,
          });
        }
      }
      setLoading(false);
    };
    loadData();
  }, [id, reset]);

  const handleImageChange = (event: ChangeEvent<HTMLInputElement>) => {
    const file = event.target.files?.[0] ?? null;
    if (file && !ALLOWED_IMAGE_TYPES.includes(file.type)) {
      toast.current?.show({
        severity: "warn",
        summary: "Arquivo inválido",
        detail: "Escolha uma imagem JPEG, PNG, GIF ou WEBP.",
        life: 4000,
      });
      event.target.value = "";
      return;
    }
    if (file && file.size > MAX_IMAGE_SIZE) {
      toast.current?.show({
        severity: "warn",
        summary: "Arquivo muito grande",
        detail: "A imagem deve ter no máximo 5 MB.",
        life: 4000,
      });
      event.target.value = "";
      return;
    }
    setImageFile(file);
  };

  const onSubmit = async (product: IProduct) => {
    setLoading(true);
    const productId = id ? parseInt(id) : createdId;
    const response = await ProductService.save({ ...product, id: productId });

    if (!response.success) {
      setLoading(false);
      toast.current?.show({
        severity: "error",
        summary: "Erro",
        detail: response.message ?? "Não foi possível salvar o produto.",
        life: 3000,
      });
      return;
    }

    const saved = response.data as IProduct;
    if (!id) setCreatedId(saved.id);

    if (imageFile && saved.id) {
      const upload = await ProductService.uploadImage(saved.id, imageFile);
      if (!upload.success) {
        setLoading(false);
        toast.current?.show({
          severity: "warn",
          summary: "Produto salvo, imagem não enviada",
          detail: `${upload.message}. Corrija e salve novamente.`,
          life: 6000,
        });
        return;
      }
    }

    setLoading(false);
    toast.current?.show({
      severity: "success",
      summary: "Sucesso",
      detail: "Produto salvo com sucesso.",
      life: 1500,
    });
    setTimeout(() => navigate("/admin/products"), 1000);
  };

  return (
    <section className="page-shell form-page">
      <Toast ref={toast} />
      <Card title={isEdit ? "Editar produto" : "Novo produto"}>
        <form onSubmit={handleSubmit(onSubmit)} className="p-fluid">
          <div className="field">
            <label htmlFor="name">Nome</label>
            <Controller
              name="name"
              control={control}
              rules={{ required: "Informe o nome" }}
              render={({ field }) => <InputText id="name" {...field} />}
            />
            {errors.name && (
              <small className="p-error block mt-1">{errors.name.message}</small>
            )}
          </div>

          <div className="field">
            <label htmlFor="description">Descrição</label>
            <Controller
              name="description"
              control={control}
              rules={{ required: "Informe a descrição" }}
              render={({ field }) => <InputText id="description" {...field} />}
            />
            {errors.description && (
              <small className="p-error block mt-1">
                {errors.description.message}
              </small>
            )}
          </div>

          <div className="field">
            <label htmlFor="price">Preço</label>
            <Controller
              name="price"
              control={control}
              rules={{
                required: "Informe o preço",
                min: { value: 0.01, message: "O preço deve ser maior que zero" },
              }}
              render={({ field }) => (
                <InputNumber
                  inputId="price"
                  value={field.value}
                  onValueChange={(e) => field.onChange(e.value)}
                  mode="currency"
                  currency="BRL"
                  locale="pt-BR"
                />
              )}
            />
            {errors.price && (
              <small className="p-error block mt-1">{errors.price.message}</small>
            )}
          </div>

          <div className="field">
            <label htmlFor="category">Categoria</label>
            <Controller
              name="category"
              control={control}
              rules={{ required: "Selecione a categoria" }}
              render={({ field }) => (
                <Dropdown
                  inputId="category"
                  value={field.value}
                  onChange={(e) => field.onChange(e.value)}
                  options={categories}
                  optionLabel="name"
                  dataKey="id"
                  placeholder="Selecione uma categoria"
                />
              )}
            />
            {errors.category && (
              <small className="p-error block mt-1">
                {errors.category.message}
              </small>
            )}
          </div>

          <div className="field">
            <label htmlFor="image">Imagem do produto (JPEG, PNG, GIF ou WEBP, até 5 MB)</label>
            <input
              id="image"
              type="file"
              accept="image/jpeg,image/png,image/gif,image/webp"
              onChange={handleImageChange}
              className="block mt-1"
            />
            {shownImage && (
              <img
                src={shownImage}
                alt="Imagem do produto"
                style={{ maxWidth: "200px", maxHeight: "200px", marginTop: "0.75rem", borderRadius: "6px" }}
              />
            )}
          </div>

          <div className="field">
            <label htmlFor="imagemUrl">URL da imagem (opcional, usada se não houver imagem enviada)</label>
            <Controller
              name="imagemUrl"
              control={control}
              render={({ field }) => (
                <InputText id="imagemUrl" {...field} value={field.value ?? ""} />
              )}
            />
          </div>

          <div className="flex justify-content-end gap-2 mt-4">
            <Button
              type="button"
              label="Cancelar"
              severity="secondary"
              onClick={() => navigate("/admin/products")}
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
