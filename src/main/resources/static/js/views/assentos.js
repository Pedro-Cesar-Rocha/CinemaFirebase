import { collection, onSnapshot } from "https://www.gstatic.com/firebasejs/13.5.0/firebase-firestore.js";
import { ref, onValue } from "https://www.gstatic.com/firebasejs/13.5.0/firebase-database.js";
import { db, rtdb } from "../config/firebase.js";
import { papel, ouvintes, parar, equipe } from "../core/estado.js";
import { api } from "../services/api.js";
import { h, botao, campo, entrada, lista, reais, data, avisar } from "../components/ui.js";

/** Mapa de assentos em tempo real: Firestore (assentos) e Realtime Database (contadores). */
export async function assentos(destino, sessao, sala) {
  parar();
  if (!sala) throw new Error("A sala desta sessao foi excluida");
  const escolhidos = new Map(); // codigo -> { tipo, documento }
  let ocupados = new Map(); // codigo -> situacao
  const grade = h("div", { className: "sala" });
  grade.style.gridTemplateColumns = `repeat(${sala.assentosPorFileira}, 44px)`;
  const contadores = h("p", { className: "apagado" });
  const itens = h("div");
  const cupom = entrada({ placeholder: "opcional" });
  const cliente = entrada({ placeholder: "UID (venda no balcao)" });

  const desenhar = () => {
    const botoes = [];
    for (let f = 0; f < sala.fileiras; f++) {
      for (let n = 1; n <= sala.assentosPorFileira; n++) {
        const codigo = String.fromCharCode(65 + f) + n;
        const situacao = ocupados.get(codigo);
        const classe = ["assento", situacao === "VENDIDO" && "vendido", situacao === "RESERVADO" && "reservado",
          sala.assentosPcd.includes(codigo) && "pcd", escolhidos.has(codigo) && "escolhido"].filter(Boolean).join(" ");
        botoes.push(h("button", {
          type: "button", className: classe, disabled: situacao === "VENDIDO",
          onclick: () => {
            if (!escolhidos.delete(codigo)) escolhidos.set(codigo, { tipo: "INTEIRA", documento: "" });
            desenhar();
          },
        }, codigo));
      }
    }
    grade.replaceChildren(...botoes);
    itens.replaceChildren(...[...escolhidos].map(([codigo, item]) => {
      const tipo = lista(["INTEIRA", "MEIA"], item.tipo);
      const documento = entrada({ placeholder: "documento (meia)", value: item.documento });
      tipo.onchange = () => (item.tipo = tipo.value);
      documento.oninput = () => (item.documento = documento.value);
      return h("div", { className: "linha" }, h("strong", {}, codigo), tipo, documento);
    }));
  };

  destino.replaceChildren(h("section", { className: "caixa" },
    h("h2", {}, `${sessao.filmeTitulo} - ${data(sessao.inicio)}`),
    h("p", { className: "tela-cinema" }, "TELA"), grade, contadores,
    h("p", { className: "apagado" }, "Vermelho: vendido. Amarelo: reservado. Verde: sua escolha. Tracejado: PCD."),
    papel
      ? [itens, h("div", { className: "linha" }, campo("Cupom", cupom), equipe() && campo("Cliente", cliente),
        botao("Reservar", async () => {
          const r = await api("POST", `/api/sessoes/${sessao.id}/reservas`, { assentos: [...escolhidos.keys()] });
          avisar(`Reservado ate ${data(r.expiraEm)}`);
        }),
        botao("Liberar minhas reservas", () => api("DELETE", `/api/sessoes/${sessao.id}/reservas`)),
        botao("Comprar", async () => {
          const ingressos = await api("POST", "/api/ingressos", {
            sessaoId: sessao.id, cupom: cupom.value || null, clienteId: cliente.value || null,
            itens: [...escolhidos].map(([assento, i]) => ({ assento, tipo: i.tipo, documentoMeia: i.documento || null })),
          });
          escolhidos.clear();
          desenhar();
          avisar(`Compra feita: ${reais(ingressos.reduce((t, i) => t + i.valorCentavos, 0))}`);
        }, "principal"))]
      : h("p", {}, "Entre na sua conta para reservar e comprar.")));
  desenhar();

  if (papel) {
    ouvintes.push(onSnapshot(collection(db, "sessoes", sessao.id, "assentos"), (snap) => {
      ocupados = new Map(snap.docs
        .filter((d) => d.data().status === "VENDIDO" || d.data().expiraEm.toMillis() > Date.now())
        .map((d) => [d.id, d.data().status]));
      desenhar();
    }, (e) => avisar(e.message, true)));
  } else {
    const mapa = await api("GET", `/api/sessoes/${sessao.id}/assentos`);
    ocupados = new Map([...mapa.vendidos.map((c) => [c, "VENDIDO"]), ...mapa.reservados.map((c) => [c, "RESERVADO"])]);
    desenhar();
  }
  ouvintes.push(onValue(ref(rtdb, `ocupacao/${sessao.id}`), (no) => {
    const o = no.val();
    contadores.textContent = o
      ? `Ao vivo (Realtime Database): ${o.livres} livres, ${o.reservados} reservados, ${o.vendidos} vendidos`
      : "Ao vivo (Realtime Database): sem movimento ainda";
  }));
  destino.scrollIntoView();
}
