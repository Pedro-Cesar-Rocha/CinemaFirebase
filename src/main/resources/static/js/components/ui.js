import { admin, mostrar } from "../core/estado.js";
import { api } from "../services/api.js";
import { CLASSIFICACAO, STATUS } from "./rotulos.js";

/** Cria elementos sempre com textContent: dados do banco nunca viram HTML. */
const visiveis = (filhos) => filhos.flat(Infinity).filter((f) => ![null, undefined, false, ""].includes(f));
export function h(tag, props = {}, ...filhos) {
  const el = Object.assign(document.createElement(tag), props);
  el.append(...visiveis(filhos));
  return el;
}
/** Troca o conteudo de um elemento, ignorando vazios (replaceChildren escreveria "null"). */
export const preencher = (el, ...filhos) => el.replaceChildren(...visiveis(filhos));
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
export const data = (iso) => (iso ? new Date(iso).toLocaleString("pt-BR", { dateStyle: "short", timeStyle: "short" }) : "-");
export const hora = (iso) => new Date(iso).toLocaleTimeString("pt-BR", { hour: "2-digit", minute: "2-digit" });
export const paraLocal = (iso) => {
  const d = new Date(iso);
  return new Date(d - d.getTimezoneOffset() * 60000).toISOString().slice(0, 16);
};

// ---------- pecas visuais ----------
export const selo = (texto, tom = "") => h("span", { className: `selo ${tom}` }, texto);
export const seloStatus = (status) => selo(...(STATUS[status] || [status]));
export const classificacao = (valor) =>
  h("span", { className: `classif c-${valor}`, title: `Classificação indicativa: ${valor.toLowerCase()}` },
    CLASSIFICACAO[valor] || valor);
export const avatar = (nome, classe = "") =>
  h("span", { className: `avatar ${classe}` }, (nome || "?").trim().charAt(0));
export const estrelas = (nota) =>
  h("span", { className: "estrelas", ariaLabel: `${nota} de 5` }, "★".repeat(Math.round(nota)) + "☆".repeat(5 - Math.round(nota)));
export const vazio = (mensagem, icone = "🎬") => h("div", { className: "vazio" }, h("span", {}, icone), mensagem);
export function medidor(valor, total) {
  const barra = h("div", { className: "medidor-valor" });
  barra.style.width = `${total ? Math.min(100, (valor / total) * 100) : 0}%`;
  return h("div", { className: "medidor" }, h("div", { className: "medidor-trilho" }, barra), `${valor}/${total}`);
}
export const cabecalho = (titulo, subtitulo, ...botoes) =>
  h("div", { className: "cabecalho" },
    h("div", {}, h("h2", {}, titulo), subtitulo && h("p", { className: "suave" }, subtitulo)),
    h("div", { className: "acoes" }, botoes));

/** Botoes de filtro; "aoEscolher" recebe o valor clicado. opcoes: [[valor, texto]]. */
export function filtros(opcoes, ativo, aoEscolher) {
  const barra = h("div", { className: "filtros" });
  const desenhar = (atual) => barra.replaceChildren(...opcoes.map(([valor, texto]) =>
    botao(texto, () => { desenhar(valor); aoEscolher(valor); }, valor === atual ? "ativo" : "")));
  desenhar(ativo);
  return barra;
}

/** Lista que se redesenha conforme o filtro escolhido. */
export function listaFiltrada(opcoes, inicial, itensDe, desenharItens) {
  const area = h("div");
  const mostrarFiltro = (valor) => {
    const itens = itensDe(valor);
    area.replaceChildren(itens.length ? desenharItens(itens) : vazio("Nada por aqui ainda."));
  };
  mostrarFiltro(inicial);
  return h("div", {}, filtros(opcoes, inicial, mostrarFiltro), area);
}

