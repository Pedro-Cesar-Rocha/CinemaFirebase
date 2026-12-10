import { data, crud } from "../components/ui.js";

export async function telaCupons(destino) {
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
