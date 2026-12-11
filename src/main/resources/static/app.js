import { initializeApp } from "https://www.gstatic.com/firebasejs/13.5.0/firebase-app.js";
import {
  getAuth, onAuthStateChanged, signInWithEmailAndPassword, createUserWithEmailAndPassword, signOut,
  GoogleAuthProvider, signInWithPopup,
} from "https://www.gstatic.com/firebasejs/13.5.0/firebase-auth.js";

// Configuracao publica do app Web (nao e segredo)
const auth = getAuth(initializeApp({
  apiKey: "AIzaSyD6B4cqtgV8x6BCUheL-7Xhp7kxUVXknM8",
  authDomain: "cinemafirebase-5c037.firebaseapp.com",
  projectId: "cinemafirebase-5c037",
}));

// Uma tela por colecao. "ref" = campo que guarda o ID de um documento de outra colecao.
const TELAS = {
  filmes: {
    titulo: "Filmes",
    foto: true,
    nome: (f) => f.titulo,
    campos: [
      { nome: "titulo", rotulo: "Título" },
      { nome: "diretor", rotulo: "Diretor" },
      { nome: "duracaoMin", rotulo: "Duração (min)", tipo: "number" },
      { nome: "sinopse", rotulo: "Sinopse" },
    ],
  },
  salas: {
    titulo: "Salas",
    nome: (s) => s.nome,
    campos: [
      { nome: "nome", rotulo: "Nome" },
      { nome: "fileiras", rotulo: "Fileiras", tipo: "number" },
      { nome: "assentosPorFileira", rotulo: "Assentos por fileira", tipo: "number" },
    ],
  },
  sessoes: {
    titulo: "Sessões",
    nome: (s, refs) => `${refs.filmeId[s.filmeId]} - ${refs.salaId[s.salaId]} - ${dataHora(s.inicio)}`,
    campos: [
      { nome: "filmeId", rotulo: "Filme", ref: "filmes" },
      { nome: "salaId", rotulo: "Sala", ref: "salas" },
      { nome: "inicio", rotulo: "Início", tipo: "datetime-local" },
      { nome: "precoCentavos", rotulo: "Preço (R$)", tipo: "preco" },
    ],
  },
  comprar: {
    titulo: "Comprar ingresso",
    campos: [],
  },
  ingressos: {
    soAdmin: true,
    titulo: "Ingressos",
    campos: [
      { nome: "sessaoId", rotulo: "Sessão", ref: "sessoes" },
      { nome: "clienteId", rotulo: "Cliente", ref: "clientes" },
      { nome: "assento", rotulo: "Assento (ex.: A1)" },
    ],
  },
  clientes: {
    soAdmin: true,
    titulo: "Clientes",
    nome: (c) => c.nome,
    campos: [
      { nome: "nome", rotulo: "Nome" },
      { nome: "email", rotulo: "E-mail", tipo: "email" },
      { nome: "telefone", rotulo: "Telefone", opcional: true },
    ],
  },
  usuarios: {
    titulo: "Usuários",
    soAdmin: true,
    campos: [],
  },
};

const $ = (id) => document.getElementById(id);
let aba = "filmes";
let pedido = 0; // descarta respostas de uma aba que ja foi trocada
let admin = false; // so o administrador cadastra, edita e exclui (a API tambem confere)

function criar(tag, props = {}, ...filhos) {
  const el = Object.assign(document.createElement(tag), props);
  el.append(...filhos);
  return el;
}

const avisar = (texto) => ($("aviso").textContent = texto);
const executar = (acao) => acao().catch((e) => avisar(e.message));
const dataHora = (iso) => new Date(iso).toLocaleString("pt-BR", { dateStyle: "short", timeStyle: "short" });

async function api(metodo, caminho, corpo) {
  const foto = corpo instanceof FormData;
  const headers = { Authorization: "Bearer " + (await auth.currentUser.getIdToken()) };
  if (corpo && !foto) headers["Content-Type"] = "application/json";
  const r = await fetch("/api/" + caminho, { method: metodo, headers, body: foto ? corpo : corpo && JSON.stringify(corpo) });
  const texto = await r.text();
  const json = texto ? JSON.parse(texto) : null;
  if (!r.ok) throw new Error([json?.detail || json?.message || `Erro ${r.status}`, ...(json?.campos || [])].join(" | "));
  return json;
}

/** Para cada campo "ref" da tela, devolve { id: texto } dos documentos referenciados. */
async function referencias(tela) {
  const refs = {};
  for (const campo of TELAS[tela].campos.filter((c) => c.ref)) {
    const [itens, dentro] = await Promise.all([api("GET", campo.ref), referencias(campo.ref)]);
    refs[campo.nome] = Object.fromEntries(itens.map((i) => [i.id, TELAS[campo.ref].nome(i, dentro)]));
  }
  return refs;
}

