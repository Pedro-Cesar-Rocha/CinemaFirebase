import { auth } from "../config/firebase.js";
import { admin, mostrar } from "../core/estado.js";
import { api } from "../services/api.js";
import { h, botao, lista, avisar, executar, tabela } from "../components/ui.js";

export async function telaClientes(destino) {
  const clientes = await api("GET", "/api/clientes?limite=100");
  destino.append(h("section", { className: "caixa" }, h("h2", {}, "Clientes"),
    tabela([["Nome", (c) => c.nome || "-"], ["E-mail", (c) => c.email], ["Pontos", (c) => c.pontos],
      ["Papel", (c) => {
        if (!admin()) return c.papel;
        const sel = lista(["CLIENTE", "ATENDENTE", "ADMIN"], c.papel);
        sel.onchange = () => executar(async () => {
          await api("PUT", `/api/clientes/${c.id}/papel`, { papel: sel.value });
          avisar("Papel alterado. A pessoa precisa entrar de novo.");
        });
        return sel;
      }],
      ["UID", (c) => h("code", {}, c.id)],
      ["Acoes", (c) => admin() && c.id !== auth.currentUser.uid && botao("Excluir", async () => {
        if (!confirm(`Excluir ${c.email}?`)) return;
        await api("DELETE", `/api/clientes/${c.id}`);
        await mostrar();
      }, "perigo")]], clientes)));
}
