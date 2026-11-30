import { useEffect, useRef, useState } from "react";
import { Button } from "primereact/button";
import { Column } from "primereact/column";
import { DataTable } from "primereact/datatable";
import { Message } from "primereact/message";
import { ProgressSpinner } from "primereact/progressspinner";
import { Toast } from "primereact/toast";
import { useNavigate } from "react-router-dom";
import type { IAddress } from "@/commons/types";
import AddressService from "@/services/address-service";

export const AddressListPage = () => {
  const [addresses, setAddresses] = useState<IAddress[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const navigate = useNavigate();
  const toast = useRef<Toast>(null);

  useEffect(() => {
    loadAddresses();
  }, []);

  const loadAddresses = async () => {
    setLoading(true);
    setError("");

    const response = await AddressService.findAll();
    if (response.success && Array.isArray(response.data)) {
      setAddresses(response.data as IAddress[]);
    } else {
      setAddresses([]);
      setError(response.message ?? "Nao foi possivel carregar os enderecos.");
    }

    setLoading(false);
  };

  const handleDelete = async (address: IAddress) => {
    if (!address.id || !confirm("Deseja excluir este endereco?")) {
      return;
    }

    const response = await AddressService.remove(address.id);
    if (response.success) {
      setAddresses((current) => current.filter((item) => item.id !== address.id));
      toast.current?.show({
        severity: "success",
        summary: "Sucesso",
        detail: "Endereco removido com sucesso.",
        life: 2500,
      });
    } else {
      toast.current?.show({
        severity: "error",
        summary: "Erro",
        detail:
          response.status === 404 || response.status === 405
            ? "O servidor ainda nao possui rota de exclusao de enderecos."
            : response.message,
        life: 3500,
      });
    }
  };

  const actionsTemplate = (address: IAddress) => (
    <div className="table-actions">
      <Button
        icon="pi pi-pencil"
        text
        tooltip="Editar"
        onClick={() => navigate(`/addresses/${address.id}`)}
      />
      <Button
        icon="pi pi-trash"
        text
        severity="danger"
        tooltip="Excluir"
        onClick={() => handleDelete(address)}
      />
    </div>
  );

  return (
    <section className="page-shell">
      <Toast ref={toast} />
      <div className="page-header">
        <div>
          <h1>Enderecos</h1>
          <p>Gerencie os enderecos vinculados ao usuario autenticado.</p>
        </div>
        <Button
          label="Novo endereco"
          icon="pi pi-plus"
          onClick={() => navigate("/addresses/new")}
        />
      </div>

      {loading && (
        <div className="center-state">
          <ProgressSpinner />
          <span>Carregando enderecos...</span>
        </div>
      )}

      {!loading && error && (
        <Message severity="error" text={error} className="w-full" />
      )}

      {!loading && !error && (
        <DataTable
          value={addresses}
          stripedRows
          emptyMessage="Nenhum endereco cadastrado."
        >
          <Column field="rua" header="Rua" />
          <Column field="numero" header="Numero" />
          <Column field="bairro" header="Bairro" />
          <Column field="cidade" header="Cidade" />
          <Column field="estado" header="Estado" />
          <Column field="cep" header="CEP" />
          <Column body={actionsTemplate} header="Acoes" />
        </DataTable>
      )}
    </section>
  );
};