function entrada(campo, valor, refs) {
  if (campo.ref) {
    const select = criar("select", { name: campo.nome, required: true }, criar("option", { value: "" }, "Escolha..."),
      ...Object.entries(refs[campo.nome]).map(([id, texto]) => criar("option", { value: id }, texto)));
    select.value = valor ?? "";
    return select;
  }
  const input = criar("input", { name: campo.nome, required: !campo.opcional, type: campo.tipo || "text" });
  if (campo.tipo === "preco") Object.assign(input, { type: "number", step: "0.01", min: "0" });
  if (valor != null) {
    if (campo.tipo === "preco") input.value = (valor / 100).toFixed(2);
    else if (campo.tipo === "datetime-local") {
      const d = new Date(valor);
      input.value = new Date(d - d.getTimezoneOffset() * 60000).toISOString().slice(0, 16);
    } else input.value = valor;
  }
  return input;
}

function ler(campo, texto) {
  if (campo.tipo === "number") return Number(texto);
  if (campo.tipo === "preco") return Math.round(Number(texto) * 100);
  if (campo.tipo === "datetime-local") return new Date(texto).toISOString();
  return campo.nome === "assento" ? texto.trim().toUpperCase() : texto.trim();
}

function mostrarFormulario(refs, item) {
  const tela = TELAS[aba];
  const form = $("formulario");
  form.replaceChildren(...tela.campos.map((c) => criar("label", {}, c.rotulo, entrada(c, item?.[c.nome], refs))));
  if (tela.foto) {
    form.append(criar("label", {}, "Foto", criar("input", { name: "foto", type: "file", accept: "image/png,image/jpeg,image/webp" })));
  }
  form.append(criar("button", {}, item ? "Salvar" : "Cadastrar"));
  if (item) form.append(criar("button", { type: "button", onclick: () => mostrarFormulario(refs) }, "Cancelar"));

  const colecao = aba;
  form.onsubmit = (evento) => {
    evento.preventDefault();
    executar(async () => {
      avisar("");
      const corpo = Object.fromEntries(tela.campos.map((c) => [c.nome, ler(c, form.elements[c.nome].value)]));
      const salvo = await api(item ? "PUT" : "POST", item ? `${colecao}/${item.id}` : colecao, corpo);
      const arquivo = tela.foto && form.elements.foto.files[0];
      if (arquivo) {
        const dados = new FormData();
        dados.append("arquivo", arquivo);
        await api("POST", `${colecao}/${salvo.id}/poster`, dados);
      }
      await mostrar();
    });
  };
}

const reais = (centavos) => (centavos / 100).toLocaleString("pt-BR", { style: "currency", currency: "BRL" });

/** Compra pelo proprio cliente: escolhe a sessao e um assento livre, e ve os seus ingressos. */
async function mostrarCompra(atual) {
  const [sessoes, filmes, salas, meus] = await Promise.all(["sessoes", "filmes", "salas", "ingressos/meus"].map((c) => api("GET", c)));
  if (atual !== pedido) return;
  const refs = {
    filmeId: Object.fromEntries(filmes.map((f) => [f.id, f.titulo])),
    salaId: Object.fromEntries(salas.map((s) => [s.id, s.nome])),
  };
  const porId = Object.fromEntries(sessoes.map((s) => [s.id, s]));
  const opcao = (value, texto) => criar("option", { value }, texto);

  const sessao = criar("select", { required: true }, opcao("", "Escolha..."),
    ...sessoes.filter((s) => new Date(s.inicio) > Date.now())
      .sort((a, b) => a.inicio.localeCompare(b.inicio))
      .map((s) => opcao(s.id, `${TELAS.sessoes.nome(s, refs)} - ${reais(s.precoCentavos)}`)));
  const assento = criar("select", { required: true }, opcao("", "Escolha a sessão"));
  sessao.onchange = () => executar(async () => {
    const livres = sessao.value ? await api("GET", `sessoes/${sessao.value}/assentos-livres`) : [];
    assento.replaceChildren(opcao("", "Escolha..."), ...livres.map((a) => opcao(a, a)));
  });

  const form = $("formulario");
  form.hidden = false;
  form.replaceChildren(criar("label", {}, "Sessão", sessao), criar("label", {}, "Assento", assento), criar("button", {}, "Comprar"));
  form.onsubmit = (evento) => {
    evento.preventDefault();
    executar(async () => {
      avisar("");
      await api("POST", "ingressos/comprar", { sessaoId: sessao.value, assento: assento.value });
      await mostrar();
    });
  };

  $("lista").append(
    criar("tr", {}, ...["Meus ingressos", "Assento", "Preço"].map((c) => criar("th", {}, c))),
    ...meus.map((i) => {
      const s = porId[i.sessaoId];
      return criar("tr", {},
        criar("td", {}, s ? TELAS.sessoes.nome(s, refs) : "(sessão removida)"),
        criar("td", {}, i.assento),
        criar("td", {}, s ? reais(s.precoCentavos) : "-"));
    }));
}

