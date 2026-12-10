import { signOut } from "https://www.gstatic.com/firebasejs/13.5.0/firebase-auth.js";
import { auth } from "../config/firebase.js";
import { mostrar } from "../core/estado.js";
import { api } from "../services/api.js";
import { h, botao, avisar, formulario } from "../components/ui.js";

export async function telaPerfil(destino) {
  const eu = await api("GET", "/api/clientes/eu");
  destino.append(h("section", { className: "caixa" }, h("h2", {}, "Meu perfil"),
    h("p", { className: "apagado" }, `${eu.email} | ${eu.papel} | ${eu.pontos} pontos | UID ${eu.id}`),
    formulario([{ n: "nome", l: "Nome" }, { n: "telefone", l: "Telefone" }, { n: "cpf", l: "CPF" },
      { n: "dataNascimento", l: "Nascimento", t: "date" }], eu, "Salvar", async (corpo) => {
      await api("PUT", "/api/clientes/eu", corpo);
      avisar("Perfil salvo");
      await mostrar();
    }),
    botao("Excluir minha conta", async () => {
      if (!confirm("Excluir sua conta definitivamente?")) return;
      await api("DELETE", "/api/clientes/eu");
      await signOut(auth);
    }, "perigo")));
}
