import { collection, onSnapshot } from "https://www.gstatic.com/firebasejs/13.5.0/firebase-firestore.js";
import { ref, onValue } from "https://www.gstatic.com/firebasejs/13.5.0/firebase-database.js";
import { db, rtdb } from "../config/firebase.js";
import { papel, ouvintes, parar, equipe, mostrar, definirAba } from "../core/estado.js";
import { api } from "../services/api.js";
import { h, botao, campo, entrada, lista, reais, data, selo, modal, avisar } from "../components/ui.js";
import { FORMATO, IDIOMA, TIPO_INGRESSO } from "../components/rotulos.js";

/** Mapa de assentos em tempo real: Firestore (assentos) e Realtime Database (contadores). */
export async function assentos(sessao, sala) {
  parar();
  if (!sala) throw new Error("A sala desta sessão foi excluída");
  const janela = modal(sessao.filmeTitulo, { larga: true, aoFechar: () => { parar(); mostrar(); } });
  const escolhidos = new Map(); // codigo -> { tipo, documento }
  let ocupados = new Map(); // codigo -> situacao
  const mapa = h("div", { className: "mapa" });
  const contadores = h("div", { className: "ao-vivo" });
  const escolhas = h("div", { className: "escolhas" });
  const cupom = entrada({ placeholder: "opcional" });
  const cliente = entrada({ placeholder: "UID (venda no balcão)" });

  const reservar = botao("Reservar", async () => {
    const r = await api("POST", `/api/sessoes/${sessao.id}/reservas`, { assentos: [...escolhidos.keys()] });
    avisar(`Reservado até ${data(r.expiraEm)}`);
  });
  const comprar = botao("Comprar", async () => {
    const ingressos = await api("POST", "/api/ingressos", {
      sessaoId: sessao.id, cupom: cupom.value || null, clienteId: cliente.value || null,
      itens: [...escolhidos].map(([assento, i]) => ({ assento, tipo: i.tipo, documentoMeia: i.documento || null })),
    });
    escolhidos.clear();
    desenhar();
    avisar(`Compra feita: ${reais(ingressos.reduce((t, i) => t + i.valorCentavos, 0))}`);
  }, "principal");

  const assento = (codigo, numero) => {
    const situacao = ocupados.get(codigo);
    return h("button", {
      type: "button", title: codigo, ariaLabel: `Assento ${codigo}`, disabled: situacao === "VENDIDO",
      className: ["assento", situacao === "VENDIDO" && "vendido", situacao === "RESERVADO" && "reservado",
        sala.assentosPcd.includes(codigo) && "pcd", escolhidos.has(codigo) && "escolhido"].filter(Boolean).join(" "),
      onclick: () => {
        if (!escolhidos.delete(codigo)) escolhidos.set(codigo, { tipo: "INTEIRA", documento: "" });
        desenhar();
      },
    }, String(numero));
  };

  const desenhar = () => {
    mapa.replaceChildren(...Array.from({ length: sala.fileiras }, (_, f) => {
      const letra = String.fromCharCode(65 + f);
      return h("div", { className: "fileira" }, h("span", { className: "letra" }, letra),
        Array.from({ length: sala.assentosPorFileira }, (_, n) => assento(letra + (n + 1), n + 1)),
        h("span", { className: "letra" }, letra));
    }));
    escolhas.replaceChildren(...(escolhidos.size ? [...escolhidos].map(([codigo, item]) => {
      const tipo = lista(Object.entries(TIPO_INGRESSO), item.tipo);
      const documento = entrada({ placeholder: "Documento da meia-entrada", value: item.documento, hidden: item.tipo !== "MEIA" });
      tipo.onchange = () => { item.tipo = tipo.value; documento.hidden = item.tipo !== "MEIA"; };
      documento.oninput = () => (item.documento = documento.value);
      return h("div", { className: "escolha" }, selo(codigo, "verde"), tipo, documento);
    }) : [h("p", { className: "suave" }, "Toque nos assentos do mapa para selecionar.")]));
    reservar.disabled = comprar.disabled = !escolhidos.size;
    comprar.textContent = escolhidos.size ? `Comprar (${escolhidos.size})` : "Comprar";
  };

  const legenda = (classe, texto) => h("span", {}, h("i", { className: classe }), texto);
  janela.corpo.append(
    h("p", { className: "suave" },
      `${data(sessao.inicio)} · ${sessao.salaNome} · ${FORMATO[sessao.formato]} ${IDIOMA[sessao.idioma]} · preço base ${reais(sessao.precoCentavos)}`),
    h("div", { className: "tela-cinema" }, "TELA"), mapa,
    h("div", { className: "legenda" }, legenda("", "Livre"), legenda("escolhido", "Sua escolha"),
      legenda("reservado", "Reservado"), legenda("vendido", "Vendido"), legenda("pcd", "PCD")),
    contadores,
    ...(papel
      ? [escolhas, h("div", { className: "compra" }, campo("Cupom", cupom), equipe() && campo("Cliente", cliente),
        botao("Liberar reservas", () => api("DELETE", `/api/sessoes/${sessao.id}/reservas`)), reservar, comprar)
      ]
      : [h("div", { className: "compra" }, h("p", {}, "Entre na sua conta para reservar e comprar."),
        botao("Entrar", async () => { definirAba("entrar"); await mostrar(); }, "principal"))]).filter(Boolean));
  desenhar();

  ouvintes.push(onValue(ref(rtdb, `ocupacao/${sessao.id}`), (no) => {
    const o = no.val();
    contadores.replaceChildren(h("span", { className: "pulso" }), h("span", { className: "suave" }, "Ao vivo"),
      ...(o ? [selo(`${o.livres} livres`, "verde"), selo(`${o.reservados} reservados`, "amarelo"),
        selo(`${o.vendidos} vendidos`, "vermelho")] : [h("span", { className: "suave" }, "sem movimento ainda")]));
  }));
  if (papel) {
    ouvintes.push(onSnapshot(collection(db, "sessoes", sessao.id, "assentos"), (snap) => {
      ocupados = new Map(snap.docs
        .filter((d) => d.data().status === "VENDIDO" || d.data().expiraEm.toMillis() > Date.now())
        .map((d) => [d.id, d.data().status]));
      desenhar();
    }, (e) => avisar(e.message, true)));
  } else {
    const situacao = await api("GET", `/api/sessoes/${sessao.id}/assentos`);
    ocupados = new Map([...situacao.vendidos.map((c) => [c, "VENDIDO"]), ...situacao.reservados.map((c) => [c, "RESERVADO"])]);
    desenhar();
  }
}
