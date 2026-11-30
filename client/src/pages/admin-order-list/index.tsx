import { useEffect, useRef, useState } from "react";
import { useNavigate, useSearchParams } from "react-router-dom";
import { Button } from "primereact/button";
import { Calendar } from "primereact/calendar";
import { Column } from "primereact/column";
import { DataTable } from "primereact/datatable";
import type { DataTablePageEvent, DataTableSortEvent } from "primereact/datatable";
import { Dropdown } from "primereact/dropdown";
import { InputText } from "primereact/inputtext";
import { Tag } from "primereact/tag";
import { Toast } from "primereact/toast";
import type { IOrderSummary, IPage, OrderStatus } from "@/commons/types";
import AdminService from "@/services/admin-service";
import {
  STATUS_LABELS,
  STATUS_ORDER,
  STATUS_SEVERITY,
  formatCurrency,
  formatDateTime,
} from "@/lib/labels";

interface Filters {
  status: OrderStatus | null;
  cliente: string;
  dataInicio: Date | null;
  dataFim: Date | null;
}

const toIsoDate = (date: Date | null) =>
  date
    ? `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, "0")}-${String(date.getDate()).padStart(2, "0")}`
    : undefined;

const statusOptions = [
  { label: "Todas as situações", value: null },
  ...STATUS_ORDER.map((s) => ({ label: STATUS_LABELS[s], value: s })),
];

export const AdminOrderListPage = () => {
  const [searchParams] = useSearchParams();
  const initialStatus = searchParams.get("status") as OrderStatus | null;

  const [form, setForm] = useState<Filters>({
    status: initialStatus,
    cliente: "",
    dataInicio: null,
    dataFim: null,
  });
  const [applied, setApplied] = useState<Filters>(form);
  const [lazy, setLazy] = useState({ first: 0, rows: 10, sortField: "data", sortOrder: -1 });
  const [orders, setOrders] = useState<IOrderSummary[]>([]);
  const [total, setTotal] = useState(0);
  const [loading, setLoading] = useState(true);
  const toast = useRef<Toast>(null);
  const navigate = useNavigate();

  useEffect(() => {
    let cancelled = false;
    const run = async () => {
      const response = await AdminService.listOrders({
        page: lazy.first / lazy.rows,
        size: lazy.rows,
        sortField: lazy.sortField,
        sortOrder: lazy.sortOrder,
        status: applied.status,
        cliente: applied.cliente,
        dataInicio: toIsoDate(applied.dataInicio),
        dataFim: toIsoDate(applied.dataFim),
      });
      if (cancelled) return;
      if (response.success) {
        const page = response.data as IPage<IOrderSummary>;
        setOrders(page.content);
        setTotal(page.totalElements);
      } else {
        toast.current?.show({
          severity: "error",
          summary: "Erro",
          detail: response.message,
          life: 4000,
        });
      }
      setLoading(false);
    };
    run();
    return () => {
      cancelled = true;
    };
  }, [lazy, applied]);

  const applyFilters = () => {
    setLoading(true);
    setLazy((l) => ({ ...l, first: 0 }));
    setApplied(form);
  };

  const clearFilters = () => {
    const empty: Filters = { status: null, cliente: "", dataInicio: null, dataFim: null };
    setLoading(true);
    setForm(empty);
    setLazy((l) => ({ ...l, first: 0 }));
    setApplied(empty);
  };

  const onPage = (event: DataTablePageEvent) => {
    setLoading(true);
    setLazy((l) => ({ ...l, first: event.first, rows: event.rows }));
  };

  const onSort = (event: DataTableSortEvent) => {
    setLoading(true);
    setLazy((l) => ({
      ...l,
      first: 0,
      sortField: event.sortField,
      sortOrder: event.sortOrder ?? 1,
    }));
  };

  return (
    <section className="page-shell">
      <Toast ref={toast} />
      <h2 className="mt-0">Pedidos</h2>

      <div className="flex flex-wrap gap-3 align-items-end mb-3">
        <div className="flex flex-column gap-1">
          <label htmlFor="status">Situação</label>
          <Dropdown
            inputId="status"
            value={form.status}
            options={statusOptions}
            onChange={(e) => setForm({ ...form, status: e.value })}
            style={{ minWidth: "14rem" }}
          />
        </div>
        <div className="flex flex-column gap-1">
          <label htmlFor="cliente">Cliente (nome ou e-mail)</label>
          <InputText
            id="cliente"
            value={form.cliente}
            onChange={(e) => setForm({ ...form, cliente: e.target.value })}
            onKeyDown={(e) => e.key === "Enter" && applyFilters()}
          />
        </div>
        <div className="flex flex-column gap-1">
          <label htmlFor="dataInicio">De</label>
          <Calendar
            inputId="dataInicio"
            value={form.dataInicio}
            onChange={(e) => setForm({ ...form, dataInicio: (e.value as Date) ?? null })}
            dateFormat="dd/mm/yy"
            showButtonBar
            maxDate={form.dataFim ?? undefined}
          />
        </div>
        <div className="flex flex-column gap-1">
          <label htmlFor="dataFim">Até</label>
          <Calendar
            inputId="dataFim"
            value={form.dataFim}
            onChange={(e) => setForm({ ...form, dataFim: (e.value as Date) ?? null })}
            dateFormat="dd/mm/yy"
            showButtonBar
            minDate={form.dataInicio ?? undefined}
          />
        </div>
        <Button label="Filtrar" icon="pi pi-search" onClick={applyFilters} />
        <Button label="Limpar" icon="pi pi-times" severity="secondary" outlined onClick={clearFilters} />
      </div>

      <DataTable
        value={orders}
        lazy
        paginator
        first={lazy.first}
        rows={lazy.rows}
        totalRecords={total}
        rowsPerPageOptions={[10, 20, 50]}
        onPage={onPage}
        onSort={onSort}
        sortField={lazy.sortField}
        sortOrder={lazy.sortOrder as 1 | -1}
        loading={loading}
        stripedRows
        emptyMessage="Nenhum pedido encontrado."
        onRowClick={(e) => navigate(`/admin/orders/${(e.data as IOrderSummary).id}`)}
        rowClassName={() => "cursor-pointer"}
      >
        <Column field="id" header="Nº" sortable style={{ width: "6rem" }} />
        <Column field="data" header="Data" sortable body={(o: IOrderSummary) => formatDateTime(o.data)} />
        <Column
          field="clienteNome"
          header="Cliente"
          sortable
          body={(o: IOrderSummary) => (
            <div>
              <div>{o.clienteNome}</div>
              <small>{o.clienteEmail}</small>
            </div>
          )}
        />
        <Column
          field="status"
          header="Situação"
          sortable
          body={(o: IOrderSummary) => (
            <Tag severity={STATUS_SEVERITY[o.status]} value={STATUS_LABELS[o.status]} />
          )}
        />
        <Column
          field="valorTotal"
          header="Total"
          sortable
          body={(o: IOrderSummary) => formatCurrency(o.valorTotal)}
        />
        <Column field="codigoRastreio" header="Rastreio" body={(o: IOrderSummary) => o.codigoRastreio ?? "-"} />
        <Column
          header=""
          style={{ width: "5rem" }}
          body={(o: IOrderSummary) => (
            <Button
              icon="pi pi-eye"
              text
              rounded
              tooltip="Detalhes"
              onClick={() => navigate(`/admin/orders/${o.id}`)}
            />
          )}
        />
      </DataTable>
    </section>
  );
};
