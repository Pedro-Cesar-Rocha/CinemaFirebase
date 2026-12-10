// Coleta filmes reais na Wikipedia (sinopse e poster) e cria uma massa de teste pela API.
// Uso (com a API no ar): node scripts/popular-dados.mjs
// Credenciais: postman/cinema.local.postman_environment.json ou ADMIN_EMAIL, ADMIN_SENHA, API_KEY, SENHA_CLIENTE.
import { existsSync, mkdtempSync, readFileSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";

const API = process.env.API_URL || "http://localhost:8081";
const arquivoEnv = new URL("../postman/cinema.local.postman_environment.json", import.meta.url);
const doPostman = existsSync(arquivoEnv)
  ? Object.fromEntries(JSON.parse(readFileSync(arquivoEnv)).values.map((v) => [v.key, v.value])) : {};
const cfg = {
  apiKey: process.env.API_KEY || doPostman.apiKey,
  adminEmail: process.env.ADMIN_EMAIL || doPostman.adminEmail,
  adminSenha: process.env.ADMIN_SENHA || doPostman.adminSenha,
  senhaCliente: process.env.SENHA_CLIENTE || doPostman.senhaCliente,
};
if (Object.values(cfg).some((v) => !v)) throw new Error("Credenciais ausentes: veja o cabecalho do script");

const CARTAZ = "EM_CARTAZ";
const BREVE = "EM_BREVE";
// en/pt = titulo do artigo na Wikipedia. Classificacoes e duracoes sao aproximadas, para teste.
const FILMES = [
  { en: "Dune: Part Two", titulo: "Duna: Parte Dois", diretor: "Denis Villeneuve", duracaoMin: 166, classificacao: "QUATORZE", generos: ["Ficção científica", "Aventura"], status: CARTAZ, tresD: true },
  { en: "Oppenheimer (film)", titulo: "Oppenheimer", diretor: "Christopher Nolan", duracaoMin: 180, classificacao: "DEZESSEIS", generos: ["Drama", "Biografia"], status: CARTAZ },
  { en: "Inside Out 2", titulo: "Divertida Mente 2", diretor: "Kelsey Mann", duracaoMin: 96, classificacao: "LIVRE", generos: ["Animação", "Comédia"], status: CARTAZ, tresD: true },
  { en: "I'm Still Here (2024 film)", titulo: "Ainda Estou Aqui", diretor: "Walter Salles", duracaoMin: 137, classificacao: "QUATORZE", generos: ["Drama"], status: CARTAZ },
  { en: "Deadpool & Wolverine", titulo: "Deadpool & Wolverine", diretor: "Shawn Levy", duracaoMin: 128, classificacao: "DEZOITO", generos: ["Ação", "Comédia"], status: CARTAZ, tresD: true },
  { en: "Wicked (2024 film)", titulo: "Wicked", diretor: "Jon M. Chu", duracaoMin: 160, classificacao: "LIVRE", generos: ["Musical", "Fantasia"], status: CARTAZ },
  { en: "Interstellar (film)", titulo: "Interestelar", diretor: "Christopher Nolan", duracaoMin: 169, classificacao: "DEZ", generos: ["Ficção científica", "Drama"], status: CARTAZ },
  { en: "Spider-Man: Across the Spider-Verse", titulo: "Homem-Aranha: Através do Aranhaverso", diretor: "Joaquim Dos Santos", duracaoMin: 140, classificacao: "DEZ", generos: ["Animação", "Ação"], status: CARTAZ, tresD: true },
  { en: "Barbie (film)", titulo: "Barbie", diretor: "Greta Gerwig", duracaoMin: 114, classificacao: "DOZE", generos: ["Comédia", "Fantasia"], status: CARTAZ },
  { pt: "O Auto da Compadecida 2", titulo: "O Auto da Compadecida 2", diretor: "Guel Arraes e Flávia Lacerda", duracaoMin: 114, classificacao: "DOZE", generos: ["Comédia"], status: CARTAZ },
  { en: "Avengers: Doomsday", titulo: "Vingadores: Doutor Destino", diretor: "Anthony e Joe Russo", duracaoMin: 160, classificacao: "DOZE", generos: ["Ação", "Aventura"], status: BREVE, tresD: true, estreia: "2026-12-18" },
  { en: "Dune: Part Three", titulo: "Duna: Parte Três", diretor: "Denis Villeneuve", duracaoMin: 165, classificacao: "QUATORZE", generos: ["Ficção científica"], status: BREVE, tresD: true, estreia: "2026-12-18" },
];

// ---------- coleta na Wikipedia ----------
const AGENTE = { "User-Agent": "CinemaFirebaseSeed/1.0 (projeto academico de teste)" };
const pausa = (ms) => new Promise((r) => setTimeout(r, ms));

async function baixar(url) {
  for (let tentativa = 1; ; tentativa++) {
    const r = await fetch(url, { headers: AGENTE });
    if (r.ok) return r;
    if (r.status !== 429 || tentativa === 6) throw new Error(`${r.status} em ${url}`);
    // Respeita o limite de requisicoes: espera o tempo pedido pelo servidor
    const espera = Math.min(Number(r.headers.get("retry-after")) || tentativa * 20, 120);
    console.log(`  limite da Wikipedia, aguardando ${espera}s`);
    await pausa(espera * 1000);
  }
}
async function pagina(idioma, titulo, parametros) {
  const url = `https://${idioma}.wikipedia.org/w/api.php?` + new URLSearchParams({
    action: "query", format: "json", formatversion: "2", redirects: "1", titles: titulo, ...parametros });
  return (await (await baixar(url)).json()).query.pages[0];
}

function resumirSinopse(texto) {
  const secao = texto.split(/\n==\s*(?:Enredo|Sinopse|Premissa|Trama)\s*==\n/)[1];
  const corpo = (secao || texto).split(/\n==/)[0].replace(/\s+/g, " ").trim();
  const frases = corpo.match(/[^.!?]+[.!?]+(\s|$)/g) || [corpo];
  return frases.slice(0, 2).join("").trim().slice(0, 600);
}

async function coletar(filme, pasta) {
  let tituloPt = filme.pt;
  let poster;
  if (filme.en) {
    const en = await pagina("en", filme.en, { prop: "pageimages|langlinks", piprop: "thumbnail", pithumbsize: "500",
      pilicense: "any", lllang: "pt" });
    poster = en.thumbnail?.source;
    tituloPt = en.langlinks?.[0]?.title;
  }
  const pt = tituloPt
    ? await pagina("pt", tituloPt, { prop: "extracts|pageimages", explaintext: "1", piprop: "thumbnail",
      pithumbsize: "500", pilicense: "any" }) : null;
  poster ||= pt?.thumbnail?.source;
  const sinopse = (pt?.extract && resumirSinopse(pt.extract)) || `Filme dirigido por ${filme.diretor}.`;

  if (!poster) return { sinopse, arquivo: null };
  const bytes = Buffer.from(await (await baixar(poster)).arrayBuffer());
  // So aceita o que realmente for imagem (assinatura do arquivo) e couber no limite do Storage
  const tipo = bytes[0] === 0xff && bytes[1] === 0xd8 ? "image/jpeg"
    : bytes.subarray(1, 4).toString() === "PNG" ? "image/png"
    : bytes.subarray(8, 12).toString() === "WEBP" ? "image/webp" : null;
  if (!tipo || bytes.length > 5 * 1024 * 1024) return { sinopse, arquivo: null };
  const arquivo = join(pasta, filme.titulo.replace(/[^\p{L}\p{N}]+/gu, "-") + "." + tipo.split("/")[1]);
  writeFileSync(arquivo, bytes);
  return { sinopse, arquivo, tipo };
}

// ---------- API ----------
async function api(metodo, caminho, { token, corpo, form } = {}) {
  const headers = token ? { Authorization: "Bearer " + token } : {};
  if (corpo) headers["Content-Type"] = "application/json";
  const r = await fetch(API + caminho, { method: metodo, headers, body: form || (corpo && JSON.stringify(corpo)) });
  const texto = await r.text();
  const json = texto ? JSON.parse(texto) : null;
  if (!r.ok) throw Object.assign(new Error(`${metodo} ${caminho}: ${r.status} ${json?.detail || ""}`), { status: r.status });
  return json;
}
/** Para operacoes em que a recusa pela regra de negocio e esperada (conflito, idade, estoque). */
const tentar = (promessa) => promessa.catch((e) => {
  if (![409, 422].includes(e.status)) throw e;
  return null;
});
async function entrar(email, password) {
  const r = await fetch(`https://identitytoolkit.googleapis.com/v1/accounts:signInWithPassword?key=${cfg.apiKey}`, {
    method: "POST", headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ email, password, returnSecureToken: true }) });
  const json = await r.json();
  if (!r.ok) throw new Error(`Login de ${email}: ${json.error?.message}`);
  return { token: json.idToken, uid: json.localId };
}

