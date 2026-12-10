import { auth } from "../config/firebase.js";

export async function api(metodo, caminho, corpo) {
  const headers = {};
  if (auth.currentUser) headers.Authorization = "Bearer " + (await auth.currentUser.getIdToken());
  const formulario = corpo instanceof FormData;
  if (corpo && !formulario) headers["Content-Type"] = "application/json";
  const r = await fetch(caminho, { method: metodo, headers, body: formulario ? corpo : corpo && JSON.stringify(corpo) });
  const texto = await r.text();
  const json = texto ? JSON.parse(texto) : null;
  if (!r.ok) {
    throw new Error([json?.detail || json?.message || `Erro ${r.status}`, ...(json?.campos || [])].join(" | "));
  }
  return json;
}
