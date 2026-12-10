import { signInWithEmailAndPassword, signInWithPopup, GoogleAuthProvider, sendPasswordResetEmail } from "https://www.gstatic.com/firebasejs/13.5.0/firebase-auth.js";
import { auth } from "../config/firebase.js";
import { definirAba } from "../core/estado.js";
import { api } from "../services/api.js";
import { h, botao, campo, entrada, avisar, executar, cabecalho, formulario } from "../components/ui.js";

export function telaEntrar(destino) {
  const email = entrada({ type: "email", placeholder: "voce@exemplo.com", autocomplete: "email" });
  const senha = entrada({ type: "password", autocomplete: "current-password" });
  const entrar = h("form", {}, campo("E-mail", email), campo("Senha", senha),
    h("button", { className: "principal enviar" }, "Entrar"));
  entrar.onsubmit = (ev) => {
    ev.preventDefault();
    executar(async () => {
      await signInWithEmailAndPassword(auth, email.value, senha.value);
      definirAba("filmes");
    });
  };
  destino.append(
    cabecalho("Bem-vindo", "Entre para reservar assentos, comprar ingressos e avaliar filmes"),
    h("div", { className: "duas-colunas entrada" },
      h("section", { className: "cartao" }, h("h3", {}, "Já tenho conta"), entrar,
        h("div", { className: "alternativas" },
          botao("Entrar com Google", async () => {
            definirAba("perfil"); // definido antes: onAuthStateChanged redesenha durante o popup
            await signInWithPopup(auth, new GoogleAuthProvider());
          }, "google"),
          botao("Esqueci a senha", async () => {
            await sendPasswordResetEmail(auth, email.value);
            avisar("Se o e-mail existir, o Firebase enviou o link de redefinição");
          }))),
      h("section", { className: "cartao" }, h("h3", {}, "Criar conta"),
        formulario([{ n: "nome", l: "Nome", cheio: true }, { n: "email", l: "E-mail", t: "email" },
          { n: "senha", l: "Senha (8+)", t: "password" }, { n: "cpf", l: "CPF" },
          { n: "dataNascimento", l: "Nascimento", t: "date" }, { n: "telefone", l: "Telefone", cheio: true }],
        null, "Registrar", async (corpo) => {
          await api("POST", "/api/auth/registrar", corpo);
          await signInWithEmailAndPassword(auth, corpo.email, corpo.senha);
          definirAba("filmes");
        }))));
}
