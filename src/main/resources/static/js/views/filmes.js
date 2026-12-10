import { auth } from "../config/firebase.js";
import { papel, admin, mostrar } from "../core/estado.js";
import { api } from "../services/api.js";
import { h, botao, entrada, avisar, executar, tabela, acoes, formulario, crud } from "../components/ui.js";

export async function telaFilmes(destino) {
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

export async function avaliacoes(destino, filme) {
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
