import { useEffect, useRef, useState } from "react";
import { DataTable } from "primereact/datatable";
import { Column } from "primereact/column";
import { Button } from "primereact/button";
import { Toast } from "primereact/toast";
import { useNavigate } from "react-router-dom";
import type { IProduct } from "@/commons/types";
import ProductService from "@/services/product-service";

export const AdminProductListPage = () => {
  const [data, setData] = useState<IProduct[]>([]);
  const [loading, setLoading] = useState(true);
  const navigate = useNavigate();
  const toast = useRef<Toast>(null);

  useEffect(() => {
    loadData();
  }, []);

  const loadData = async () => {
    setLoading(true);
    const response = await ProductService.findAll();

    if (response.success) {
      setData(Array.isArray(response.data) ? (response.data as IProduct[]) : []);
    } else {
      toast.current?.show({
        severity: "error",
        summary: "Erro",
        detail: "Não foi possível carregar a lista de produtos.",
        life: 3000,
      });
    }
    setLoading(false);
  };

  const handleDelete = async (product: IProduct) => {
    if (!product.id) return;
    if (!window.confirm(`Tem certeza que deseja excluir "${product.name}"?`)) {
      return;
    }

    const response = await ProductService.remove(product.id);
    if (response.success) {
      setData((prev) => prev.filter((p) => p.id !== product.id));
      toast.current?.show({
        severity: "success",
        summary: "Sucesso",
        detail: "Produto removido com sucesso.",
        life: 3000,
      });
    } else {
      toast.current?.show({
        severity: "error",
        summary: "Erro",
        detail:
          "Não foi possível remover o produto. Verifique se ele não está em algum pedido.",
        life: 4000,
      });
    }
  };

  const priceTemplate = (rowData: IProduct) =>
    rowData.price.toLocaleString("pt-BR", {
      style: "currency",
      currency: "BRL",
    });

  const actionTemplate = (rowData: IProduct) => (
    <div className="flex gap-2">
      <Button
        icon="pi pi-pencil"
        text
        size="small"
        tooltip="Editar"
        onClick={() => navigate(`/admin/products/${rowData.id}`)}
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
        <h2 className="m-0">Produtos</h2>
        <Button
          label="Novo produto"
          icon="pi pi-plus"
          onClick={() => navigate("/admin/products/new")}
        />
      </div>
      <DataTable
        value={data}
        loading={loading}
        stripedRows
        emptyMessage="Nenhum produto encontrado."
      >
        <Column field="id" header="ID" style={{ width: "6%" }} />
        <Column field="name" header="Nome" />
        <Column field="category.name" header="Categoria" />
        <Column header="Preço" body={priceTemplate} style={{ width: "15%" }} />
        <Column body={actionTemplate} header="Ações" style={{ width: "15%" }} />
      </DataTable>
    </section>
  );
};
