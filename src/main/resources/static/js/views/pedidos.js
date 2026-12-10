import { equipe, admin, mostrar } from "../core/estado.js";
import { api } from "../services/api.js";
import { h, botao, reais, data, seloStatus, cabecalho, tabela, acoes, listaFiltrada } from "../components/ui.js";

export async function telaPedidos(destino) {
  const pedidos = await api("GET", "/api/pedidos");
  const agir = (metodo, url) => async () => { await api(metodo, url); await mostrar(); };
  destino.append(
    cabecalho("Pedidos", `${pedidos.length} pedido(s) da bomboniere`),
    listaFiltrada([["TODOS", "Todos"], ["PENDENTE", "Pendentes"], ["ENTREGUE", "Entregues"], ["CANCELADO", "Cancelados"]], "TODOS",
      (status) => pedidos.filter((p) => status === "TODOS" || p.status === status),
      (itens) => h("section", { className: "cartao" }, tabela([
        ["Criado em", (p) => data(p.criadoEm)],
        ["Itens", (p) => p.itens.map((i) => `${i.quantidade}x ${i.nome}`).join(", ")],
        ["Total", (p) => h("strong", {}, reais(p.totalCentavos))], ["Situação", (p) => seloStatus(p.status)],
        ["", (p) => acoes(
          p.status === "PENDENTE" && equipe() && botao("Entregar", agir("POST", `/api/pedidos/${p.id}/entregar`), "pequeno"),
          p.status === "PENDENTE" && botao("Cancelar", agir("POST", `/api/pedidos/${p.id}/cancelar`), "pequeno perigo"),
          p.status === "CANCELADO" && admin() && botao("Excluir", agir("DELETE", `/api/pedidos/${p.id}`), "pequeno perigo"))],
      ], itens))));
}
