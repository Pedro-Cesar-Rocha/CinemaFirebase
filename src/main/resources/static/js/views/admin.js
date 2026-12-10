import { api } from "../services/api.js";
import { h, data, avisar, tabela, formulario } from "../components/ui.js";

export async function telaAdmin(destino) {
  const [resumo, auditoria, regras] = await Promise.all(
    [api("GET", "/api/relatorios/resumo"), api("GET", "/api/relatorios/auditoria"), api("GET", "/api/config")]);
  destino.append(
    h("section", { className: "caixa" }, h("h2", {}, "Resumo (agregacoes do Firestore)"),
      h("pre", {}, JSON.stringify(resumo, null, 2))),
    h("section", { className: "caixa" }, h("h2", {}, "Campanha (Cloud Messaging)"),
      formulario([{ n: "titulo", l: "Titulo" }, { n: "corpo", l: "Mensagem" }], null, "Enviar", async (corpo) => {
        await api("POST", "/api/notificacoes/campanhas", corpo);
        avisar("Campanha enviada ao topico estreias");
      })),
    h("section", { className: "caixa" }, h("h2", {}, "Regras (Remote Config)"), h("pre", {}, JSON.stringify(regras, null, 2))),
    h("section", { className: "caixa" }, h("h2", {}, "Auditoria (Cloud Functions)"),
      tabela([["Quando", (a) => data(a.criadoEm)], ["Colecao", (a) => a.colecao], ["Acao", (a) => a.acao],
        ["Documento", (a) => h("code", {}, a.documentoId)]], auditoria)));
}
