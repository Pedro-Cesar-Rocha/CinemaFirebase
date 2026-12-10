import { h, data, selo, medidor, crud } from "../components/ui.js";

export async function telaCupons(destino) {
  const comuns = [
    { n: "percentual", l: "Desconto (%)", t: "number", v: 10 },
    { n: "validoAte", l: "Válido até", t: "datahora", v: new Date(Date.now() + 30 * 86400000).toISOString() },
    { n: "usosMaximos", l: "Usos máximos", t: "number", v: 50 },
  ];
  const situacao = (c) => !c.ativo ? selo("Inativo", "vermelho") : new Date(c.validoAte) < Date.now() ? selo("Vencido", "vermelho")
    : c.usos >= c.usosMaximos ? selo("Esgotado", "amarelo") : selo("Válido", "verde");
  await crud(destino, {
    titulo: "Cupons", url: "/api/cupons", novo: "Novo cupom", editar: "Editar cupom",
    subtitulo: (cupons) => `${cupons.length} cupom(ns)`,
    campos: [{ n: "codigo", l: "Código" }, ...comuns],
    camposEdicao: [...comuns, { n: "ativo", l: "Ativo", t: "checkbox" }],
    renderizar: (cupons, botoesDe) => h("div", { className: "grade" }, cupons.map((c) =>
      h("article", { className: "cartao" },
        h("div", { className: "barra" }, h("span", { className: "codigo-cupom" }, c.id), situacao(c)),
        h("p", { className: "desconto" }, `${c.percentual}% OFF`),
        h("p", { className: "suave" }, `Válido até ${data(c.validoAte)}`),
        medidor(c.usos, c.usosMaximos),
        h("div", { className: "acoes" }, botoesDe(c))))),
  });
}