/** Contas do Authentication: o administrador promove ou rebaixa as outras. */
async function mostrarUsuarios(atual) {
  const usuarios = await api("GET", "usuarios");
  if (atual !== pedido) return;
  const botao = (u) => criar("button", {
    onclick: () => executar(async () => {
      if (!confirm(`${u.admin ? "Remover o administrador de" : "Tornar administrador"} ${u.email}?`)) return;
      avisar("");
      await api(u.admin ? "DELETE" : "PUT", `usuarios/${u.id}/admin`);
      await mostrar();
    }),
  }, u.admin ? "Remover admin" : "Tornar admin");
  $("lista").append(
    criar("tr", {}, ...["E-mail", "Papel", ""].map((c) => criar("th", {}, c))),
    ...usuarios.map((u) => criar("tr", {},
      criar("td", {}, u.email ?? u.id),
      criar("td", {}, u.admin ? "Administrador" : "Usuário"),
      criar("td", {}, u.id === auth.currentUser.uid ? "(você)" : botao(u)))));
}

async function mostrar() {
  const atual = ++pedido;
  const tela = TELAS[aba];
  $("titulo").textContent = tela.titulo;
  $("formulario").replaceChildren();
  $("lista").replaceChildren();
  for (const botao of $("abas").children) botao.classList.toggle("ativa", botao.value === aba);

  if (aba === "comprar") return mostrarCompra(atual);
  if (aba === "usuarios") {
    $("formulario").hidden = true;
    return mostrarUsuarios(atual);
  }

  const [itens, refs] = await Promise.all([api("GET", aba), referencias(aba)]);
  if (atual !== pedido) return;
  $("formulario").hidden = !admin;
  if (admin) mostrarFormulario(refs);

  const texto = (item, c) => {
    if (c.ref) return refs[c.nome][item[c.nome]] ?? "(removido)";
    if (c.tipo === "preco") return (item[c.nome] / 100).toLocaleString("pt-BR", { style: "currency", currency: "BRL" });
    if (c.tipo === "datetime-local") return dataHora(item[c.nome]);
    return item[c.nome] ?? "";
  };
  const colunas = [...(tela.foto ? ["Foto"] : []), ...tela.campos.map((c) => c.rotulo), ...(admin ? [""] : [])];
  $("lista").append(
    criar("tr", {}, ...colunas.map((c) => criar("th", {}, c))),
    ...itens.map((item) => criar("tr", {},
      ...(tela.foto ? [criar("td", {}, item.posterUrl ? criar("img", { src: item.posterUrl, alt: item.titulo }) : "-")] : []),
      ...tela.campos.map((c) => criar("td", {}, String(texto(item, c)))),
      ...(admin ? [criar("td", {},
        criar("button", { onclick: () => mostrarFormulario(refs, item) }, "Editar"),
        criar("button", {
          onclick: () => executar(async () => {
            if (!confirm("Excluir?")) return;
            avisar("");
            await api("DELETE", `${aba}/${item.id}`);
            await mostrar();
          }),
        }, "Excluir"))] : []))));
}

$("abas").append(...Object.entries(TELAS).map(([id, tela]) => criar("button", {
  type: "button",
  value: id,
  onclick: () => { aba = id; avisar(""); executar(mostrar); },
}, tela.titulo)));

$("login").onsubmit = (evento) => {
  evento.preventDefault();
  const { email, senha } = evento.target.elements;
  const entrar = evento.submitter.value === "criar" ? createUserWithEmailAndPassword : signInWithEmailAndPassword;
  avisar("");
  executar(() => entrar(auth, email.value, senha.value));
};
$("google").onclick = () => {
  avisar("");
  executar(() => signInWithPopup(auth, new GoogleAuthProvider()));
};
$("sair").onclick = () => executar(() => signOut(auth));

onAuthStateChanged(auth, (usuario) => executar(async () => {
  // true = busca um token novo, para uma promocao a administrador valer sem sair da conta
  admin = !!usuario && (await usuario.getIdTokenResult(true)).claims.papel === "ADMIN";
  $("login").hidden = !!usuario;
  $("app").hidden = !usuario;
  $("usuario").textContent = usuario ? usuario.email + (admin ? " (administrador)" : "") : "";
  for (const botao of $("abas").children) botao.hidden = !admin && !!TELAS[botao.value].soAdmin;
  aba = "filmes";
  if (usuario) await mostrar();
}));