// Sorteio com semente fixa: a massa gerada e sempre parecida
let semente = 42;
const sorteio = (n) => (semente = (semente * 1103515245 + 12345) % 2147483648) % n;
const um = (lista) => lista[sorteio(lista.length)];

function cpf(i) {
  const n = String(310000000 + i * 7919).split("").map(Number);
  for (let k = 0; k < 2; k++) {
    const r = (n.reduce((s, v, j) => s + v * (n.length + 1 - j), 0) * 10) % 11;
    n.push(r === 10 ? 0 : r);
  }
  return n.join("");
}

const NOMES = ["Ana Souza", "Bruno Lima", "Carla Mendes", "Diego Rocha", "Eduarda Alves", "Felipe Castro",
  "Gabriela Nunes", "Heitor Barbosa", "Isabela Ramos", "João Pedro Dias", "Larissa Moura", "Marcos Vieira",
  "Natália Freitas", "Otávio Cardoso", "Paula Teixeira", "Rafael Gomes", "Sofia Martins", "Thiago Ribeiro"];
const MENORES = new Set(["Heitor Barbosa", "Sofia Martins"]);
const COMENTARIOS = { 5: ["Obra-prima!", "Quero ver de novo.", "Melhor sessão do ano."],
  4: ["Muito bom.", "Vale o ingresso.", "Gostei bastante."], 3: ["Bom, mas longo.", "Esperava mais."] };

