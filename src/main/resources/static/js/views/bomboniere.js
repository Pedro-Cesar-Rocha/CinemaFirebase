import { papel, mostrar } from "../core/estado.js";
import { api } from "../services/api.js";
import { botao, entrada, reais, avisar, crud } from "../components/ui.js";

export async function telaBomboniere(destino) {
  const quantidades = new Map();
  await crud(destino, {
    titulo: "Bomboniere", url: "/api/produtos",
    campos: [
      { n: "nome", l: "Nome" }, { n: "categoria", l: "Categoria", t: "select", o: ["PIPOCA", "BEBIDA", "DOCE", "COMBO"] },
      { n: "precoCentavos", l: "Preco (R$)", t: "dinheiro" }, { n: "estoque", l: "Estoque", t: "number", v: 10 },
      { n: "ativo", l: "Ativo", t: "checkbox" },
    ],
    colunas: [["Nome", (p) => p.nome], ["Categoria", (p) => p.categoria], ["Preco", (p) => reais(p.precoCentavos)],
      ["Estoque", (p) => p.estoque], ["Ativo", (p) => (p.ativo ? "sim" : "nao")],
      ["Pedir", (p) => {
        const q = entrada({ type: "number", min: "0", max: "20", value: "0", style: "width:70px" });
        quantidades.set(p.id, q);
        return q;
      }]],
  });
  if (papel) {
    destino.append(botao("Fazer pedido", async () => {
      const itens = [...quantidades].map(([produtoId, q]) => ({ produtoId, quantidade: Number(q.value) }))
        .filter((i) => i.quantidade > 0);
      const pedido = await api("POST", "/api/pedidos", { itens });
      avisar(`Pedido criado: ${reais(pedido.totalCentavos)}`);
      await mostrar();
    }, "principal"));
  }
}
