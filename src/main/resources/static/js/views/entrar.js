import { signInWithEmailAndPassword, signInWithPopup, GoogleAuthProvider, sendPasswordResetEmail } from "https://www.gstatic.com/firebasejs/13.5.0/firebase-auth.js";
import { auth } from "../config/firebase.js";
import { definirAba } from "../core/estado.js";
import { api } from "../services/api.js";
import { h, botao, campo, entrada, avisar, executar, formulario } from "../components/ui.js";

export function telaEntrar(destino) {
  const email = entrada({ type: "email", placeholder: "voce@exemplo.com" });
  const senha = entrada({ type: "password" });
  const entrar = h("form", {}, campo("E-mail", email), campo("Senha", senha), h("button", { className: "principal" }, "Entrar"),
    botao("Entrar com Google", async () => {
      definirAba("perfil"); // definido antes: onAuthStateChanged redesenha durante o popup
      await signInWithPopup(auth, new GoogleAuthProvider());
    }),
    botao("Esqueci a senha", async () => {
      await sendPasswordResetEmail(auth, email.value);
      avisar("Se o e-mail existir, o Firebase enviou o link de redefinicao");
    }));
  entrar.onsubmit = (ev) => {
    ev.preventDefault();
    executar(async () => {
      await signInWithEmailAndPassword(auth, email.value, senha.value);
      definirAba("filmes");
    });
  };
  destino.append(
    h("section", { className: "caixa" }, h("h2", {}, "Entrar"), entrar),
    h("section", { className: "caixa" }, h("h2", {}, "Criar conta"),
      formulario([{ n: "nome", l: "Nome" }, { n: "email", l: "E-mail", t: "email" }, { n: "senha", l: "Senha (8+)", t: "password" },
        { n: "cpf", l: "CPF" }, { n: "dataNascimento", l: "Nascimento", t: "date" }, { n: "telefone", l: "Telefone" }],
      null, "Registrar", async (corpo) => {
        await api("POST", "/api/auth/registrar", corpo);
        await signInWithEmailAndPassword(auth, corpo.email, corpo.senha);
        definirAba("filmes");
      })));
}
