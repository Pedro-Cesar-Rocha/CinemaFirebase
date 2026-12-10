import { initializeApp } from "https://www.gstatic.com/firebasejs/13.5.0/firebase-app.js";
import {
  getAuth, onAuthStateChanged, signInWithEmailAndPassword, signInWithPopup, GoogleAuthProvider,
  sendPasswordResetEmail, signOut,
} from "https://www.gstatic.com/firebasejs/13.5.0/firebase-auth.js";
import { getFirestore, collection, onSnapshot } from "https://www.gstatic.com/firebasejs/13.5.0/firebase-firestore.js";
import { getDatabase, ref, onValue } from "https://www.gstatic.com/firebasejs/13.5.0/firebase-database.js";
import { firebaseConfig } from "./firebase-config.js";

const app = initializeApp(firebaseConfig);
const auth = getAuth(app);
const db = getFirestore(app);
const rtdb = getDatabase(app);

let papel = null; // null = deslogado
let aba = "filmes";
let ouvintes = []; // listeners em tempo real da tela atual

// ---------- utilitarios ----------
/** Cria elementos sempre com textContent: dados do banco nunca viram HTML. */
function h(tag, props = {}, ...filhos) {
  const el = Object.assign(document.createElement(tag), props);
  el.append(...filhos.flat(Infinity).filter((f) => ![null, undefined, false, ""].includes(f)));
  return el;
}
const botao = (texto, acao, classe = "") =>
  h("button", { type: "button", className: classe, onclick: () => executar(acao) }, texto);
const campo = (rotulo, controle) => h("label", {}, rotulo, controle);
const entrada = (props = {}) => h("input", props);
const lista = (opcoes, valor) => {
  const sel = h("select", {}, opcoes.map((o) => {
    const [v, t] = Array.isArray(o) ? o : [o, o];
    return h("option", { value: v }, t);
  }));
  if (valor !== undefined) sel.value = valor;
  return sel;
};
const reais = (centavos) => (centavos / 100).toLocaleString("pt-BR", { style: "currency", currency: "BRL" });
const data = (iso) => (iso ? new Date(iso).toLocaleString("pt-BR") : "-");
const paraLocal = (iso) => {
  const d = new Date(iso);
  return new Date(d - d.getTimezoneOffset() * 60000).toISOString().slice(0, 16);
};
const equipe = () => papel === "ADMIN" || papel === "ATENDENTE";
const admin = () => papel === "ADMIN";

function avisar(mensagem, erro = false) {
  const el = document.getElementById("aviso");
  el.textContent = mensagem;
  el.className = erro ? "erro" : "";
  el.style.display = "block";
  clearTimeout(avisar.t);
  avisar.t = setTimeout(() => (el.style.display = "none"), 6000);
}
async function executar(acao) {
  try {
    await acao();
  } catch (e) {
    console.error(e);
    avisar(e.message, true);
  }
}

async function api(metodo, caminho, corpo) {
  const headers = {};
  if (auth.currentUser) headers.Authorization = "Bearer " + (await auth.currentUser.getIdToken());
  const formulario = corpo instanceof FormData;
  if (corpo && !formulario) headers["Content-Type"] = "application/json";
  const r = await fetch(caminho, { method: metodo, headers, body: formulario ? corpo : corpo && JSON.stringify(corpo) });
  const texto = await r.text();
  const json = texto ? JSON.parse(texto) : null;
  if (!r.ok) {
    throw new Error([json?.detail || json?.message || `Erro ${r.status}`, ...(json?.campos || [])].join(" | "));
  }
  return json;
}

function tabela(colunas, linhas) {
  if (!linhas.length) return h("p", { className: "apagado" }, "Nada por aqui ainda.");
  return h("div", { className: "rolagem" }, h("table", {},
    h("thead", {}, h("tr", {}, colunas.map(([titulo]) => h("th", {}, titulo)))),
    h("tbody", {}, linhas.map((l) => h("tr", {}, colunas.map(([, valor]) => h("td", {}, valor(l))))))));
}
const acoes = (...botoes) => h("div", { className: "linha" }, botoes);

