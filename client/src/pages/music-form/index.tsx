import { useRef, useState } from "react";
import { Controller, useForm } from "react-hook-form";
import { Button } from "primereact/button";
import { Card } from "primereact/card";
import { InputText } from "primereact/inputtext";
import { Toast } from "primereact/toast";
import type { IMusicRequest, IMusicResponse } from "@/commons/types";
import AIService from "@/services/ai-service";

export const MusicFormPage = () => {
  const {
    control,
    handleSubmit,
    formState: { errors },
  } = useForm<IMusicRequest>({ defaultValues: { genre: "", theme: "" } });
  const toast = useRef<Toast>(null);
  const [loading, setLoading] = useState(false);
  const [music, setMusic] = useState<IMusicResponse>();

  const onSubmit = async (data: IMusicRequest) => {
    setMusic(undefined);
    setLoading(true);
    const response = await AIService.getMusicWithParameters(
      data.genre,
      data.theme,
    );
    setLoading(false);

    if (response.success && response.data) {
      setMusic(response.data as IMusicResponse);
    } else {
      toast.current?.show({
        severity: "error",
        summary: "Erro",
        detail: response.message,
        life: 5000,
      });
    }
  };

  return (
    <section className="page-shell form-page">
      <Toast ref={toast} />
      <Card title="Gerador de músicas (IA)">
        <form onSubmit={handleSubmit(onSubmit)} className="p-fluid">
          <div className="field">
            <label htmlFor="genre">Gênero</label>
            <Controller
              name="genre"
              control={control}
              rules={{
                required: "Informe o gênero",
                maxLength: { value: 60, message: "Máximo de 60 caracteres" },
              }}
              render={({ field }) => (
                <InputText id="genre" placeholder="Ex.: rock" {...field} />
              )}
            />
            {errors.genre && (
              <small className="p-error block mt-1">{errors.genre.message}</small>
            )}
          </div>

          <div className="field">
            <label htmlFor="theme">Tema</label>
            <Controller
              name="theme"
              control={control}
              rules={{
                required: "Informe o tema",
                maxLength: { value: 120, message: "Máximo de 120 caracteres" },
              }}
              render={({ field }) => (
                <InputText id="theme" placeholder="Ex.: café e bugs" {...field} />
              )}
            />
            {errors.theme && (
              <small className="p-error block mt-1">{errors.theme.message}</small>
            )}
          </div>

          <Button
            type="submit"
            label={loading ? "Gerando..." : "Gerar música"}
            icon="pi pi-sparkles"
            loading={loading}
            disabled={loading}
            className="mt-2"
          />
          {loading && (
            <small className="block mt-2 text-color-secondary">
              O modelo roda no seu computador: a primeira resposta pode levar
              alguns minutos.
            </small>
          )}
        </form>
      </Card>

      {music && (
        <Card title={music.title} subTitle={`${music.genre} • ${music.theme}`} className="mt-4">
          <pre style={{ whiteSpace: "pre-wrap", fontFamily: "inherit", margin: 0 }}>
            {music.music}
          </pre>
        </Card>
      )}
    </section>
  );
};
