import { onAuthStateChanged, signOut } from "https://www.gstatic.com/firebasejs/13.5.0/firebase-auth.js";
import { auth } from "./config/firebase.js";
import { papel, definirPapel, aba, definirAba, parar, equipe, admin, registrarNavegacao } from "./core/estado.js";
import { h, botao, avatar, executar, fecharModais } from "./components/ui.js";
import { PAPEL } from "./components/rotulos.js";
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

// [id, texto, tela, quem ve, grupo do menu] - sem grupo, a tela nao aparece no menu
const TELAS = [
  ["filmes", "Filmes", telaFilmes, () => true, "publico"],
  ["sessoes", "Sessões", telaSessoes, () => true, "publico"],
  ["bomboniere", "Bomboniere", telaBomboniere, () => true, "publico"],
  ["ingressos", "Ingressos", telaIngressos, () => !!papel, "publico"],
  ["pedidos", "Pedidos", telaPedidos, () => !!papel, "publico"],
  ["notificacoes", "Notificações", telaNotificacoes, () => !!papel, "publico"],
  ["perfil", "Perfil", telaPerfil, () => !!papel, "publico"],
  ["admin", "Painel", telaAdmin, admin, "gestao"],
  ["salas", "Salas", telaSalas, admin, "gestao"],
  ["cupons", "Cupons", telaCupons, admin, "gestao"],
  ["clientes", "Clientes", telaClientes, equipe, "gestao"],
  ["entrar", "Entrar", telaEntrar, () => !papel],
];

let desenho = 0;
async function desenhar() {
  parar();
  fecharModais();
  const meu = ++desenho;
  const visiveis = TELAS.filter(([, , , pode]) => pode());
  const atual = visiveis.find(([id]) => id === aba) || visiveis[0];
  const menu = visiveis.filter(([, , , , grupo]) => grupo);
  document.getElementById("abas").replaceChildren(...menu.flatMap(([id, nome, , , grupo], i) => [
    i > 0 && menu[i - 1][4] !== grupo && h("span", { className: "divisor" }),
    botao(nome, async () => { definirAba(id); await desenhar(); }, id === atual[0] ? "ativo" : ""),
  ]).filter(Boolean));
  const tela = document.getElementById("tela");
  tela.classList.add("carregando");
  const destino = h("div");
  await executar(() => atual[2](destino));
  if (meu !== desenho) return;
  tela.classList.remove("carregando");
  tela.replaceChildren(destino);
}
registrarNavegacao(desenhar);

onAuthStateChanged(auth, async (usuario) => {
  definirPapel(usuario ? (await usuario.getIdTokenResult(true)).claims.papel || "CLIENTE" : null);
  document.getElementById("conta").replaceChildren(usuario
    ? h("div", { className: "conta" }, avatar(usuario.displayName || usuario.email),
      h("div", { className: "conta-dados" }, h("span", {}, usuario.email), h("span", { className: "suave" }, PAPEL[papel])),
      botao("Sair", () => signOut(auth), "pequeno"))
    : botao("Entrar", async () => { definirAba("entrar"); await desenhar(); }, "principal"));
  await desenhar();
});