/** Formulario a partir de uma descricao de campos: { n: nome, l: rotulo, t: tipo, o: opcoes, v: padrao }. */
function formulario(campos, valores, titulo, aoEnviar) {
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
async function crud(destino, { titulo, url, campos, camposEdicao, colunas, extras = () => [], podeEditar = admin() }) {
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

// ---------- telas ----------
async function telaFilmes(destino) {
  const detalhe = h("div");
  await crud(destino, {
    titulo: "Filmes", url: "/api/filmes",
    campos: [
      { n: "titulo", l: "Titulo" }, { n: "sinopse", l: "Sinopse" }, { n: "diretor", l: "Diretor" },
      { n: "duracaoMin", l: "Duracao (min)", t: "number", v: 120 },
      { n: "classificacao", l: "Classificacao", t: "select", o: ["LIVRE", "DEZ", "DOZE", "QUATORZE", "DEZESSEIS", "DEZOITO"] },
      { n: "generos", l: "Generos", t: "lista" },
      { n: "status", l: "Status", t: "select", o: ["EM_CARTAZ", "EM_BREVE", "ENCERRADO"] },
    ],
    colunas: [
      ["Poster", (f) => (f.posterUrl ? h("img", { className: "poster", src: f.posterUrl, alt: "" }) : "-")],
      ["Titulo", (f) => f.titulo], ["Duracao", (f) => `${f.duracaoMin} min`], ["Classif.", (f) => f.classificacao],
      ["Status", (f) => f.status], ["Nota", (f) => `${f.mediaAvaliacao} (${f.totalAvaliacoes})`],
    ],
    extras: (f) => [
      botao("Avaliacoes", () => avaliacoes(detalhe, f)),
      admin() && botao("Poster", () => {
        const arquivo = entrada({ type: "file", accept: "image/png,image/jpeg,image/webp" });
        arquivo.onchange = () => executar(async () => {
          const dados = new FormData();
          dados.append("arquivo", arquivo.files[0]);
          await api("POST", `/api/filmes/${f.id}/poster`, dados);
          avisar("Poster enviado para o Cloud Storage");
          await mostrar();
        });
        arquivo.click();
      }),
    ],
  });
  destino.append(detalhe);
}

async function avaliacoes(destino, filme) {
  const notas = await api("GET", `/api/filmes/${filme.id}/avaliacoes`);
  destino.replaceChildren(h("section", { className: "caixa" }, h("h2", {}, `Avaliacoes de ${filme.titulo}`),
    papel && formulario([{ n: "nota", l: "Nota (1 a 5)", t: "number", v: 5 }, { n: "comentario", l: "Comentario" }],
      null, "Avaliar", async (corpo) => {
        await api("PUT", `/api/filmes/${filme.id}/avaliacoes/minha`, corpo);
        avisar("Avaliacao salva. A media e recalculada pela Cloud Function.");
        await avaliacoes(destino, filme);
      }),
    tabela([["Cliente", (a) => a.clienteNome], ["Nota", (a) => a.nota], ["Comentario", (a) => a.comentario || ""],
      ["", (a) => acoes(
        a.clienteId === auth.currentUser?.uid && botao("Excluir", async () => {
          await api("DELETE", `/api/filmes/${filme.id}/avaliacoes/minha`);
          await avaliacoes(destino, filme);
        }, "perigo"),
        admin() && a.clienteId !== auth.currentUser?.uid && botao("Moderar", async () => {
          await api("DELETE", `/api/filmes/${filme.id}/avaliacoes/${a.clienteId}`);
          await avaliacoes(destino, filme);
        }, "perigo"))]], notas)));
}

async function telaSessoes(destino) {
  const detalhe = h("div");
  const [filmes, salas] = await Promise.all([api("GET", "/api/filmes?limite=100"), api("GET", "/api/salas")]);
  const campos = [
    { n: "filmeId", l: "Filme", t: "select", o: filmes.map((f) => [f.id, f.titulo]) },
    { n: "salaId", l: "Sala", t: "select", o: salas.map((s) => [s.id, `${s.nome} (${s.tipo})`]) },
    { n: "inicio", l: "Inicio", t: "datahora", v: new Date(Date.now() + 3 * 3600000).toISOString() },
    { n: "formato", l: "Formato", t: "select", o: [["F2D", "2D"], ["F3D", "3D"]] },
    { n: "idioma", l: "Idioma", t: "select", o: ["DUBLADO", "LEGENDADO", "NACIONAL"] },
    { n: "precoCentavos", l: "Preco base (R$)", t: "dinheiro", v: 3000 },
  ];
  await crud(destino, {
    titulo: "Sessoes", url: "/api/sessoes", campos,
    colunas: [["Filme", (s) => s.filmeTitulo], ["Sala", (s) => s.salaNome], ["Inicio", (s) => data(s.inicio)],
      ["Formato", (s) => `${s.formato.slice(1)} ${s.idioma}`], ["Preco", (s) => reais(s.precoCentavos)],
      ["Vendidos", (s) => `${s.assentosVendidos}/${s.capacidade}`], ["Status", (s) => s.status]],
    extras: (s) => [
      botao("Assentos", () => assentos(detalhe, s, salas.find((x) => x.id === s.salaId)), "principal"),
      admin() && s.status === "ABERTA" && botao("Cancelar sessao", async () => {
        if (!confirm("Cancelar a sessao e estornar os ingressos?")) return;
        await api("POST", `/api/sessoes/${s.id}/cancelar`);
        await mostrar();
      }),
    ],
  });
  destino.append(detalhe);
}

/** Mapa de assentos em tempo real: Firestore (assentos) e Realtime Database (contadores). */
async function assentos(destino, sessao, sala) {
  parar();
  if (!sala) throw new Error("A sala desta sessao foi excluida");
  const escolhidos = new Map(); // codigo -> { tipo, documento }
  let ocupados = new Map(); // codigo -> situacao
  const grade = h("div", { className: "sala" });
  grade.style.gridTemplateColumns = `repeat(${sala.assentosPorFileira}, 44px)`;
  const contadores = h("p", { className: "apagado" });
  const itens = h("div");
  const cupom = entrada({ placeholder: "opcional" });
  const cliente = entrada({ placeholder: "UID (venda no balcao)" });

  const desenhar = () => {
    const botoes = [];
    for (let f = 0; f < sala.fileiras; f++) {
      for (let n = 1; n <= sala.assentosPorFileira; n++) {
        const codigo = String.fromCharCode(65 + f) + n;
        const situacao = ocupados.get(codigo);
        const classe = ["assento", situacao === "VENDIDO" && "vendido", situacao === "RESERVADO" && "reservado",
          sala.assentosPcd.includes(codigo) && "pcd", escolhidos.has(codigo) && "escolhido"].filter(Boolean).join(" ");
        botoes.push(h("button", {
          type: "button", className: classe, disabled: situacao === "VENDIDO",
          onclick: () => {
            if (!escolhidos.delete(codigo)) escolhidos.set(codigo, { tipo: "INTEIRA", documento: "" });
            desenhar();
          },
        }, codigo));
      }
    }
    grade.replaceChildren(...botoes);
    itens.replaceChildren(...[...escolhidos].map(([codigo, item]) => {
      const tipo = lista(["INTEIRA", "MEIA"], item.tipo);
      const documento = entrada({ placeholder: "documento (meia)", value: item.documento });
      tipo.onchange = () => (item.tipo = tipo.value);
      documento.oninput = () => (item.documento = documento.value);
      return h("div", { className: "linha" }, h("strong", {}, codigo), tipo, documento);
    }));
  };

  destino.replaceChildren(h("section", { className: "caixa" },
    h("h2", {}, `${sessao.filmeTitulo} - ${data(sessao.inicio)}`),
    h("p", { className: "tela-cinema" }, "TELA"), grade, contadores,
    h("p", { className: "apagado" }, "Vermelho: vendido. Amarelo: reservado. Verde: sua escolha. Tracejado: PCD."),
    papel
      ? [itens, h("div", { className: "linha" }, campo("Cupom", cupom), equipe() && campo("Cliente", cliente),
        botao("Reservar", async () => {
          const r = await api("POST", `/api/sessoes/${sessao.id}/reservas`, { assentos: [...escolhidos.keys()] });
          avisar(`Reservado ate ${data(r.expiraEm)}`);
        }),
        botao("Liberar minhas reservas", () => api("DELETE", `/api/sessoes/${sessao.id}/reservas`)),
        botao("Comprar", async () => {
          const ingressos = await api("POST", "/api/ingressos", {
            sessaoId: sessao.id, cupom: cupom.value || null, clienteId: cliente.value || null,
            itens: [...escolhidos].map(([assento, i]) => ({ assento, tipo: i.tipo, documentoMeia: i.documento || null })),
          });
          escolhidos.clear();
          desenhar();
          avisar(`Compra feita: ${reais(ingressos.reduce((t, i) => t + i.valorCentavos, 0))}`);
        }, "principal"))]
      : h("p", {}, "Entre na sua conta para reservar e comprar.")));
  desenhar();

  if (papel) {
    ouvintes.push(onSnapshot(collection(db, "sessoes", sessao.id, "assentos"), (snap) => {
      ocupados = new Map(snap.docs
        .filter((d) => d.data().status === "VENDIDO" || d.data().expiraEm.toMillis() > Date.now())
        .map((d) => [d.id, d.data().status]));
      desenhar();
    }, (e) => avisar(e.message, true)));
  } else {
    const mapa = await api("GET", `/api/sessoes/${sessao.id}/assentos`);
    ocupados = new Map([...mapa.vendidos.map((c) => [c, "VENDIDO"]), ...mapa.reservados.map((c) => [c, "RESERVADO"])]);
    desenhar();
  }
  ouvintes.push(onValue(ref(rtdb, `ocupacao/${sessao.id}`), (no) => {
    const o = no.val();
    contadores.textContent = o
      ? `Ao vivo (Realtime Database): ${o.livres} livres, ${o.reservados} reservados, ${o.vendidos} vendidos`
      : "Ao vivo (Realtime Database): sem movimento ainda";
  }));
  destino.scrollIntoView();
}

async function telaIngressos(destino) {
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

async function telaBomboniere(destino) {
  const quantidades = new Map();
  await crud(destino, {
    titulo: "Bomboniere", url: "/api/produtos",
    campos: [
      { n: "nome", l: "Nome" }, { n: "categoria", l: "Categoria", t: "select", o: ["PIPOCA", "BEBIDA", "DOCE", "COMBO"] },
      { n: "precoCentavos", l: "Preco (R$)", t: "dinheiro" }, { n: "estoque", l: "Estoque", t: "number", v: 10 },
      { n: "ativo", l: "Ativo", t: "checkbox" },
    ],
    colunas: [["Nome", (p) => p.nome], ["Categoria", (p) => p.categoria], ["Preco", (p) => reais(p.precoCentavos)],
      ["Estoque", (p) => p.estoque], ["Ativo", (p) => (p.ativo ? "sim" : "nao")],
      ["Pedir", (p) => {
        const q = entrada({ type: "number", min: "0", max: "20", value: "0", style: "width:70px" });
        quantidades.set(p.id, q);
        return q;
      }]],
  });
  if (papel) {
    destino.append(botao("Fazer pedido", async () => {
      const itens = [...quantidades].map(([produtoId, q]) => ({ produtoId, quantidade: Number(q.value) }))
        .filter((i) => i.quantidade > 0);
      const pedido = await api("POST", "/api/pedidos", { itens });
      avisar(`Pedido criado: ${reais(pedido.totalCentavos)}`);
      await mostrar();
    }, "principal"));
  }
}

async function telaPedidos(destino) {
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

async function telaNotificacoes(destino) {
  const notificacoes = await api("GET", "/api/notificacoes");
  destino.append(h("section", { className: "caixa" }, h("h2", {}, "Notificacoes"),
    tabela([["Quando", (n) => data(n.criadoEm)], ["Titulo", (n) => n.titulo], ["Mensagem", (n) => n.corpo],
      ["Lida", (n) => (n.lida ? "sim" : "nao")],
      ["Acoes", (n) => acoes(
        !n.lida && botao("Marcar lida", async () => { await api("PUT", `/api/notificacoes/${n.id}/lida`); await mostrar(); }),
        botao("Excluir", async () => { await api("DELETE", `/api/notificacoes/${n.id}`); await mostrar(); }, "perigo"))]],
    notificacoes)));
}

async function telaPerfil(destino) {
  const eu = await api("GET", "/api/clientes/eu");
  destino.append(h("section", { className: "caixa" }, h("h2", {}, "Meu perfil"),
    h("p", { className: "apagado" }, `${eu.email} | ${eu.papel} | ${eu.pontos} pontos | UID ${eu.id}`),
    formulario([{ n: "nome", l: "Nome" }, { n: "telefone", l: "Telefone" }, { n: "cpf", l: "CPF" },
      { n: "dataNascimento", l: "Nascimento", t: "date" }], eu, "Salvar", async (corpo) => {
      await api("PUT", "/api/clientes/eu", corpo);
      avisar("Perfil salvo");
      await mostrar();
    }),
    botao("Excluir minha conta", async () => {
      if (!confirm("Excluir sua conta definitivamente?")) return;
      await api("DELETE", "/api/clientes/eu");
      await signOut(auth);
    }, "perigo")));
}

async function telaSalas(destino) {
  await crud(destino, {
    titulo: "Salas", url: "/api/salas",
    campos: [
      { n: "nome", l: "Nome" }, { n: "tipo", l: "Tipo", t: "select", o: ["PADRAO_2D", "SALA_3D", "IMAX", "VIP"] },
      { n: "fileiras", l: "Fileiras", t: "number", v: 5 }, { n: "assentosPorFileira", l: "Por fileira", t: "number", v: 8 },
      { n: "assentosPcd", l: "Assentos PCD", t: "lista", v: "A1" }, { n: "ativa", l: "Ativa", t: "checkbox" },
    ],
    colunas: [["Nome", (s) => s.nome], ["Tipo", (s) => s.tipo], ["Lugares", (s) => s.fileiras * s.assentosPorFileira],
      ["Ativa", (s) => (s.ativa ? "sim" : "nao")]],
  });
}

async function telaCupons(destino) {
  const comuns = [
    { n: "percentual", l: "Desconto (%)", t: "number", v: 10 },
    { n: "validoAte", l: "Valido ate", t: "datahora", v: new Date(Date.now() + 30 * 86400000).toISOString() },
    { n: "usosMaximos", l: "Usos maximos", t: "number", v: 50 },
  ];
  await crud(destino, {
    titulo: "Cupons", url: "/api/cupons",
    campos: [{ n: "codigo", l: "Codigo" }, ...comuns],
    camposEdicao: [...comuns, { n: "ativo", l: "Ativo", t: "checkbox" }],
    colunas: [["Codigo", (c) => c.id], ["Desconto", (c) => `${c.percentual}%`], ["Validade", (c) => data(c.validoAte)],
      ["Usos", (c) => `${c.usos}/${c.usosMaximos}`], ["Ativo", (c) => (c.ativo ? "sim" : "nao")]],
  });
}

async function telaClientes(destino) {
  const clientes = await api("GET", "/api/clientes?limite=100");
  destino.append(h("section", { className: "caixa" }, h("h2", {}, "Clientes"),
    tabela([["Nome", (c) => c.nome || "-"], ["E-mail", (c) => c.email], ["Pontos", (c) => c.pontos],
      ["Papel", (c) => {
        if (!admin()) return c.papel;
        const sel = lista(["CLIENTE", "ATENDENTE", "ADMIN"], c.papel);
        sel.onchange = () => executar(async () => {
          await api("PUT", `/api/clientes/${c.id}/papel`, { papel: sel.value });
          avisar("Papel alterado. A pessoa precisa entrar de novo.");
        });
        return sel;
      }],
      ["UID", (c) => h("code", {}, c.id)],
      ["Acoes", (c) => admin() && c.id !== auth.currentUser.uid && botao("Excluir", async () => {
        if (!confirm(`Excluir ${c.email}?`)) return;
        await api("DELETE", `/api/clientes/${c.id}`);
        await mostrar();
      }, "perigo")]], clientes)));
}

async function telaAdmin(destino) {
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

function telaEntrar(destino) {
  const email = entrada({ type: "email", placeholder: "voce@exemplo.com" });
  const senha = entrada({ type: "password" });
  const entrar = h("form", {}, campo("E-mail", email), campo("Senha", senha), h("button", { className: "principal" }, "Entrar"),
    botao("Entrar com Google", async () => {
      aba = "perfil"; // definido antes: onAuthStateChanged redesenha durante o popup
      await signInWithPopup(auth, new GoogleAuthProvider());
    }),
    botao("Esqueci a senha", async () => {
      await sendPasswordResetEmail(auth, email.value);
      avisar("Se o e-mail existir, o Firebase enviou o link de redefinicao");
    }));
  entrar.onsubmit = (ev) => {
    ev.preventDefault();
    executar(async () => {
      await signInWithEmailAndPassword(auth, email.value, senha.value);
      aba = "filmes";
    });
  };
  destino.append(
    h("section", { className: "caixa" }, h("h2", {}, "Entrar"), entrar),
    h("section", { className: "caixa" }, h("h2", {}, "Criar conta"),
      formulario([{ n: "nome", l: "Nome" }, { n: "email", l: "E-mail", t: "email" }, { n: "senha", l: "Senha (8+)", t: "password" },
        { n: "cpf", l: "CPF" }, { n: "dataNascimento", l: "Nascimento", t: "date" }, { n: "telefone", l: "Telefone" }],
      null, "Registrar", async (corpo) => {
        await api("POST", "/api/auth/registrar", corpo);
        await signInWithEmailAndPassword(auth, corpo.email, corpo.senha);
        aba = "filmes";
      })));
}

// ---------- navegacao ----------
const TELAS = [
  ["filmes", "Filmes", telaFilmes, () => true],
  ["sessoes", "Sessoes", telaSessoes, () => true],
  ["bomboniere", "Bomboniere", telaBomboniere, () => true],
  ["ingressos", "Ingressos", telaIngressos, () => !!papel],
  ["pedidos", "Pedidos", telaPedidos, () => !!papel],
  ["notificacoes", "Notificacoes", telaNotificacoes, () => !!papel],
  ["perfil", "Perfil", telaPerfil, () => !!papel],
  ["salas", "Salas", telaSalas, admin],
  ["cupons", "Cupons", telaCupons, admin],
  ["clientes", "Clientes", telaClientes, equipe],
  ["admin", "Painel", telaAdmin, admin],
  ["entrar", "Entrar", telaEntrar, () => !papel],
];

function parar() {
  ouvintes.forEach((cancelar) => cancelar());
  ouvintes = [];
}

let desenho = 0;
async function mostrar() {
  parar();
  const meu = ++desenho;
  const visiveis = TELAS.filter(([, , , pode]) => pode());
  const atual = visiveis.find(([id]) => id === aba) || visiveis[0];
  document.getElementById("abas").replaceChildren(...visiveis.map(([id, nome]) =>
    botao(nome, async () => { aba = id; await mostrar(); }, id === atual[0] ? "ativo" : "")));
  const destino = h("div");
  await executar(() => atual[2](destino));
  if (meu === desenho) document.getElementById("tela").replaceChildren(destino);
}

onAuthStateChanged(auth, async (usuario) => {
  papel = usuario ? (await usuario.getIdTokenResult(true)).claims.papel || "CLIENTE" : null;
  document.getElementById("conta").replaceChildren(usuario
    ? h("div", {}, `${usuario.email} (${papel}) `, botao("Sair", () => signOut(auth)))
    : h("span", { className: "apagado" }, "visitante"));
  await mostrar();
});
