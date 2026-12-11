# CinemaFirebase

CRUD de cinema em **Java 21 + Spring Boot 4**, para mostrar o básico do **Firebase**.

## Recursos do Firebase

| Recurso | Uso |
|---|---|
| Authentication | Login por e-mail e senha ou Google. A API só aceita requisições com um ID token válido |
| Cloud Firestore | Os 5 documentos (coleções) do sistema |
| Cloud Storage | Somente as fotos dos filmes |

## Documentos (coleções)

| Coleção | Campos | CRUD |
|---|---|---|
| `filmes` | titulo, diretor, duracaoMin, sinopse, posterUrl | `/api/filmes` |
| `salas` | nome, fileiras, assentosPorFileira | `/api/salas` |
| `sessoes` | filmeId, salaId, inicio, precoCentavos | `/api/sessoes` |
| `ingressos` | sessaoId, clienteId, assento | `/api/ingressos` |
| `clientes` | nome, email, telefone | `/api/clientes` |

Cada coleção tem `GET`, `GET /{id}`, `POST`, `PUT /{id}` e `DELETE /{id}`.
A foto do filme é enviada em `POST /api/filmes/{id}/poster` (campo `arquivo`).

Regras: não se vende o mesmo assento duas vezes na mesma sessão (a venda é uma transação do Firestore),
o assento precisa existir na sala, e não se exclui um documento que
outro ainda usa (por exemplo, um filme com sessões).

Perfis de acesso: quem está logado vê filmes, salas e sessões, e compra ingressos para si no botão
**Comprar** da aba Sessões (`POST /api/ingressos/comprar` e `GET /api/ingressos/meus`). Só o **administrador** cadastra, altera e
exclui, e só ele acessa todos os ingressos, clientes e usuários. O papel é um *custom claim* do Authentication; na aba
**Usuários** um administrador promove, rebaixa ou exclui outras contas (`/api/usuarios`). Para o primeiro admin,
suba a aplicação uma vez com a variável `CINEMA_ADMIN_EMAIL`.

Qualquer usuário pode **excluir a própria conta** (`DELETE /api/usuarios/eu`). Excluir uma conta apaga também
os ingressos e o cadastro de cliente dela. O único administrador não pode se excluir.

## Como executar

1. No console do Firebase, em **Configurações do projeto → Contas de serviço**, gere uma chave privada e
   salve como `%USERPROFILE%\cinema-secrets\serviceAccount.json` (ou aponte `FIREBASE_CREDENTIALS`).
   **Nunca coloque esse arquivo no repositório.**
2. Em **Authentication → Método de login**, deixe **E-mail/senha** e **Google** ativados.
3. Suba a aplicação pelo IntelliJ ou com `.\mvnw.cmd spring-boot:run` (JDK 21).
4. Abra `http://localhost:8081` e crie uma conta (com e-mail e senha ou com o Google).

As regras de segurança (pasta `firebase/`) são publicadas com `firebase deploy`.

## Postman

Importe `postman/CinemaFirebase.postman_collection.json`, preencha as variáveis `email` e `senha` de uma
conta de administrador, execute **Login** e depois as pastas na ordem em que aparecem.

## Estrutura

Cada requisição segue `controller → service → repository → Firebase`.

```
src/main/java/com/ifgoiano/cinemafirebase
  controller/   endpoints REST
  service/      validações
  repository/   Firestore e Storage
  model/        os 5 documentos
  security/     verificação do token do Firebase
  config/       Admin SDK e Spring Security
  exception/    erros da API
  util/         conversão record ↔ documento
src/main/resources/static   front: index.html, app.js, style.css
firebase/                   Security Rules
```
