import { useEffect, useRef, useState } from "react";
import { Button } from "primereact/button";
import { Column } from "primereact/column";
import { DataTable } from "primereact/datatable";
import type { DataTablePageEvent, DataTableSortEvent } from "primereact/datatable";
import { Dropdown } from "primereact/dropdown";
import { InputSwitch } from "primereact/inputswitch";
import { InputText } from "primereact/inputtext";
import { Tag } from "primereact/tag";
import { Toast } from "primereact/toast";
import type { IAdminUser, IPage, UserProfile } from "@/commons/types";
import { useAuth } from "@/context/hooks/use-auth";
import AdminService from "@/services/admin-service";
import { PROFILE_LABELS } from "@/lib/labels";

const profileOptions = (Object.keys(PROFILE_LABELS) as UserProfile[]).map((p) => ({
  label: PROFILE_LABELS[p],
  value: p,
}));

const activeOptions = [
  { label: "Todos", value: null },
  { label: "Ativos", value: true },
  { label: "Inativos (aguardando ativação)", value: false },
];

export const AdminUserListPage = () => {
  const { authenticatedUser } = useAuth();
  const toast = useRef<Toast>(null);

  const [search, setSearch] = useState("");
  const [active, setActive] = useState<boolean | null>(null);
  const [applied, setApplied] = useState<{ busca: string; ativo: boolean | null }>({ busca: "", ativo: null });
  const [lazy, setLazy] = useState({ first: 0, rows: 10, sortField: "nome", sortOrder: 1 });
  const [users, setUsers] = useState<IAdminUser[]>([]);
  const [total, setTotal] = useState(0);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    let cancelled = false;
    const run = async () => {
      const response = await AdminService.listUsers({
        page: lazy.first / lazy.rows,
        size: lazy.rows,
        sortField: lazy.sortField,
        sortOrder: lazy.sortOrder,
        busca: applied.busca,
        ativo: applied.ativo,
      });
      if (cancelled) return;
      if (response.success) {
        const page = response.data as IPage<IAdminUser>;
        setUsers(page.content);
        setTotal(page.totalElements);
      } else {
        toast.current?.show({ severity: "error", summary: "Erro", detail: response.message, life: 4000 });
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
    setApplied({ busca: search, ativo: active });
  };

  const replaceUser = (updated: IAdminUser) =>
    setUsers((list) => list.map((u) => (u.id === updated.id ? updated : u)));

  const changeProfile = async (user: IAdminUser, perfil: UserProfile) => {
    const response = await AdminService.setUserProfile(user.id, perfil);
    if (response.success) {
      replaceUser(response.data as IAdminUser);
      toast.current?.show({ severity: "success", summary: "Perfil atualizado", life: 2500 });
    } else {
      toast.current?.show({ severity: "error", summary: "Erro", detail: response.message, life: 5000 });
    }
  };

  const changeActive = async (user: IAdminUser, ativo: boolean) => {
    const response = await AdminService.setUserActive(user.id, ativo);
    if (response.success) {
      replaceUser(response.data as IAdminUser);
      toast.current?.show({
        severity: "success",
        summary: ativo ? "Usuário ativado" : "Usuário desativado",
        detail: ativo ? "O usuário foi avisado por e-mail." : undefined,
        life: 3500,
      });
    } else {
      toast.current?.show({ severity: "error", summary: "Erro", detail: response.message, life: 5000 });
    }
  };

  const isMe = (user: IAdminUser) =>
    user.email?.toLowerCase() === authenticatedUser?.username?.toLowerCase();

  return (
    <section className="page-shell">
      <Toast ref={toast} />
      <h2 className="mt-0">Usuários</h2>
      <p className="mt-0">
        Quem se cadastra fica <b>inativo e sem perfil</b>. Atribua um perfil e ative a conta para liberar o acesso.
      </p>

      <div className="flex flex-wrap gap-3 align-items-end mb-3">
        <div className="flex flex-column gap-1">
          <label htmlFor="busca">Nome ou e-mail</label>
          <InputText
            id="busca"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            onKeyDown={(e) => e.key === "Enter" && applyFilters()}
          />
        </div>
        <div className="flex flex-column gap-1">
          <label htmlFor="ativo">Situação</label>
          <Dropdown
            inputId="ativo"
            value={active}
            options={activeOptions}
            onChange={(e) => setActive(e.value)}
            style={{ minWidth: "16rem" }}
          />
        </div>
        <Button label="Filtrar" icon="pi pi-search" onClick={applyFilters} />
      </div>

      <DataTable
        value={users}
        lazy
        paginator
        first={lazy.first}
        rows={lazy.rows}
        totalRecords={total}
        rowsPerPageOptions={[10, 20, 50]}
        onPage={(e: DataTablePageEvent) => {
          setLoading(true);
          setLazy((l) => ({ ...l, first: e.first, rows: e.rows }));
        }}
        onSort={(e: DataTableSortEvent) => {
          setLoading(true);
          setLazy((l) => ({ ...l, first: 0, sortField: e.sortField, sortOrder: e.sortOrder ?? 1 }));
        }}
        sortField={lazy.sortField}
        sortOrder={lazy.sortOrder as 1 | -1}
        loading={loading}
        stripedRows
        emptyMessage="Nenhum usuário encontrado."
      >
        <Column field="nome" header="Nome" sortable />
        <Column field="email" header="E-mail" sortable />
        <Column
          header="Origem"
          body={(u: IAdminUser) => <Tag value={u.provider === "google" ? "Google" : "Senha"} severity="info" />}
        />
        <Column
          header="Perfil"
          body={(u: IAdminUser) => (
            <Dropdown
              value={u.perfil}
              options={profileOptions}
              placeholder="Sem perfil"
              disabled={isMe(u)}
              onChange={(e) => changeProfile(u, e.value)}
              style={{ minWidth: "11rem" }}
            />
          )}
        />
        <Column
          field="ativo"
          header="Ativo"
          sortable
          body={(u: IAdminUser) => (
            <InputSwitch
              checked={u.ativo}
              disabled={isMe(u)}
              onChange={(e) => changeActive(u, e.value ?? false)}
            />
          )}
        />
      </DataTable>
    </section>
  );
};