async function main() {
  const admin = await entrar(cfg.adminEmail, cfg.adminSenha);
  const A = { token: admin.token };
  const pasta = mkdtempSync(join(tmpdir(), "cinema-posters-"));

  console.log("Filmes e posteres...");
  const existentes = await api("GET", "/api/filmes?limite=100");
  const filmes = [];
  for (const f of FILMES) {
    let filme = existentes.find((e) => e.titulo === f.titulo);
    if (!filme || !filme.posterUrl) {
      const { sinopse, arquivo, tipo } = await coletar(f, pasta);
      filme ||= await api("POST", "/api/filmes", { ...A, corpo: { titulo: f.titulo, sinopse, diretor: f.diretor,
        duracaoMin: f.duracaoMin, classificacao: f.classificacao, generos: f.generos, status: f.status } });
      if (arquivo) {
        const form = new FormData();
        form.append("arquivo", new Blob([readFileSync(arquivo)], { type: tipo }), "poster");
        filme = await api("POST", `/api/filmes/${filme.id}/poster`, { ...A, form });
      }
      console.log(`  ${f.titulo}: ${arquivo ? "poster enviado ao Storage" : "SEM POSTER"}`);
      await pausa(6000);
    }
    filmes.push({ ...f, id: filme.id });
  }
  console.log(`  imagens baixadas em ${pasta}`);

  console.log("Salas, produtos e cupons...");
  const salas = await api("GET", "/api/salas");
  for (const [nome, tipo, fileiras, assentosPorFileira] of [["Sala 1", "PADRAO_2D", 8, 12], ["Sala 2", "SALA_3D", 8, 10],
    ["Sala 3", "PADRAO_2D", 6, 10], ["Sala IMAX", "IMAX", 10, 14], ["Sala VIP", "VIP", 5, 8]]) {
    if (!salas.some((s) => s.nome === nome)) {
      salas.push(await api("POST", "/api/salas", { ...A, corpo: { nome, tipo, fileiras, assentosPorFileira,
        assentosPcd: ["A1", "A2"], ativa: true } }));
    }
  }
  const minhasSalas = salas.filter((s) => /^Sala (1|2|3|IMAX|VIP)$/.test(s.nome));

  const produtos = await api("GET", "/api/produtos");
  for (const [nome, categoria, precoCentavos, estoque] of [["Pipoca pequena", "PIPOCA", 1400, 200],
    ["Pipoca grande com manteiga", "PIPOCA", 2600, 150], ["Refrigerante 500 ml", "BEBIDA", 900, 300],
    ["Água mineral", "BEBIDA", 600, 200], ["Suco natural", "BEBIDA", 1100, 80], ["Chocolate", "DOCE", 800, 120],
    ["Balas de goma", "DOCE", 700, 100], ["Combo casal", "COMBO", 4900, 60]]) {
    if (!produtos.some((p) => p.nome === nome)) {
      produtos.push(await api("POST", "/api/produtos", { ...A, corpo: { nome, categoria, precoCentavos, estoque, ativo: true } }));
    }
  }
  const emDias = (d) => new Date(Date.now() + d * 86400000).toISOString();
  for (const [codigo, percentual, dias, usosMaximos] of [["BEMVINDO10", 10, 60, 500], ["ESTUDANTE20", 20, 90, 100],
    ["SEXTOU15", 15, 30, 50], ["NATAL2025", 25, -300, 100]]) {
    await tentar(api("POST", "/api/cupons", { ...A, corpo: { codigo, percentual, validoAte: emDias(dias), usosMaximos } }));
  }

  console.log("Sessoes...");
  const emCartaz = filmes.filter((f) => f.status === CARTAZ);
  const emBreve = filmes.filter((f) => f.status === BREVE);
  const criar = (filme, sala, inicio) => {
    const tresD = filme.tresD && ["SALA_3D", "IMAX"].includes(sala.tipo);
    return tentar(api("POST", "/api/sessoes", { ...A, corpo: { filmeId: filme.id, salaId: sala.id,
      inicio: inicio.toISOString(), formato: tresD ? "F3D" : "F2D",
      idioma: filme.pt || filme.titulo === "Ainda Estou Aqui" ? "NACIONAL" : um(["DUBLADO", "LEGENDADO"]),
      precoCentavos: um([2400, 2800, 3200, 3600]) } }));
  };
  // Sessoes que comecam em breve: permitem check-in agora e, com isso, avaliacoes
  const agora = [];
  const livres = emCartaz.filter((f) => !["DEZOITO", "DEZESSEIS"].includes(f.classificacao));
  for (const [i, sala] of minhasSalas.entries()) {
    const filme = livres[i % livres.length];
    const s = await criar(filme, sala, new Date(Date.now() + (25 + i * 5) * 60000));
    if (s) agora.push(s);
  }
  // Grade dos proximos 7 dias (horario de Brasilia)
  const grade = [];
  let vez = 0;
  for (let dia = 0; dia < 8; dia++) {
    const data = new Date(Date.now() + dia * 86400000).toLocaleDateString("en-CA", { timeZone: "America/Sao_Paulo" });
    for (const sala of minhasSalas) {
      for (const hora of ["14:00", "17:30", "21:00"]) {
        const inicio = new Date(`${data}T${hora}:00-03:00`);
        if (inicio < Date.now() + 3 * 3600000) continue;
        const estreias = emBreve.filter((f) => data >= f.estreia);
        const filme = estreias.length && vez % 3 === 0 ? um(estreias) : emCartaz[vez % emCartaz.length];
        vez++;
        const s = await criar(filme, sala, inicio);
        if (s) grade.push(s);
      }
    }
  }
  console.log(`  ${agora.length} para hoje agora, ${grade.length} na grade`);

  console.log("Clientes...");
  const clientes = [];
  for (const [i, nome] of NOMES.entries()) {
    const email = nome.normalize("NFD").replace(/[̀-ͯ]/g, "").toLowerCase().replace(/ /g, ".") + "@cinema.test";
    const nascimento = MENORES.has(nome) ? `2013-0${1 + (i % 9)}-15` : `${1970 + sorteio(35)}-0${1 + (i % 9)}-1${i % 9}`;
    await tentar(api("POST", "/api/auth/registrar", { corpo: { nome, email, senha: cfg.senhaCliente, cpf: cpf(i + 1),
      dataNascimento: nascimento, telefone: `629${90000000 + sorteio(9999999)}` } }));
    clientes.push({ nome, email, ...(await entrar(email, cfg.senhaCliente)) });
  }
  const atendente = clientes.at(-1);
  await api("PUT", `/api/clientes/${atendente.uid}/papel`, { ...A, corpo: { papel: "ATENDENTE" } });
  const compradores = clientes.slice(0, -1);

  console.log("Ingressos, check-ins e avaliacoes...");
  const totais = { ingressos: 0, checkins: 0, avaliacoes: 0, cancelados: 0, pedidos: 0 };
  const assentoDe = (sessao) => {
    const sala = minhasSalas.find((s) => s.id === sessao.salaId);
    return String.fromCharCode(65 + sorteio(sala.fileiras)) + (1 + sorteio(sala.assentosPorFileira));
  };
  const comprar = async (cliente, sessao, quantos, cupom = null) => {
    const assentos = [...new Set(Array.from({ length: quantos }, () => assentoDe(sessao)))];
    const lista = await tentar(api("POST", "/api/ingressos", { token: cliente.token, corpo: { sessaoId: sessao.id, cupom,
      itens: assentos.map((assento) => sorteio(3) === 0
        ? { assento, tipo: "MEIA", documentoMeia: "CIE-" + (100000 + sorteio(900000)) }
        : { assento, tipo: "INTEIRA" }) } }));
    totais.ingressos += lista?.length || 0;
    return lista || [];
  };

  for (const [i, cliente] of compradores.entries()) {
    const sessao = agora[i % agora.length];
    if (!sessao) break;
    const [ingresso] = await comprar(cliente, sessao, 1);
    if (!ingresso || i % 5 === 4) continue; // alguns nao aparecem
    await api("POST", "/api/ingressos/validar", { ...A, corpo: { codigo: ingresso.codigo } });
    totais.checkins++;
    const nota = um([5, 5, 4, 4, 4, 3]);
    await api("PUT", `/api/filmes/${sessao.filmeId}/avaliacoes/minha`,
      { token: cliente.token, corpo: { nota, comentario: um(COMENTARIOS[nota]) } });
    totais.avaliacoes++;
  }

  const futuros = [];
  for (const cliente of compradores) {
    for (let k = 0; k < 4; k++) {
      futuros.push(...(await comprar(cliente, um(grade), 1 + sorteio(3), um([null, null, null, "BEMVINDO10", "ESTUDANTE20"])))
        .map((ingresso) => ({ cliente, ingresso })));
    }
  }
  for (const { cliente, ingresso } of futuros.filter((_, i) => i % 11 === 0)) {
    if (await tentar(api("POST", `/api/ingressos/${ingresso.id}/cancelar`, { token: cliente.token }))) totais.cancelados++;
  }
  for (const cliente of compradores.slice(0, 4)) {
    const s = um(grade);
    await tentar(api("POST", `/api/sessoes/${s.id}/reservas`, { token: cliente.token, corpo: { assentos: [assentoDe(s)] } }));
  }

  console.log("Pedidos da bomboniere...");
  const ativos = produtos.filter((p) => p.ativo && p.estoque > 10);
  for (let i = 0; i < 30; i++) {
    const cliente = um(compradores);
    const pedido = await tentar(api("POST", "/api/pedidos", { token: cliente.token, corpo: {
      itens: Array.from({ length: 1 + sorteio(3) }, () => ({ produtoId: um(ativos).id, quantidade: 1 + sorteio(2) })) } }));
    if (!pedido) continue;
    totais.pedidos++;
    if (i % 3 === 0) await api("POST", `/api/pedidos/${pedido.id}/entregar`, A);
    else if (i % 10 === 7) await api("POST", `/api/pedidos/${pedido.id}/cancelar`, { token: cliente.token });
  }

  console.log("Criado:", JSON.stringify(totais));
  console.log("Resumo do banco:", JSON.stringify(await api("GET", "/api/relatorios/resumo", A)));
}

await main();
