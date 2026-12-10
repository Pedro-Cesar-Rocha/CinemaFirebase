import { mostrar } from "../core/estado.js";
import { api } from "../services/api.js";
import { h, botao, data, vazio, cabecalho, acoes } from "../components/ui.js";

export async function telaNotificacoes(destino) {
  const notificacoes = await api("GET", "/api/notificacoes");
  const novas = notificacoes.filter((n) => !n.lida).length;
  destino.append(
    cabecalho("Notificações", novas ? `${novas} não lida(s)` : "Tudo em dia"),
    notificacoes.length ? h("div", {}, notificacoes.map((n) =>
      h("article", { className: n.lida ? "cartao mensagem" : "cartao mensagem nova" },
        h("div", {}, h("h3", {}, n.titulo), h("p", {}, n.corpo), h("p", { className: "suave" }, data(n.criadoEm))),
        acoes(
          !n.lida && botao("Marcar lida", async () => { await api("PUT", `/api/notificacoes/${n.id}/lida`); await mostrar(); }, "pequeno"),
          botao("Excluir", async () => { await api("DELETE", `/api/notificacoes/${n.id}`); await mostrar(); }, "pequeno perigo")))))
      : vazio("Nenhuma notificação.", "🔔"));
}
