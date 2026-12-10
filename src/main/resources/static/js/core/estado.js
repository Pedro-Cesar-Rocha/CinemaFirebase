// Estado compartilhado entre as telas. Os "export let" sao ligacoes vivas: quem importa ve o valor atual.
export let papel = null; // null = deslogado
export const definirPapel = (valor) => (papel = valor);
export let aba = "filmes";
export const definirAba = (valor) => (aba = valor);
export const equipe = () => papel === "ADMIN" || papel === "ATENDENTE";
export const admin = () => papel === "ADMIN";

export let ouvintes = []; // listeners em tempo real da tela atual
export function parar() {
  ouvintes.forEach((cancelar) => cancelar());
  ouvintes = [];
}

/** Redesenha a tela atual; a implementacao e registrada pelo main.js. */
export let mostrar = async () => {};
export const registrarNavegacao = (funcao) => (mostrar = funcao);
