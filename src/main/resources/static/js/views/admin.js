import { api } from "../services/api.js";
import { h, reais, data, avisar, cabecalho, tabela, formulario } from "../components/ui.js";

const REGRAS = {
  maxIngressosPorCompra: "Máximo de ingressos por compra",
  minutosReserva: "Duração da reserva (min)",
  horasLimiteCancelamento: "Cancelamento até (horas antes)",
  descontoMeiaPercentual: "Desconto da meia-entrada (%)",
  descontoQuartaPercentual: "Desconto de quarta-feira (%)",
  minutosToleranciaVenda: "Venda após o início (min)",
  minutosCheckinAntecedencia: "Check-in antes da sessão (min)",
  minutosLimpezaSala: "Limpeza entre sessões (min)",
};

export async function telaAdmin(destino) {
  const [resumo, auditoria, regras] = await Promise.all(
    [api("GET", "/api/relatorios/resumo"), api("GET", "/api/relatorios/auditoria"), api("GET", "/api/config")]);
  const indicador = (rotulo, valor) => h("div", { className: "indicador" }, h("p", {}, rotulo), h("strong", {}, String(valor)));
  const numero = (n) => Number(n).toLocaleString("pt-BR");
  destino.append(
    cabecalho("Painel", "Números agregados direto no Firestore"),
    h("div", { className: "indicadores" },
      indicador("Receita com ingressos", reais(resumo.receitaIngressosCentavos)),
      indicador("Receita da bomboniere", reais(resumo.receitaBombonierecentavos)),
      indicador("Ingressos válidos", numero(resumo.ingressosValidos)),
      indicador("Pedidos válidos", numero(resumo.pedidosValidos)),
      indicador("Filmes", numero(resumo.filmes)),
      indicador("Salas", numero(resumo.salas)),
      indicador("Sessões", numero(resumo.sessoes)),
      indicador("Clientes", numero(resumo.clientes))),
    h("div", { className: "duas-colunas" },
      h("section", { className: "cartao" }, h("h3", {}, "Campanha (Cloud Messaging)"),
        formulario([{ n: "titulo", l: "Título", cheio: true }, { n: "corpo", l: "Mensagem", t: "textarea", cheio: true }],
          null, "Enviar", async (corpo) => {
            await api("POST", "/api/notificacoes/campanhas", corpo);
            avisar("Campanha enviada ao tópico estreias");
          })),
      h("section", { className: "cartao" }, h("h3", {}, "Regras em vigor (Remote Config)"),
        h("dl", { className: "regras" }, Object.entries(regras).map(([chave, valor]) =>
          [h("dt", {}, REGRAS[chave] || chave), h("dd", {}, String(valor))])))),
    h("section", { className: "cartao" }, h("h3", {}, "Auditoria (Cloud Functions)"),
      tabela([["Quando", (a) => data(a.criadoEm)], ["Coleção", (a) => a.colecao], ["Ação", (a) => a.acao],
        ["Documento", (a) => h("code", {}, a.documentoId)]], auditoria)));
}
