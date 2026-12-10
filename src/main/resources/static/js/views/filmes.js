import { auth } from "../config/firebase.js";
import { papel, admin, mostrar, definirAba } from "../core/estado.js";
import { api } from "../services/api.js";
import { h, preencher, botao, entrada, selo, classificacao, avatar, estrelas, vazio, modal, avisar, executar, formulario, crud, listaFiltrada } from "../components/ui.js";
import { STATUS_FILME, CLASSIFICACAO } from "../components/rotulos.js";
import { filtrarPorFilme } from "./sessoes.js";

// em cartaz, depois em breve, depois encerrados
const ordem = (f) => Object.keys(STATUS_FILME).indexOf(f.status);

const capa = (f) => f.posterUrl
  ? h("img", { src: f.posterUrl, alt: `Pôster de ${f.titulo}`, loading: "lazy" })
  : h("div", { className: "sem-poster" }, f.titulo);

const nota = (f) => h("p", { className: "nota" }, f.totalAvaliacoes
  ? [estrelas(f.mediaAvaliacao), ` ${f.mediaAvaliacao.toLocaleString("pt-BR")} (${f.totalAvaliacoes})`]
  : "Sem avaliações");

function enviarPoster(filme) {
  const arquivo = entrada({ type: "file", accept: "image/png,image/jpeg,image/webp" });
  arquivo.onchange = () => executar(async () => {
    const dados = new FormData();
    dados.append("arquivo", arquivo.files[0]);
    await api("POST", `/api/filmes/${filme.id}/poster`, dados);
    avisar("Pôster enviado para o Cloud Storage");
    await mostrar();
  });
  arquivo.click();
}

export async function telaFilmes(destino) {
  await crud(destino, {
    titulo: "Filmes", url: "/api/filmes", consulta: "?limite=100", novo: "Novo filme", editar: "Editar filme",
    subtitulo: (filmes) => `${filmes.filter((f) => f.status === "EM_CARTAZ").length} em cartaz · `
      + `${filmes.filter((f) => f.status === "EM_BREVE").length} em breve`,
    campos: [
      { n: "titulo", l: "Título" }, { n: "diretor", l: "Diretor" },
      { n: "sinopse", l: "Sinopse", t: "textarea", cheio: true },
      { n: "duracaoMin", l: "Duração (min)", t: "number", v: 120 },
      { n: "classificacao", l: "Classificação", t: "select", o: Object.entries(CLASSIFICACAO) },
      { n: "generos", l: "Gêneros", t: "lista" },
      { n: "status", l: "Situação", t: "select", o: Object.entries(STATUS_FILME) },
    ],
    extras: (f) => [admin() && botao("Pôster", () => enviarPoster(f), "pequeno")],
    renderizar: (filmes, botoesDe) => listaFiltrada(
      [["TODOS", "Todos"], ["EM_CARTAZ", "Em cartaz"], ["EM_BREVE", "Em breve"], admin() && ["ENCERRADO", "Encerrados"]].filter(Boolean),
      "TODOS",
      (status) => filmes.filter((f) => status === "TODOS" || f.status === status)
        .sort((a, b) => ordem(a) - ordem(b) || a.titulo.localeCompare(b.titulo)),
      (visiveis) => h("div", { className: "grade-filmes" }, visiveis.map((f) => h("article", { className: "filme" },
        h("button", { type: "button", className: "filme-capa", ariaLabel: `Detalhes de ${f.titulo}`, onclick: () => executar(() => detalhesFilme(f)) },
          capa(f), classificacao(f.classificacao), f.status !== "EM_CARTAZ" && selo(STATUS_FILME[f.status], "azul")),
        h("div", { className: "filme-info" },
          h("h3", {}, f.titulo),
          h("p", { className: "suave" }, `${f.duracaoMin} min · ${f.generos.join(", ")}`),
          nota(f),
          // o admin abre os detalhes pelo poster, para os botoes de gestao caberem na linha
          h("div", { className: "acoes" }, !admin() && botao("Detalhes", () => detalhesFilme(f), "pequeno"), botoesDe(f))))))),
  });
}

/** Sinopse, sessoes e avaliacoes do filme em uma janela. */
async function detalhesFilme(filme) {
  const janela = modal(filme.titulo, { larga: true });
  const avaliacoes = h("div");
  janela.corpo.append(
    h("div", { className: "detalhe" }, capa(filme), h("div", {},
      h("div", { className: "acoes" }, classificacao(filme.classificacao), selo(STATUS_FILME[filme.status]),
        selo(`${filme.duracaoMin} min`)),
      h("p", { className: "suave" }, `${filme.generos.join(", ")} · Direção: ${filme.diretor}`),
      h("p", {}, filme.sinopse),
      filme.status !== "ENCERRADO" && botao("Ver sessões", async () => {
        filtrarPorFilme(filme.id);
        definirAba("sessoes");
        await mostrar();
      }, "principal"))),
    avaliacoes);
  await desenharAvaliacoes(avaliacoes, filme);
}

async function desenharAvaliacoes(destino, filme) {
  const notas = await api("GET", `/api/filmes/${filme.id}/avaliacoes`);
  const remover = (caminho) => botao("Excluir", async () => {
    await api("DELETE", `/api/filmes/${filme.id}/avaliacoes/${caminho}`);
    await desenharAvaliacoes(destino, filme);
  }, "pequeno perigo");
  preencher(destino,
    h("h4", {}, "Avaliações"),
    papel && formulario([
      { n: "nota", l: "Sua nota", t: "select", o: [5, 4, 3, 2, 1].map((n) => [String(n), "★".repeat(n)]) },
      { n: "comentario", l: "Comentário" },
    ], null, "Avaliar", async (corpo) => {
      await api("PUT", `/api/filmes/${filme.id}/avaliacoes/minha`, { ...corpo, nota: Number(corpo.nota) });
      avisar("Avaliação salva. A média é recalculada pela Cloud Function.");
      await desenharAvaliacoes(destino, filme);
    }),
    notas.length ? h("div", {}, notas.map((a) => h("div", { className: "avaliacao" },
      avatar(a.clienteNome),
      h("div", {}, h("strong", {}, a.clienteNome || "Cliente"), " ", estrelas(a.nota),
        h("p", { className: "suave" }, a.comentario || "")),
      a.clienteId === auth.currentUser?.uid ? remover("minha") : admin() && remover(a.clienteId))))
      : vazio("Ninguém avaliou ainda.", "⭐"));
}
