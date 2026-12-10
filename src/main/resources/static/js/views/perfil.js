import { signOut } from "https://www.gstatic.com/firebasejs/13.5.0/firebase-auth.js";
import { auth } from "../config/firebase.js";
import { mostrar } from "../core/estado.js";
import { api } from "../services/api.js";
import { h, botao, selo, avatar, avisar, formulario } from "../components/ui.js";
import { PAPEL } from "../components/rotulos.js";

export async function telaPerfil(destino) {
  const eu = await api("GET", "/api/clientes/eu");
  destino.append(
    h("section", { className: "cartao perfil" }, avatar(eu.nome || eu.email, "grande"),
      h("div", {}, h("h2", {}, eu.nome || "Sem nome"), h("p", { className: "suave" }, eu.email),
        selo(PAPEL[eu.papel], "azul"), " ", h("code", {}, `UID ${eu.id}`)),
      h("div", { className: "indicador" }, h("p", {}, "Pontos de fidelidade"), h("strong", {}, String(eu.pontos)))),
    h("section", { className: "cartao" }, h("h3", {}, "Meus dados"),
      formulario([{ n: "nome", l: "Nome" }, { n: "telefone", l: "Telefone" }, { n: "cpf", l: "CPF" },
        { n: "dataNascimento", l: "Nascimento", t: "date" }], eu, "Salvar", async (corpo) => {
        await api("PUT", "/api/clientes/eu", corpo);
        avisar("Perfil salvo");
        await mostrar();
      })),
    botao("Excluir minha conta", async () => {
      if (!confirm("Excluir sua conta definitivamente?")) return;
      await api("DELETE", "/api/clientes/eu");
      await signOut(auth);
    }, "perigo"));
}
