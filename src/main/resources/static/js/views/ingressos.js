import { equipe, admin, mostrar } from "../core/estado.js";
import { api } from "../services/api.js";
import { h, botao, reais, data, seloStatus, cabecalho, tabela, acoes, listaFiltrada } from "../components/ui.js";
import { TIPO_INGRESSO } from "../components/rotulos.js";

export async function telaIngressos(destino) {
  const ingressos = await api("GET", "/api/ingressos");
  const trocar = (acao) => async () => { await acao(); await mostrar(); };
  const botoesDe = (i) => [
    i.status === "ATIVO" && botao("Trocar assento", trocar(async () => {
      const assento = prompt("Novo assento (ex.: B3)");
      if (assento) await api("PUT", `/api/ingressos/${i.id}/assento`, { assento: assento.toUpperCase() });
    }), "pequeno"),
    i.status === "ATIVO" && equipe() && botao("Check-in", trocar(() => api("POST", "/api/ingressos/validar", { codigo: i.codigo })), "pequeno"),
    i.status === "ATIVO" && botao("Cancelar", trocar(() => api("POST", `/api/ingressos/${i.id}/cancelar`)), "pequeno perigo"),
    i.status === "CANCELADO" && admin() && botao("Excluir", trocar(() => api("DELETE", `/api/ingressos/${i.id}`)), "pequeno perigo"),
  ];
  const cartoes = (itens) => h("div", { className: "grade-ingressos" }, itens.map((i) =>
    h("article", { className: `ingresso ${i.status}` },
      h("div", { className: "ingresso-corpo" }, h("h3", {}, i.filmeTitulo), h("p", {}, data(i.inicioSessao)),
        h("p", { className: "suave" }, `${i.salaNome} · ${TIPO_INGRESSO[i.tipo]}`), h("p", { className: "preco" }, reais(i.valorCentavos))),
      h("div", { className: "ingresso-canhoto" }, h("span", { className: "suave" }, "Assento"), h("strong", {}, i.assento), seloStatus(i.status)),
      h("div", { className: "ingresso-rodape" }, h("code", {}, i.codigo), acoes(botoesDe(i))))));
  const linhas = (itens) => h("section", { className: "cartao" }, tabela([
    ["Filme", (i) => i.filmeTitulo], ["Sessão", (i) => data(i.inicioSessao)], ["Assento", (i) => h("strong", {}, i.assento)],
    ["Tipo", (i) => TIPO_INGRESSO[i.tipo]], ["Valor", (i) => reais(i.valorCentavos)], ["Situação", (i) => seloStatus(i.status)],
    ["", (i) => acoes(botoesDe(i))],
  ], itens));
  destino.append(
    cabecalho(equipe() ? "Ingressos" : "Meus ingressos", `${ingressos.length} ingresso(s)`),
    listaFiltrada([["TODOS", "Todos"], ["ATIVO", "Ativos"], ["UTILIZADO", "Utilizados"], ["CANCELADO", "Cancelados"]], "TODOS",
      (status) => ingressos.filter((i) => status === "TODOS" || i.status === status), equipe() ? linhas : cartoes));
}
