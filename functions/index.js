const { initializeApp } = require("firebase-admin/app");
const { getAuth } = require("firebase-admin/auth");
const { getDatabase, ServerValue } = require("firebase-admin/database");
const { getFirestore, FieldValue, Timestamp, AggregateField } = require("firebase-admin/firestore");
const { getMessaging } = require("firebase-admin/messaging");
const { getStorage } = require("firebase-admin/storage");
const { setGlobalOptions, logger } = require("firebase-functions");
const { onDocumentWritten } = require("firebase-functions/v2/firestore");
const { onSchedule } = require("firebase-functions/v2/scheduler");
const { onObjectFinalized } = require("firebase-functions/v2/storage");
const { onCall, HttpsError } = require("firebase-functions/v2/https");
const authV1 = require("firebase-functions/v1");

const REGIAO = "southamerica-east1"; // mesma regiao do Firestore
const REGIAO_BUCKET = "us-east1"; // o gatilho do Storage precisa estar na regiao do bucket
const BUCKET = "cinemafirebase-5c037.firebasestorage.app";

initializeApp({
  databaseURL: "https://cinemafirebase-5c037-default-rtdb.firebaseio.com",
  storageBucket: BUCKET,
});
setGlobalOptions({ region: REGIAO, maxInstances: 3 });

const db = () => getFirestore();

/** Authentication: cria o cadastro de quem se registrou direto pelo SDK ou pelo Google. */
exports.aoCriarUsuario = authV1.region(REGIAO).auth.user().onCreate(async (user) => {
  try {
    await getAuth().getUser(user.uid); // o cadastro pode ter sido desfeito pela API
    await db().doc(`clientes/${user.uid}`).create({
      nome: user.displayName || null,
      email: user.email || null,
      cpf: null,
      dataNascimento: null,
      telefone: null,
      papel: "CLIENTE",
      pontos: 0,
      tokensDispositivo: [],
      criadoEm: FieldValue.serverTimestamp(),
    });
  } catch (erro) {
    if (erro.code !== 6 && erro.code !== "auth/user-not-found") throw erro; // 6 = ja existe
  }
});

/** Realtime Database: contadores ao vivo de cada sessao. */
exports.atualizarOcupacao = onDocumentWritten("sessoes/{sessaoId}/assentos/{codigo}", async (event) => {
  const { sessaoId } = event.params;
  const sessao = await db().doc(`sessoes/${sessaoId}`).get();
  const no = getDatabase().ref(`ocupacao/${sessaoId}`);
  if (!sessao.exists) return no.remove();

  const assentos = await sessao.ref.collection("assentos").get();
  const agora = Date.now();
  let vendidos = 0;
  let reservados = 0;
  assentos.forEach((doc) => {
    if (doc.get("status") === "VENDIDO") vendidos++;
    else if (doc.get("expiraEm").toMillis() > agora) reservados++;
  });
  return no.set({
    vendidos,
    reservados,
    livres: sessao.get("capacidade") - vendidos - reservados,
    atualizadoEm: ServerValue.TIMESTAMP,
  });
});

/** Mantem a nota media do filme com uma consulta de agregacao. */
exports.calcularMediaAvaliacoes = onDocumentWritten("filmes/{filmeId}/avaliacoes/{uid}", async (event) => {
  const filme = db().doc(`filmes/${event.params.filmeId}`);
  const resultado = await filme.collection("avaliacoes")
    .aggregate({ total: AggregateField.count(), media: AggregateField.average("nota") })
    .get();
  if (!(await filme.get()).exists) return;
  const { total, media } = resultado.data();
  await filme.update({ totalAvaliacoes: total, mediaAvaliacao: Math.round((media || 0) * 10) / 10 });
});

/** Cloud Messaging: avisa o topico "estreias" quando um filme entra em cartaz. */
exports.notificarEstreia = onDocumentWritten("filmes/{filmeId}", async (event) => {
  const antes = event.data.before.data();
  const depois = event.data.after.data();
  if (depois?.status !== "EM_CARTAZ" || antes?.status === "EM_CARTAZ") return;
  await getMessaging().send({
    topic: "estreias",
    notification: { title: "Estreia no cinema", body: `${depois.titulo} entrou em cartaz!` },
    data: { filmeId: event.params.filmeId },
  });
});

/** Trilha de auditoria das colecoes de negocio. O ID do evento evita duplicidade. */
const AUDITADAS = ["filmes", "salas", "sessoes", "ingressos", "pedidos", "cupons", "produtos"];
exports.auditarEscrita = onDocumentWritten("{colecao}/{docId}", async (event) => {
  const { colecao, docId } = event.params;
  if (!AUDITADAS.includes(colecao)) return;
  const { before, after } = event.data;
  const acao = !before.exists ? "CRIACAO" : !after.exists ? "EXCLUSAO" : "ALTERACAO";
  await db().doc(`auditoria/${event.id}`).set({
    colecao,
    documentoId: docId,
    acao,
    status: after.exists ? after.get("status") ?? null : null,
    criadoEm: Timestamp.fromDate(new Date(event.time)),
  });
});

/** Agendada: libera reservas vencidas (a politica TTL pode levar ate 24 h para apagar). */
exports.liberarReservasExpiradas = onSchedule("every 5 minutes", async () => {
  const vencidas = await db().collectionGroup("assentos")
    .where("expiraEm", "<=", Timestamp.now()).limit(400).get();
  const lote = db().batch();
  vencidas.forEach((doc) => lote.delete(doc.ref));
  await lote.commit();
  logger.info(`${vencidas.size} reserva(s) liberada(s)`);
});

/** Agendada: encerra as sessoes que ja terminaram. */
exports.encerrarSessoes = onSchedule("every 60 minutes", async () => {
  const passadas = await db().collection("sessoes")
    .where("status", "==", "ABERTA").where("fim", "<", Timestamp.now()).limit(400).get();
  const lote = db().batch();
  passadas.forEach((doc) => lote.update(doc.ref, { status: "ENCERRADA" }));
  await lote.commit();
  logger.info(`${passadas.size} sessao(oes) encerrada(s)`);
});

/** Storage: remove da pasta de posteres o que nao for imagem pequena. */
exports.validarPoster = onObjectFinalized({ region: REGIAO_BUCKET, bucket: BUCKET }, async (event) => {
  const { name, contentType, size } = event.data;
  if (!name.startsWith("posters/")) return;
  if (!/^image\/(png|jpeg|webp)$/.test(contentType || "") || Number(size) > 5 * 1024 * 1024) {
    await getStorage().bucket(event.data.bucket).file(name).delete();
    logger.warn(`Arquivo recusado e removido: ${name}`);
  }
});

/** Funcao chamavel pelo SDK cliente. Ative ENFORCE_APP_CHECK=true para exigir App Check. */
exports.minhasEstatisticas = onCall(
  { enforceAppCheck: process.env.ENFORCE_APP_CHECK === "true" },
  async (request) => {
    if (!request.auth) throw new HttpsError("unauthenticated", "Faca login");
    const uid = request.auth.uid;
    const ingressos = await db().collection("ingressos").where("clienteId", "==", uid).count().get();
    const cliente = await db().doc(`clientes/${uid}`).get();
    return { ingressos: ingressos.data().count, pontos: cliente.get("pontos") || 0 };
  },
);
