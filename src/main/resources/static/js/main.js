import { onAuthStateChanged, signOut } from "https://www.gstatic.com/firebasejs/13.5.0/firebase-auth.js";
import { auth } from "./config/firebase.js";
import { papel, definirPapel, aba, definirAba, parar, equipe, admin, registrarNavegacao } from "./core/estado.js";
import { h, botao, executar } from "./components/ui.js";
import { telaFilmes } from "./views/filmes.js";
import { telaSessoes } from "./views/sessoes.js";
import { telaIngressos } from "./views/ingressos.js";
import { telaBomboniere } from "./views/bomboniere.js";
import { telaPedidos } from "./views/pedidos.js";
import { telaNotificacoes } from "./views/notificacoes.js";
import { telaPerfil } from "./views/perfil.js";
import { telaSalas } from "./views/salas.js";
import { telaCupons } from "./views/cupons.js";
import { telaClientes } from "./views/clientes.js";
import { telaAdmin } from "./views/admin.js";
import { telaEntrar } from "./views/entrar.js";

const TELAS = [
  ["filmes", "Filmes", telaFilmes, () => true],
  ["sessoes", "Sessoes", telaSessoes, () => true],
  ["bomboniere", "Bomboniere", telaBomboniere, () => true],
  ["ingressos", "Ingressos", telaIngressos, () => !!papel],
  ["pedidos", "Pedidos", telaPedidos, () => !!papel],
  ["notificacoes", "Notificacoes", telaNotificacoes, () => !!papel],
  ["perfil", "Perfil", telaPerfil, () => !!papel],
  ["salas", "Salas", telaSalas, admin],
  ["cupons", "Cupons", telaCupons, admin],
  ["clientes", "Clientes", telaClientes, equipe],
  ["admin", "Painel", telaAdmin, admin],
  ["entrar", "Entrar", telaEntrar, () => !papel],
];

let desenho = 0;
async function desenhar() {
  parar();
  const meu = ++desenho;
  const visiveis = TELAS.filter(([, , , pode]) => pode());
  const atual = visiveis.find(([id]) => id === aba) || visiveis[0];
  document.getElementById("abas").replaceChildren(...visiveis.map(([id, nome]) =>
    botao(nome, async () => { definirAba(id); await desenhar(); }, id === atual[0] ? "ativo" : "")));
  const destino = h("div");
  await executar(() => atual[2](destino));
  if (meu === desenho) document.getElementById("tela").replaceChildren(destino);
}
registrarNavegacao(desenhar);

onAuthStateChanged(auth, async (usuario) => {
  definirPapel(usuario ? (await usuario.getIdTokenResult(true)).claims.papel || "CLIENTE" : null);
  document.getElementById("conta").replaceChildren(usuario
    ? h("div", {}, `${usuario.email} (${papel}) `, botao("Sair", () => signOut(auth)))
    : h("span", { className: "apagado" }, "visitante"));
  await desenhar();
});
