import { mostrar } from "../core/estado.js";
import { api } from "../services/api.js";
import { h, botao, data, tabela, acoes } from "../components/ui.js";

export async function telaNotificacoes(destino) {
  const notificacoes = await api("GET", "/api/notificacoes");
  destino.append(h("section", { className: "caixa" }, h("h2", {}, "Notificacoes"),
    tabela([["Quando", (n) => data(n.criadoEm)], ["Titulo", (n) => n.titulo], ["Mensagem", (n) => n.corpo],
      ["Lida", (n) => (n.lida ? "sim" : "nao")],
      ["Acoes", (n) => acoes(
        !n.lida && botao("Marcar lida", async () => { await api("PUT", `/api/notificacoes/${n.id}/lida`); await mostrar(); }),
        botao("Excluir", async () => { await api("DELETE", `/api/notificacoes/${n.id}`); await mostrar(); }, "perigo"))]],
    notificacoes)));
}
