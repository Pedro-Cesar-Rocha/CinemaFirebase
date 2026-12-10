import { admin, mostrar } from "../core/estado.js";
import { api } from "../services/api.js";

/** Cria elementos sempre com textContent: dados do banco nunca viram HTML. */
export function h(tag, props = {}, ...filhos) {
  const el = Object.assign(document.createElement(tag), props);
  el.append(...filhos.flat(Infinity).filter((f) => ![null, undefined, false, ""].includes(f)));
  return el;
}
export const botao = (texto, acao, classe = "") =>
  h("button", { type: "button", className: classe, onclick: () => executar(acao) }, texto);
export const campo = (rotulo, controle) => h("label", {}, rotulo, controle);
export const entrada = (props = {}) => h("input", props);
export const lista = (opcoes, valor) => {
  const sel = h("select", {}, opcoes.map((o) => {
    const [v, t] = Array.isArray(o) ? o : [o, o];
    return h("option", { value: v }, t);
  }));
  if (valor !== undefined) sel.value = valor;
  return sel;
};
export const reais = (centavos) => (centavos / 100).toLocaleString("pt-BR", { style: "currency", currency: "BRL" });
export const data = (iso) => (iso ? new Date(iso).toLocaleString("pt-BR") : "-");
export const paraLocal = (iso) => {
  const d = new Date(iso);
  return new Date(d - d.getTimezoneOffset() * 60000).toISOString().slice(0, 16);
};

export function avisar(mensagem, erro = false) {
  const el = document.getElementById("aviso");
  el.textContent = mensagem;
  el.className = erro ? "erro" : "";
  el.style.display = "block";
  clearTimeout(avisar.t);
  avisar.t = setTimeout(() => (el.style.display = "none"), 6000);
}
export async function executar(acao) {
  try {
    await acao();
  } catch (e) {
    console.error(e);
    avisar(e.message, true);
  }
}

export function tabela(colunas, linhas) {
  if (!linhas.length) return h("p", { className: "apagado" }, "Nada por aqui ainda.");
  return h("div", { className: "rolagem" }, h("table", {},
    h("thead", {}, h("tr", {}, colunas.map(([titulo]) => h("th", {}, titulo)))),
    h("tbody", {}, linhas.map((l) => h("tr", {}, colunas.map(([, valor]) => h("td", {}, valor(l))))))));
}
export const acoes = (...botoes) => h("div", { className: "linha" }, botoes);

/** Formulario a partir de uma descricao de campos: { n: nome, l: rotulo, t: tipo, o: opcoes, v: padrao }. */
export function formulario(campos, valores, titulo, aoEnviar) {
  const controles = campos.map((c) => {
    let v = valores?.[c.n] ?? c.v ?? "";
    if (c.t === "select") return [c, lista(c.o, v || undefined)];
    if (c.t === "checkbox") return [c, entrada({ type: "checkbox", checked: v === "" ? true : v })];
    if (c.t === "dinheiro") return [c, entrada({ type: "number", step: "0.01", min: "0", value: v === "" ? "" : v / 100 })];
    if (c.t === "datahora") return [c, entrada({ type: "datetime-local", value: v ? paraLocal(v) : "" })];
    if (c.t === "lista") return [c, entrada({ value: [].concat(v).join(", "), placeholder: "separado por virgula" })];
    return [c, entrada({ type: c.t || "text", value: v })];
  });
  const form = h("form", {},
    controles.map(([c, el]) => h("label", { className: c.t === "checkbox" ? "marcar" : "" }, c.l, el)),
    h("button", { className: "principal" }, titulo));
  form.onsubmit = (ev) => {
    ev.preventDefault();
    const corpo = {};
    for (const [c, el] of controles) {
      if (c.t === "checkbox") corpo[c.n] = el.checked;
      else if (c.t === "number") corpo[c.n] = el.value === "" ? null : Number(el.value);
      else if (c.t === "dinheiro") corpo[c.n] = Math.round(Number(el.value) * 100);
      else if (c.t === "datahora") corpo[c.n] = el.value ? new Date(el.value).toISOString() : null;
      else if (c.t === "lista") corpo[c.n] = el.value.split(",").map((s) => s.trim()).filter(Boolean);
      else corpo[c.n] = el.value === "" ? null : el.value;
    }
    executar(() => aoEnviar(corpo));
  };
  return form;
}

/** Tela de CRUD: formulario de criacao/edicao + tabela. */
export async function crud(destino, { titulo, url, campos, camposEdicao, colunas, extras = () => [], podeEditar = admin() }) {
  const itens = await api("GET", url);
  const editor = h("div");
  const abrir = (item) => {
    editor.replaceChildren(
      h("h3", {}, item ? "Editar" : "Novo"),
      formulario(item ? camposEdicao || campos : campos, item, item ? "Salvar" : "Criar", async (corpo) => {
        await api(item ? "PUT" : "POST", item ? `${url}/${item.id}` : url, corpo);
        avisar("Salvo!");
        await mostrar();
      }),
      item ? botao("Cancelar edicao", () => abrir(null)) : "");
  };
  if (podeEditar) abrir(null);
  destino.append(h("section", { className: "caixa" }, h("h2", {}, titulo), editor,
    tabela([...colunas, ["Acoes", (item) => acoes(
      extras(item),
      podeEditar && botao("Editar", () => { abrir(item); editor.scrollIntoView(); }),
      podeEditar && botao("Excluir", async () => {
        if (!confirm("Excluir?")) return;
        await api("DELETE", `${url}/${item.id}`);
        await mostrar();
      }, "perigo"))]], itens)));
}
