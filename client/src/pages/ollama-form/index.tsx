import { useRef, useState } from "react";
import { Controller, useForm } from "react-hook-form";
import { Button } from "primereact/button";
import { Card } from "primereact/card";
import { InputTextarea } from "primereact/inputtextarea";
import { Toast } from "primereact/toast";
import type { IOllamaRequest } from "@/commons/types";
import AIService from "@/services/ai-service";

const DEFAULT_PROMPT = "Responda em uma frase: o que é Spring Boot?";

export const OllamaFormPage = () => {
  const {
    control,
    handleSubmit,
    formState: { errors },
  } = useForm<IOllamaRequest>({ defaultValues: { prompt: DEFAULT_PROMPT } });
  const toast = useRef<Toast>(null);
  const [loading, setLoading] = useState(false);
  const [answer, setAnswer] = useState<string>();

  const onSubmit = async (data: IOllamaRequest) => {
    setAnswer(undefined);
    setLoading(true);
    const response = await AIService.askOllama(data.prompt);
    setLoading(false);

    if (response.success && response.data !== undefined) {
      setAnswer(
        typeof response.data === "string"
          ? response.data
          : JSON.stringify(response.data),
      );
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
      <Card title="Consulta ao Ollama (modelo local)">
        <form onSubmit={handleSubmit(onSubmit)} className="p-fluid">
          <div className="field">
            <label htmlFor="prompt">Pergunta</label>
            <Controller
              name="prompt"
              control={control}
              rules={{
                required: "Digite a pergunta",
                maxLength: { value: 1000, message: "Máximo de 1000 caracteres" },
              }}
              render={({ field }) => (
                <InputTextarea
                  id="prompt"
                  rows={5}
                  autoResize
                  placeholder="Digite a pergunta ou instrução para o modelo"
                  {...field}
                />
              )}
            />
            {errors.prompt && (
              <small className="p-error block mt-1">{errors.prompt.message}</small>
            )}
          </div>

          <Button
            type="submit"
            label={loading ? "Consultando..." : "Perguntar"}
            icon="pi pi-comments"
            loading={loading}
            disabled={loading}
          />
          {loading && (
            <small className="block mt-2 text-color-secondary">
              O modelo roda no seu computador: a primeira resposta pode levar
              alguns minutos.
            </small>
          )}
        </form>
      </Card>

      {answer && (
        <Card title="Resposta" className="mt-4">
          <pre style={{ whiteSpace: "pre-wrap", fontFamily: "inherit", margin: 0 }}>
            {answer}
          </pre>
        </Card>
      )}
    </section>
  );
};
