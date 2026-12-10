import { crud } from "../components/ui.js";

export async function telaSalas(destino) {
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
