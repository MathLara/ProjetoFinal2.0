import { useEffect, useRef, useState } from "react";
import type { ChangeEvent } from "react";
import { useNavigate, useParams } from "react-router-dom";
import { Button } from "primereact/button";
import { Card } from "primereact/card";
import { Column } from "primereact/column";
import { DataTable } from "primereact/datatable";
import { Dropdown } from "primereact/dropdown";
import { InputText } from "primereact/inputtext";
import { InputTextarea } from "primereact/inputtextarea";
import { Message } from "primereact/message";
import { ProgressSpinner } from "primereact/progressspinner";
import { Tag } from "primereact/tag";
import { Toast } from "primereact/toast";
import type {
  DocumentType,
  IOrderDetail,
  IOrderDocument,
  IStatusHistory,
  OrderStatus,
} from "@/commons/types";
import { EDITOR_ROLES } from "@/commons/roles";
import { useAuth } from "@/context/hooks/use-auth";
import AdminService from "@/services/admin-service";
import {
  DOCUMENT_LABELS,
  PAYMENT_LABELS,
  STATUS_LABELS,
  STATUS_SEVERITY,
  formatBytes,
  formatCurrency,
  formatDateTime,
} from "@/lib/labels";

const ACCEPTED_TYPES = ["application/pdf", "image/jpeg", "image/png"];
const MAX_FILE_SIZE = 5 * 1024 * 1024;

const documentOptions = (Object.keys(DOCUMENT_LABELS) as DocumentType[]).map((t) => ({
  label: DOCUMENT_LABELS[t],
  value: t,
}));

const StatusTag = ({ status }: { status?: OrderStatus | null }) =>
  status ? <Tag severity={STATUS_SEVERITY[status]} value={STATUS_LABELS[status]} /> : <>-</>;

