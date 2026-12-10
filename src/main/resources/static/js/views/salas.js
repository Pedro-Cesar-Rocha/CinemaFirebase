import { h, selo, crud } from "../components/ui.js";
import { TIPO_SALA } from "../components/rotulos.js";

export async function telaSalas(destino) {
  await crud(destino, {
    titulo: "Salas", url: "/api/salas", novo: "Nova sala", editar: "Editar sala",
    subtitulo: (salas) => `${salas.length} sala(s)`,
    campos: [
      { n: "nome", l: "Nome" }, { n: "tipo", l: "Tipo", t: "select", o: Object.entries(TIPO_SALA) },
      { n: "fileiras", l: "Fileiras", t: "number", v: 5 }, { n: "assentosPorFileira", l: "Assentos por fileira", t: "number", v: 8 },
      { n: "assentosPcd", l: "Assentos PCD", t: "lista", v: "A1" }, { n: "ativa", l: "Ativa", t: "checkbox" },
    ],
    renderizar: (salas, botoesDe) => h("div", { className: "grade" }, salas.map((s) =>
      h("article", { className: s.ativa ? "cartao" : "cartao inativo" },
        h("div", { className: "barra" }, h("h3", {}, s.nome), selo(TIPO_SALA[s.tipo], "azul")),
        h("p", { className: "preco" }, `${s.fileiras * s.assentosPorFileira} lugares`),
        h("p", { className: "suave" }, `${s.fileiras} fileiras × ${s.assentosPorFileira} · PCD: ${s.assentosPcd.join(", ") || "nenhum"}`),
        selo(s.ativa ? "Ativa" : "Inativa", s.ativa ? "verde" : "vermelho"),
        h("div", { className: "acoes" }, botoesDe(s))))),
  });
}
