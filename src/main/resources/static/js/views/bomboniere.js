import { papel, admin, mostrar } from "../core/estado.js";
import { api } from "../services/api.js";
import { h, botao, reais, selo, avisar, crud, listaFiltrada } from "../components/ui.js";
import { CATEGORIA, ICONE_CATEGORIA } from "../components/rotulos.js";

export async function telaBomboniere(destino) {
  const quantidades = new Map(); // produtoId -> quantidade
  let produtos = [];
  const total = h("span", { className: "preco" });
  const pedir = botao("Fazer pedido", async () => {
    const itens = [...quantidades].filter(([, q]) => q > 0).map(([produtoId, quantidade]) => ({ produtoId, quantidade }));
    const pedido = await api("POST", "/api/pedidos", { itens });
    avisar(`Pedido criado: ${reais(pedido.totalCentavos)}`);
    await mostrar();
  }, "principal");
  const atualizarTotal = () => {
    const soma = produtos.reduce((t, p) => t + p.precoCentavos * (quantidades.get(p.id) || 0), 0);
    total.textContent = reais(soma);
    pedir.disabled = !soma;
  };

  const contador = (p) => {
    const saida = h("output", {}, String(quantidades.get(p.id) || 0));
    const somar = (passo) => {
      const nova = Math.max(0, Math.min(20, p.estoque, (quantidades.get(p.id) || 0) + passo));
      quantidades.set(p.id, nova);
      saida.textContent = nova;
      atualizarTotal();
    };
    return h("div", { className: "contador" },
      h("button", { type: "button", ariaLabel: `Menos ${p.nome}`, onclick: () => somar(-1) }, "−"), saida,
      h("button", { type: "button", ariaLabel: `Mais ${p.nome}`, onclick: () => somar(1) }, "+"));
  };

  await crud(destino, {
    titulo: "Bomboniere", url: "/api/produtos", novo: "Novo produto", editar: "Editar produto",
    subtitulo: () => papel ? "Monte o seu pedido" : "Entre na sua conta para pedir",
    campos: [
      { n: "nome", l: "Nome" }, { n: "categoria", l: "Categoria", t: "select", o: Object.entries(CATEGORIA) },
      { n: "precoCentavos", l: "Preço (R$)", t: "dinheiro" }, { n: "estoque", l: "Estoque", t: "number", v: 10 },
      { n: "ativo", l: "Ativo", t: "checkbox" },
    ],
    renderizar: (itens, botoesDe) => {
      produtos = itens;
      return listaFiltrada([["TODOS", "Tudo"], ...Object.entries(CATEGORIA)], "TODOS",
        (categoria) => itens.filter((p) => categoria === "TODOS" || p.categoria === categoria)
          .sort((a, b) => a.categoria.localeCompare(b.categoria) || a.precoCentavos - b.precoCentavos),
        (visiveis) => h("div", { className: "grade" }, visiveis.map((p) =>
          h("article", { className: p.ativo ? "cartao" : "cartao inativo" },
            h("div", { className: "icone-produto" }, ICONE_CATEGORIA[p.categoria]),
            h("h3", {}, p.nome),
            h("div", { className: "barra" }, h("span", { className: "preco" }, reais(p.precoCentavos)),
              papel && p.ativo && p.estoque > 0 && contador(p)),
            !p.ativo ? selo("Indisponível", "vermelho") : p.estoque === 0 ? selo("Esgotado", "vermelho")
              : h("p", { className: "suave" }, `${p.estoque} em estoque`),
            admin() && h("div", { className: "acoes" }, botoesDe(p))))));
    },
  });
  if (papel) {
    atualizarTotal();
    destino.append(h("div", { className: "cartao barra-pedido" },
      h("div", {}, h("p", { className: "suave" }, "Total do pedido"), total), pedir));
  }
}
