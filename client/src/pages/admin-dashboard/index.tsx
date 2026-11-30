import { useEffect, useRef, useState } from "react";
import { useNavigate } from "react-router-dom";
import { Card } from "primereact/card";
import { Chart } from "primereact/chart";
import { ProgressSpinner } from "primereact/progressspinner";
import { Tag } from "primereact/tag";
import { Toast } from "primereact/toast";
import type { IDashboard } from "@/commons/types";
import AdminService from "@/services/admin-service";
import {
  STATUS_LABELS,
  STATUS_ORDER,
  STATUS_SEVERITY,
  formatCurrency,
} from "@/lib/labels";

export const AdminDashboardPage = () => {
  const [dashboard, setDashboard] = useState<IDashboard>();
  const [loading, setLoading] = useState(true);
  const toast = useRef<Toast>(null);
  const navigate = useNavigate();

  useEffect(() => {
    const load = async () => {
      const response = await AdminService.getDashboard();
      if (response.success) {
        setDashboard(response.data as IDashboard);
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
    load();
  }, []);

  const chartData = dashboard && {
    labels: dashboard.vendasMensais.map((m) => m.rotulo),
    datasets: [
      {
        label: "Valor vendido (R$)",
        data: dashboard.vendasMensais.map((m) => m.valor),
        backgroundColor: "rgba(99, 102, 241, 0.7)",
        borderColor: "rgb(99, 102, 241)",
        borderWidth: 1,
      },
    ],
  };

  const chartOptions = {
    maintainAspectRatio: false,
    plugins: {
      legend: { display: false },
      tooltip: {
        callbacks: {
          label: (context: { parsed: { y: number | null }; dataIndex: number }) => {
            const pedidos = dashboard?.vendasMensais[context.dataIndex]?.pedidos ?? 0;
            return `${formatCurrency(context.parsed.y)} (${pedidos} pedido${pedidos === 1 ? "" : "s"})`;
          },
        },
      },
    },
    scales: {
      y: {
        beginAtZero: true,
        ticks: {
          callback: (value: string | number) => formatCurrency(Number(value)),
        },
      },
    },
  };

  return (
    <section className="page-shell">
      <Toast ref={toast} />
      <h2 className="mt-0">Painel administrativo</h2>

      {loading && <ProgressSpinner />}

      {dashboard && (
        <>
          <div className="grid mb-3">
            <div className="col-12 md:col-4">
              <Card title="Total de pedidos">
                <span className="text-4xl font-bold">{dashboard.totalPedidos}</span>
              </Card>
            </div>
            <div className="col-12 md:col-4">
              <Card title="Vendido nos últimos 12 meses">
                <span className="text-3xl font-bold">
                  {formatCurrency(dashboard.valorVendido12Meses)}
                </span>
                <div>
                  <small>{dashboard.pedidosVendidos12Meses} pedidos pagos</small>
                </div>
              </Card>
            </div>
            <div className="col-12 md:col-4">
              <Card title="Ticket médio">
                <span className="text-3xl font-bold">
                  {formatCurrency(dashboard.ticketMedio)}
                </span>
              </Card>
            </div>
          </div>

          <h3>Pedidos por situação</h3>
          <div className="grid mb-3">
            {STATUS_ORDER.map((status) => (
              <div className="col-6 md:col-4 lg:col-2" key={status}>
                <Card
                  className="cursor-pointer"
                  onClick={() => navigate(`/admin/orders?status=${status}`)}
                >
                  <div className="flex flex-column gap-2 align-items-start">
                    <Tag severity={STATUS_SEVERITY[status]} value={STATUS_LABELS[status]} />
                    <span className="text-4xl font-bold">
                      {dashboard.pedidosPorStatus[status] ?? 0}
                    </span>
                  </div>
                </Card>
              </div>
            ))}
          </div>

          <Card title="Valor vendido por mês (últimos 12 meses)">
            <div style={{ height: "340px" }}>
              <Chart type="bar" data={chartData} options={chartOptions} style={{ height: "100%" }} />
            </div>
          </Card>
        </>
      )}
    </section>
  );
};
