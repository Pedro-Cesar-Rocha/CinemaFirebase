import { admin, mostrar } from "../core/estado.js";
import { api } from "../services/api.js";
import { h, botao, reais, data, crud } from "../components/ui.js";
import { assentos } from "./assentos.js";

export async function telaSessoes(destino) {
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