export const AdminOrderDetailPage = () => {
  const { id } = useParams<{ id: string }>();
  const orderId = Number(id);
  const navigate = useNavigate();
  const toast = useRef<Toast>(null);
  const fileInput = useRef<HTMLInputElement>(null);
  const { hasPermission } = useAuth();
  const canEdit = EDITOR_ROLES.some((role) => hasPermission(role));

  const [order, setOrder] = useState<IOrderDetail>();
  const [loading, setLoading] = useState(true);
  const [notFound, setNotFound] = useState(false);

  const [newStatus, setNewStatus] = useState<OrderStatus | null>(null);
  const [note, setNote] = useState("");
  const [tracking, setTracking] = useState("");
  const [saving, setSaving] = useState(false);

  const [docType, setDocType] = useState<DocumentType>("NOTA_FISCAL");
  const [file, setFile] = useState<File | null>(null);
  const [uploading, setUploading] = useState(false);

  const showError = (detail?: string) =>
    toast.current?.show({ severity: "error", summary: "Erro", detail, life: 5000 });

  const [reloadKey, setReloadKey] = useState(0);

  useEffect(() => {
    let cancelled = false;
    const run = async () => {
      const response = await AdminService.getOrder(orderId);
      if (cancelled) return;
      if (response.success) {
        setOrder(response.data as IOrderDetail);
      } else if (response.status === 404) {
        setNotFound(true);
      } else {
        toast.current?.show({ severity: "error", summary: "Erro", detail: response.message, life: 5000 });
      }
      setLoading(false);
    };
    run();
    return () => {
      cancelled = true;
    };
  }, [orderId, reloadKey]);

  const hasInvoice = order?.documentos.some((d) => d.tipo === "NOTA_FISCAL") ?? false;
  const needsInvoice = newStatus === "EM_TRANSPORTE" && !hasInvoice;

  const changeStatus = async () => {
    if (!newStatus) return;
    setSaving(true);
    const response = await AdminService.changeOrderStatus(orderId, {
      status: newStatus,
      observacao: note,
      codigoRastreio: newStatus === "EM_TRANSPORTE" ? tracking : undefined,
    });
    setSaving(false);

    if (response.success) {
      setOrder(response.data as IOrderDetail);
      setNewStatus(null);
      setNote("");
      setTracking("");
      toast.current?.show({
        severity: "success",
        summary: "Status alterado",
        detail: "O cliente foi avisado por e-mail.",
        life: 4000,
      });
    } else {
      showError(response.message);
    }
  };

  const onFileChange = (event: ChangeEvent<HTMLInputElement>) => {
    const selected = event.target.files?.[0] ?? null;
    if (selected && !ACCEPTED_TYPES.includes(selected.type)) {
      showError("Envie um arquivo PDF, JPEG ou PNG.");
      event.target.value = "";
      setFile(null);
      return;
    }
    if (selected && selected.size > MAX_FILE_SIZE) {
      showError("O arquivo deve ter no máximo 5 MB.");
      event.target.value = "";
      setFile(null);
      return;
    }
    setFile(selected);
  };

  const upload = async () => {
    if (!file) return;
    if (docType === "NOTA_FISCAL" && file.type !== "application/pdf") {
      showError("A nota fiscal deve ser um arquivo PDF.");
      return;
    }
    setUploading(true);
    const response = await AdminService.uploadDocument(orderId, docType, file);
    setUploading(false);

    if (response.success) {
      setFile(null);
      if (fileInput.current) fileInput.current.value = "";
      toast.current?.show({
        severity: "success",
        summary: "Documento anexado",
        life: 3000,
      });
      setReloadKey((k) => k + 1);
    } else {
      showError(response.message);
    }
  };

  const openDocument = async (doc: IOrderDocument, view: boolean) => {
    const response = await AdminService.openDocument(orderId, doc.id, doc.nomeArquivo, view);
    if (!response.success) showError(response.message);
  };

  if (loading) return <ProgressSpinner />;

  if (notFound || !order) {
    return (
      <section className="page-shell">
        <Message severity="warn" text="Pedido não encontrado." />
        <div className="mt-3">
          <Button label="Voltar para os pedidos" icon="pi pi-arrow-left" onClick={() => navigate("/admin/orders")} />
        </div>
      </section>
    );
  }

  return (
    <section className="page-shell">
      <Toast ref={toast} />

      <div className="flex align-items-center gap-3 mb-3 flex-wrap">
        <Button icon="pi pi-arrow-left" text rounded tooltip="Voltar" onClick={() => navigate("/admin/orders")} />
        <h2 className="m-0">Pedido #{order.id}</h2>
        <StatusTag status={order.status} />
      </div>

      <div className="grid">
        <div className="col-12 md:col-6">
          <Card title="Cliente">
            <div>{order.clienteNome}</div>
            <div>{order.clienteEmail}</div>
            {order.endereco && (
              <p className="mb-0 mt-3">
                <b>Entrega:</b> {order.endereco.rua}, {order.endereco.numero}
                {order.endereco.bairro ? ` - ${order.endereco.bairro}` : ""}
                <br />
                {order.endereco.cidade}/{order.endereco.estado} - CEP {order.endereco.cep}
              </p>
            )}
          </Card>
        </div>
        <div className="col-12 md:col-6">
          <Card title="Pedido">
            <div>Data: {formatDateTime(order.data)}</div>
            <div>Pagamento: {PAYMENT_LABELS[order.formaPagamento] ?? order.formaPagamento}</div>
            <div>Valor total: <b>{formatCurrency(order.valorTotal)}</b></div>
            <div>Código de rastreio: {order.codigoRastreio ?? "-"}</div>
          </Card>
        </div>
      </div>

      <Card title="Itens" className="mt-3">
        <DataTable value={order.itens} emptyMessage="Pedido sem itens.">
          <Column field="produtoNome" header="Produto" />
          <Column field="quantidade" header="Qtde" style={{ width: "6rem" }} />
          <Column header="Valor unitário" body={(i) => formatCurrency(i.valorUnitario)} />
          <Column header="Subtotal" body={(i) => formatCurrency(i.subtotal)} />
        </DataTable>
      </Card>

      {canEdit && (
        <Card title="Alterar status" className="mt-3">
          {order.proximosStatus.length === 0 ? (
            <Message
              severity="info"
              text={`O pedido está ${STATUS_LABELS[order.status].toLowerCase()} (situação final) e não pode mais ser alterado.`}
            />
          ) : (
            <div className="p-fluid">
              <div className="field">
                <label htmlFor="novoStatus">Novo status</label>
                <Dropdown
                  inputId="novoStatus"
                  value={newStatus}
                  options={order.proximosStatus.map((s) => ({ label: STATUS_LABELS[s], value: s }))}
                  onChange={(e) => setNewStatus(e.value)}
                  placeholder="Selecione"
                />
              </div>
              {newStatus === "EM_TRANSPORTE" && (
                <div className="field">
                  <label htmlFor="rastreio">Código de rastreio (opcional)</label>
                  <InputText id="rastreio" value={tracking} maxLength={100} onChange={(e) => setTracking(e.target.value)} />
                </div>
              )}
              <div className="field">
                <label htmlFor="obs">Observação interna (opcional)</label>
                <InputTextarea id="obs" rows={3} value={note} maxLength={500} onChange={(e) => setNote(e.target.value)} />
              </div>
              {needsInvoice && (
                <Message
                  className="mb-3"
                  severity="warn"
                  text="Para enviar o pedido para transporte, anexe antes a nota fiscal (PDF)."
                />
              )}
              <Button
                label="Alterar status"
                icon="pi pi-check"
                loading={saving}
                disabled={!newStatus || needsInvoice || saving}
                onClick={changeStatus}
              />
            </div>
          )}
        </Card>
      )}

      <Card title="Documentos" className="mt-3">
        <DataTable value={order.documentos} emptyMessage="Nenhum documento anexado.">
          <Column header="Tipo" body={(d: IOrderDocument) => DOCUMENT_LABELS[d.tipo]} />
          <Column field="nomeArquivo" header="Arquivo" />
          <Column header="Tamanho" body={(d: IOrderDocument) => formatBytes(d.tamanho)} />
          <Column field="usuarioNome" header="Enviado por" />
          <Column header="Data" body={(d: IOrderDocument) => formatDateTime(d.dataUpload)} />
          <Column
            header=""
            style={{ width: "8rem" }}
            body={(d: IOrderDocument) => (
              <div className="flex gap-1">
                <Button icon="pi pi-eye" text rounded tooltip="Visualizar" onClick={() => openDocument(d, true)} />
                <Button icon="pi pi-download" text rounded tooltip="Baixar" onClick={() => openDocument(d, false)} />
              </div>
            )}
          />
        </DataTable>

        {canEdit && (
          <div className="flex flex-wrap gap-3 align-items-end mt-4">
            <div className="flex flex-column gap-1">
              <label htmlFor="tipoDoc">Tipo</label>
              <Dropdown
                inputId="tipoDoc"
                value={docType}
                options={documentOptions}
                onChange={(e) => setDocType(e.value)}
                style={{ minWidth: "15rem" }}
              />
            </div>
            <div className="flex flex-column gap-1">
              <label htmlFor="arquivo">Arquivo (PDF, JPEG ou PNG, até 5 MB)</label>
              <input
                id="arquivo"
                ref={fileInput}
                type="file"
                accept="application/pdf,image/jpeg,image/png"
                onChange={onFileChange}
              />
            </div>
            <Button
              label="Anexar"
              icon="pi pi-upload"
              loading={uploading}
              disabled={!file || uploading}
              onClick={upload}
            />
          </div>
        )}
      </Card>

      <Card title="Histórico de status" className="mt-3">
        <DataTable value={order.historico} emptyMessage="Sem registros.">
          <Column header="Data" body={(h: IStatusHistory) => formatDateTime(h.data)} />
          <Column header="De" body={(h: IStatusHistory) => <StatusTag status={h.statusAnterior} />} />
          <Column header="Para" body={(h: IStatusHistory) => <StatusTag status={h.statusNovo} />} />
          <Column field="usuarioNome" header="Responsável" />
          <Column field="observacao" header="Observação" />
        </DataTable>
      </Card>
    </section>
  );
};
