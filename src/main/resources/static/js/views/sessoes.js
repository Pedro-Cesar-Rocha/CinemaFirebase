import { equipe, admin, mostrar } from "../core/estado.js";
import { api } from "../services/api.js";
import { h, preencher, botao, reais, data, hora, classificacao, seloStatus, medidor, vazio, filtros, tabela, acoes, executar, crud } from "../components/ui.js";
import { FORMATO, IDIOMA, TIPO_SALA } from "../components/rotulos.js";
import { assentos } from "./assentos.js";

// Escolhas lembradas enquanto a pagina estiver aberta
let modo = "programacao";
let diaEscolhido = null;
let filmeFiltrado = null;
export const filtrarPorFilme = (filmeId) => (filmeFiltrado = filmeId);

const chaveDia = (valor) => new Date(valor).toLocaleDateString("en-CA");
const nomeDia = (chave) => {
  if (chave === chaveDia(Date.now())) return "Hoje";
  if (chave === chaveDia(Date.now() + 86400000)) return "Amanhã";
  return new Date(`${chave}T12:00`).toLocaleDateString("pt-BR", { weekday: "short", day: "2-digit", month: "2-digit" });
};

export async function telaSessoes(destino) {
  const [filmes, salas] = await Promise.all([api("GET", "/api/filmes?limite=100"), api("GET", "/api/salas")]);
  const abrirMapa = (s) => assentos(s, salas.find((x) => x.id === s.salaId));

  const programacao = (sessoes) => {
    const area = h("div");
    const desenhar = () => {
      const abertas = sessoes.filter((s) => s.status === "ABERTA" && chaveDia(s.inicio) >= chaveDia(Date.now())
        && (!filmeFiltrado || s.filmeId === filmeFiltrado));
      const dias = [...new Set(abertas.map((s) => chaveDia(s.inicio)))];
      const dia = dias.includes(diaEscolhido) ? diaEscolhido : dias[0];
      const porFilme = Map.groupBy(abertas.filter((s) => chaveDia(s.inicio) === dia), (s) => s.filmeId);
      const filtrado = filmeFiltrado && filmes.find((f) => f.id === filmeFiltrado);
      preencher(area,
        filtrado && h("div", { className: "filtros" },
          botao(`${filtrado.titulo}  ×`, () => { filmeFiltrado = null; desenhar(); }, "ativo")),
        dias.length > 0 && filtros(dias.map((d) => [d, nomeDia(d)]), dia, (d) => { diaEscolhido = d; desenhar(); }),
        porFilme.size ? h("div", { className: "programacao" }, [...porFilme].map(([filmeId, doFilme]) => {
          const filme = filmes.find((f) => f.id === filmeId);
          return h("article", { className: "cartao sessao-filme" },
            filme?.posterUrl ? h("img", { src: filme.posterUrl, alt: "", loading: "lazy" })
              : h("div", { className: "sem-poster" }, doFilme[0].filmeTitulo),
            h("div", {},
              h("h3", {}, filme && classificacao(filme.classificacao), doFilme[0].filmeTitulo),
              filme && h("p", { className: "suave" }, `${filme.duracaoMin} min · ${filme.generos.join(", ")}`),
              h("div", { className: "horarios" }, doFilme.map((s) => h("button", {
                type: "button", className: "horario",
                // a API vende ate 15 minutos depois do inicio
                disabled: !equipe() && new Date(s.inicio) < Date.now() - 15 * 60000,
                onclick: () => executar(() => abrirMapa(s)),
              },
              h("strong", {}, hora(s.inicio)),
              h("small", {}, `${FORMATO[s.formato]} · ${IDIOMA[s.idioma]}`),
              h("small", {}, s.salaNome),
              h("small", {}, `${reais(s.precoCentavos)} · ${s.capacidade - s.assentosVendidos} livres`))))));
        })) : vazio("Nenhuma sessão disponível.", "🎟️"));
    };
    desenhar();
    return area;
  };

  await crud(destino, {
    titulo: "Sessões", url: "/api/sessoes", novo: "Nova sessão", editar: "Editar sessão",
    subtitulo: () => "Escolha o dia e o horário",
    campos: [
      { n: "filmeId", l: "Filme", t: "select", o: filmes.map((f) => [f.id, f.titulo]) },
      { n: "salaId", l: "Sala", t: "select", o: salas.map((s) => [s.id, `${s.nome} (${TIPO_SALA[s.tipo]})`]) },
      { n: "inicio", l: "Início", t: "datahora", v: new Date(Date.now() + 3 * 3600000).toISOString() },
      { n: "formato", l: "Formato", t: "select", o: Object.entries(FORMATO) },
      { n: "idioma", l: "Idioma", t: "select", o: Object.entries(IDIOMA) },
      { n: "precoCentavos", l: "Preço base (R$)", t: "dinheiro", v: 3000 },
    ],
    extras: (s) => [
      botao("Assentos", () => abrirMapa(s), "pequeno"),
      admin() && s.status === "ABERTA" && botao("Cancelar", async () => {
        if (!confirm("Cancelar a sessão e estornar os ingressos?")) return;
        await api("POST", `/api/sessoes/${s.id}/cancelar`);
        await mostrar();
      }, "pequeno"),
    ],
    renderizar: (sessoes, botoesDe) => {
      const area = h("div");
      const desenhar = () => area.replaceChildren(modo === "programacao" || !admin() ? programacao(sessoes)
        : h("section", { className: "cartao" }, tabela([
          ["Filme", (s) => [h("strong", {}, s.filmeTitulo),
            h("p", { className: "suave" }, `${s.salaNome} · ${FORMATO[s.formato]} ${IDIOMA[s.idioma]}`)]],
          ["Início", (s) => h("span", { className: "junto" }, data(s.inicio))],
          ["Preço", (s) => h("span", { className: "junto" }, reais(s.precoCentavos))],
          ["Vendidos", (s) => medidor(s.assentosVendidos, s.capacidade)], ["Situação", (s) => seloStatus(s.status)],
          ["", (s) => acoes(botoesDe(s))],
        ], sessoes)));
      desenhar();
      return h("div", {},
        admin() && filtros([["programacao", "Programação"], ["gerenciar", "Gerenciar"]], modo, (m) => { modo = m; desenhar(); }),
        area);
    },
  });
}
