import { useEffect, useRef, useState } from "react";
import { DataTable } from "primereact/datatable";
import { Column } from "primereact/column";
import { Button } from "primereact/button";
import { Toast } from "primereact/toast";
import { useNavigate } from "react-router-dom";
import type { ICategory } from "@/commons/types";
import CategoryService from "@/services/category-service";

export const AdminCategoryListPage = () => {
  const [data, setData] = useState<ICategory[]>([]);
  const [loading, setLoading] = useState(true);
  const navigate = useNavigate();
  const toast = useRef<Toast>(null);

  useEffect(() => {
    loadData();
  }, []);

  const loadData = async () => {
    setLoading(true);
    const response = await CategoryService.findAll();

    if (response.success) {
      setData(Array.isArray(response.data) ? (response.data as ICategory[]) : []);
    } else {
      toast.current?.show({
        severity: "error",
        summary: "Erro",
        detail: "Não foi possível carregar a lista de categorias.",
        life: 3000,
      });
    }
    setLoading(false);
  };

  const handleDelete = async (category: ICategory) => {
    if (!category.id) return;
    if (!window.confirm(`Tem certeza que deseja excluir "${category.name}"?`)) {
      return;
    }

    const response = await CategoryService.remove(category.id);
    if (response.success) {
      setData((prev) => prev.filter((c) => c.id !== category.id));
      toast.current?.show({
        severity: "success",
        summary: "Sucesso",
        detail: "Categoria removida com sucesso.",
        life: 3000,
      });
    } else {
      toast.current?.show({
        severity: "error",
        summary: "Erro",
        detail:
          "Não foi possível remover a categoria. Verifique se não há produtos nela.",
        life: 4000,
      });
    }
  };

  const actionTemplate = (rowData: ICategory) => (
    <div className="flex gap-2">
      <Button
        icon="pi pi-pencil"
        text
        size="small"
        tooltip="Editar"
        onClick={() => navigate(`/admin/categories/${rowData.id}`)}
      />
      <Button
        icon="pi pi-trash"
        text
        size="small"
        severity="danger"
        tooltip="Excluir"
        onClick={() => handleDelete(rowData)}
      />
    </div>
  );

  return (
    <section className="page-shell">
      <Toast ref={toast} />
      <div className="flex align-items-center justify-content-between mb-3">
        <h2 className="m-0">Categorias</h2>
        <Button
          label="Nova categoria"
          icon="pi pi-plus"
          onClick={() => navigate("/admin/categories/new")}
        />
      </div>
      <DataTable
        value={data}
        loading={loading}
        stripedRows
        emptyMessage="Nenhuma categoria encontrada."
      >
        <Column field="id" header="ID" style={{ width: "10%" }} />
        <Column field="name" header="Nome" />
        <Column body={actionTemplate} header="Ações" style={{ width: "20%" }} />
      </DataTable>
    </section>
  );
};
