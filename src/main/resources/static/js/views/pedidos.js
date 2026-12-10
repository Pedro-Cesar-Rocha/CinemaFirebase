import { equipe, admin, mostrar } from "../core/estado.js";
import { api } from "../services/api.js";
import { h, botao, reais, data, tabela, acoes } from "../components/ui.js";

export async function telaPedidos(destino) {
  const pedidos = await api("GET", "/api/pedidos");
  const agir = (metodo, url) => async () => { await api(metodo, url); await mostrar(); };
  destino.append(h("section", { className: "caixa" }, h("h2", {}, "Pedidos"),
    tabela([["Criado em", (p) => data(p.criadoEm)],
      ["Itens", (p) => p.itens.map((i) => `${i.quantidade}x ${i.nome}`).join(", ")],
      ["Total", (p) => reais(p.totalCentavos)], ["Status", (p) => p.status],
      ["Acoes", (p) => acoes(
        p.status === "PENDENTE" && equipe() && botao("Entregar", agir("POST", `/api/pedidos/${p.id}/entregar`)),
        p.status === "PENDENTE" && botao("Cancelar", agir("POST", `/api/pedidos/${p.id}/cancelar`), "perigo"),
        p.status === "CANCELADO" && admin() && botao("Excluir", agir("DELETE", `/api/pedidos/${p.id}`), "perigo"))]], pedidos)));
}
