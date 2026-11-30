import { Link } from "react-router-dom";
import { Card } from "primereact/card";

export function Unauthorized() {
  return (
    <section className="page-shell form-page">
      <Card title="Acesso negado">
        <p>Você não tem permissão para acessar o recurso solicitado.</p>
        <Link to="/products">Voltar para os produtos</Link>
      </Card>
    </section>
  );
}