// ---------- janelas e avisos ----------
export function modal(titulo, { larga = false, aoFechar } = {}) {
  const corpo = h("div", { className: "janela-corpo" });
  const fechar = h("button", { type: "button", ariaLabel: "Fechar", onclick: () => janela.close() }, "×");
  const janela = h("dialog", { className: larga ? "janela larga" : "janela" },
    h("div", { className: "janela-topo" }, h("h3", {}, titulo), fechar), corpo);
  janela.addEventListener("close", () => {
    const aviso = document.getElementById("aviso");
    if (janela.contains(aviso)) document.body.append(aviso);
    janela.remove();
    aoFechar?.();
  });
  document.body.append(janela);
  janela.showModal();
  return { corpo, fechar: () => janela.close() };
}
export const fecharModais = () => document.querySelectorAll("dialog[open]").forEach((d) => d.close());

export function avisar(mensagem, erro = false) {
  const el = document.getElementById("aviso");
  // uma janela aberta fica acima de tudo: o aviso precisa estar dentro dela
  (document.querySelector("dialog[open]") || document.body).append(el);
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

// ---------- tabelas e formularios ----------
export function tabela(colunas, linhas) {
  if (!linhas.length) return vazio("Nada por aqui ainda.");
  return h("div", { className: "rolagem" }, h("table", {},
    h("thead", {}, h("tr", {}, colunas.map(([titulo]) => h("th", {}, titulo)))),
    h("tbody", {}, linhas.map((l) => h("tr", {}, colunas.map(([, valor]) => h("td", {}, valor(l))))))));
}
export const acoes = (...botoes) => h("div", { className: "acoes" }, botoes);

/** Formulario a partir de uma descricao de campos: { n: nome, l: rotulo, t: tipo, o: opcoes, v: padrao, cheio }. */
export function formulario(campos, valores, titulo, aoEnviar) {
  const controles = campos.map((c) => {
    let v = valores?.[c.n] ?? c.v ?? "";
    if (c.t === "select") return [c, lista(c.o, v || undefined)];
    if (c.t === "textarea") return [c, h("textarea", { value: v })];
    if (c.t === "checkbox") return [c, entrada({ type: "checkbox", checked: v === "" ? true : v })];
    if (c.t === "dinheiro") return [c, entrada({ type: "number", step: "0.01", min: "0", value: v === "" ? "" : v / 100 })];
    if (c.t === "datahora") return [c, entrada({ type: "datetime-local", value: v ? paraLocal(v) : "" })];
    if (c.t === "lista") return [c, entrada({ value: [].concat(v).join(", "), placeholder: "separado por vírgula" })];
    return [c, entrada({ type: c.t || "text", value: v })];
  });
  const form = h("form", {},
    controles.map(([c, el]) => c.t === "checkbox"
      ? h("label", { className: "marcar" }, el, c.l)
      : h("label", { className: c.cheio ? "cheio" : "" }, c.l, el)),
    h("button", { className: "principal enviar" }, titulo));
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

/**
 * Tela de CRUD: cabecalho com "novo", edicao em janela e a lista.
 * Sem "renderizar" a lista e uma tabela montada a partir de "colunas".
 */
export async function crud(destino, {
  titulo, subtitulo, url, consulta = "", campos, camposEdicao, colunas, renderizar, extras = () => [],
  novo = "Novo", editar = "Editar", podeEditar = admin(),
}) {
  const itens = await api("GET", url + consulta);
  const abrir = (item) => {
    const janela = modal(item ? editar : novo);
    janela.corpo.append(formulario(item ? camposEdicao || campos : campos, item, item ? "Salvar" : "Criar",
      async (corpo) => {
        await api(item ? "PUT" : "POST", item ? `${url}/${item.id}` : url, corpo);
        janela.fechar();
        avisar("Salvo!");
        await mostrar();
      }));
  };
  const botoesDe = (item) => [
    extras(item),
    podeEditar && botao("Editar", () => abrir(item), "pequeno"),
    podeEditar && botao("Excluir", async () => {
      if (!confirm("Excluir?")) return;
      await api("DELETE", `${url}/${item.id}`);
      await mostrar();
    }, "pequeno perigo"),
  ];
  destino.append(
    cabecalho(titulo, subtitulo?.(itens), podeEditar && botao(`+ ${novo}`, () => abrir(null), "principal")),
    renderizar
      ? renderizar(itens, botoesDe)
      : h("section", { className: "cartao" }, tabela([...colunas, ["", (i) => acoes(botoesDe(i))]], itens)));
}
