import { equipe, admin, mostrar } from "../core/estado.js";
import { api } from "../services/api.js";
import { h, botao, reais, data, tabela, acoes } from "../components/ui.js";

export async function telaIngressos(destino) {
  const ingressos = await api("GET", "/api/ingressos");
  const trocar = (acao) => async () => { await acao(); await mostrar(); };
  destino.append(h("section", { className: "caixa" }, h("h2", {}, equipe() ? "Ingressos (todos)" : "Meus ingressos"),
    tabela([["Filme", (i) => i.filmeTitulo], ["Sessao", (i) => data(i.inicioSessao)], ["Assento", (i) => i.assento],
      ["Tipo", (i) => i.tipo], ["Valor", (i) => reais(i.valorCentavos)], ["Status", (i) => i.status],
      ["Codigo", (i) => h("code", {}, i.codigo)],
      ["Acoes", (i) => acoes(
        i.status === "ATIVO" && botao("Trocar assento", trocar(async () => {
          const assento = prompt("Novo assento (ex.: B3)");
          if (assento) await api("PUT", `/api/ingressos/${i.id}/assento`, { assento: assento.toUpperCase() });
        })),
        i.status === "ATIVO" && botao("Cancelar", trocar(() => api("POST", `/api/ingressos/${i.id}/cancelar`)), "perigo"),
        i.status === "ATIVO" && equipe() && botao("Check-in", trocar(() => api("POST", "/api/ingressos/validar", { codigo: i.codigo }))),
        i.status === "CANCELADO" && admin() && botao("Excluir", trocar(() => api("DELETE", `/api/ingressos/${i.id}`)), "perigo"))]],
    ingressos)));
}
