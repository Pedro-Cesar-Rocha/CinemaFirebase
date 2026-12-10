import { auth } from "../config/firebase.js";
import { admin, mostrar } from "../core/estado.js";
import { api } from "../services/api.js";
import { h, botao, lista, avatar, avisar, executar, cabecalho, tabela } from "../components/ui.js";
import { PAPEL } from "../components/rotulos.js";

export async function telaClientes(destino) {
  const clientes = await api("GET", "/api/clientes?limite=100");
  destino.append(
    cabecalho("Clientes", `${clientes.length} conta(s)`),
    h("section", { className: "cartao" }, tabela([
      ["Cliente", (c) => h("div", { className: "pessoa" }, avatar(c.nome || c.email),
        h("div", {}, h("strong", {}, c.nome || "-"), h("p", { className: "suave" }, c.email)))],
      ["Pontos", (c) => String(c.pontos)],
      ["Papel", (c) => {
        if (!admin()) return PAPEL[c.papel];
        const sel = lista(Object.entries(PAPEL), c.papel);
        sel.onchange = () => executar(async () => {
          await api("PUT", `/api/clientes/${c.id}/papel`, { papel: sel.value });
          avisar("Papel alterado. A pessoa precisa entrar de novo.");
        });
        return sel;
      }],
      ["UID", (c) => h("code", { title: c.id }, `${c.id.slice(0, 8)}…`)],
      ["", (c) => admin() && c.id !== auth.currentUser?.uid && botao("Excluir", async () => {
        if (!confirm(`Excluir ${c.email}?`)) return;
        await api("DELETE", `/api/clientes/${c.id}`);
        await mostrar();
      }, "pequeno perigo")],
    ], clientes)));
}
