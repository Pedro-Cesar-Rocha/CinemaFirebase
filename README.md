# CinemaFirebase

API REST de um sistema de cinema em **Java 21 + Spring Boot 4**, com o **Firebase** como plataforma.

## Recursos do Firebase utilizados

| Recurso | Onde é usado |
|---|---|
| Authentication | Login por e-mail/senha e Google; papéis em *custom claims* (`ADMIN`, `ATENDENTE`, `CLIENTE`); revogação de tokens; link de redefinição de senha |
| Cloud Firestore | Banco principal: transações, lotes, subcoleções, consulta de grupo de coleções, agregações (`count`, `sum`, `average`), paginação por cursor, índices compostos, TTL, listener em tempo real |
| Realtime Database | Contadores de ocupação ao vivo por sessão |
| Cloud Storage | Pôsteres dos filmes |
| Cloud Functions (2ª geração e gatilho de Auth) | Gatilhos de Auth, Firestore e Storage, funções agendadas e função chamável (pasta `functions/`) |
| Cloud Messaging | Push de compra e cancelamento, tópico `estreias`, campanhas |
| Remote Config | Regras de negócio ajustáveis sem novo deploy |
| App Check | Filtro opcional na API (`CINEMA_APP_CHECK=true`) e na função chamável |
| Security Rules | Firestore, Storage e Realtime Database (pasta `firebase/`) |
| Emulator Suite | Portas configuradas em `firebase.json` |

## Documentos (coleções)

| Coleção | Conteúdo | CRUD |
|---|---|---|
| `filmes` | Catálogo | `/api/filmes` |
| `filmes/{id}/avaliacoes` | Notas dos clientes | `/api/filmes/{id}/avaliacoes` |
| `salas` | Layout e tipo das salas | `/api/salas` |
| `sessoes` | Programação | `/api/sessoes` |
| `sessoes/{id}/assentos` | Assentos reservados e vendidos | `/api/sessoes/{id}/reservas` |
| `ingressos` | Vendas | `/api/ingressos` |
| `clientes` | Perfis | `/api/clientes` |
| `clientes/{uid}/notificacoes` | Histórico de push | `/api/notificacoes` |
| `produtos` | Bomboniere | `/api/produtos` |
| `pedidos` | Pedidos da bomboniere | `/api/pedidos` |
| `cupons` | Descontos | `/api/cupons` |
| `cpfs` | Índice de unicidade de CPF | interno |
| `auditoria` | Trilha gravada pelas Functions | `/api/relatorios/auditoria` |

## Regras de negócio

**Programação**
- Duas sessões não se sobrepõem na mesma sala (duração do filme + limpeza).
- 3D só em sala 3D ou IMAX. Filme encerrado e sala inativa não recebem sessões.
- Sessão com assentos ocupados não muda filme, sala, horário nem formato.
- Filme ou sala com sessões futuras não pode ser excluído.

**Venda**
- Reserva temporária de assento (10 min). A compra é uma transação: o mesmo assento não é vendido duas vezes.
- Máximo de 6 ingressos por compra; vendas encerram 15 min após o início.
- Filmes 16+ e 18+ exigem data de nascimento compatível.
- Preço = base × tipo de sala (2D 100%, 3D 125%, IMAX 150%, VIP 180%). Meia-entrada e quarta-feira dão 50% e **não acumulam**. Cupom incide por último.
- Meia-entrada exige documento. Cada real gasto vale 1 ponto de fidelidade.
- Cliente cancela até 2 h antes. Cancelar a sessão estorna todos os ingressos.
- Check-in aceita cada código uma vez, de 60 min antes até o fim da sessão.

**Outras**
- Só avalia quem assistiu (ingresso validado), uma nota por filme.
- Pedido baixa o estoque na mesma transação; cancelar devolve.
- CPF válido e único. CPF e data de nascimento só são corrigidos por administrador.
- Conta com ingresso para sessão futura não pode ser excluída.

Os números acima vêm do Remote Config (`firebase/remoteconfig.template.json`).

## Como executar

### 1. Chave de administrador

No console do Firebase: **Configurações do projeto → Contas de serviço → Gerar nova chave privada**.
Salve como `%USERPROFILE%\cinema-secrets\serviceAccount.json` (ou aponte `FIREBASE_CREDENTIALS`).
**Nunca coloque esse arquivo no repositório.**

### 2. Publicar regras, índices e Functions

Necessário uma vez (e a cada mudança). Requer Node 22+ e o plano Blaze.

```powershell
npm install -g firebase-tools
```
```powershell
firebase login
```
```powershell
npm --prefix functions install
```
```powershell
firebase deploy
```

Os índices levam alguns minutos para ficar prontos. Sem eles, várias consultas falham com `FAILED_PRECONDITION`.

No **primeiro** deploy de um projeto, algumas Functions podem falhar com "Permission denied while using the Eventarc Service Agent". É a propagação de permissões do Google: espere alguns minutos e rode `firebase deploy --only functions` de novo.

### 3. Subir a API

Defina o primeiro administrador (criado ou promovido na subida) e execute:

```powershell
$env:CINEMA_ADMIN_EMAIL = "admin@cinema.test"; $env:CINEMA_ADMIN_SENHA = "escolha-uma-senha"; .\mvnw.cmd spring-boot:run
```

A API responde em `http://localhost:8081`. Se o Maven reclamar do `JAVA_HOME`, aponte-o para um JDK 21.

### Testes unitários

```powershell
.\mvnw.cmd test
```

## Front de testes

Com a API no ar, abra `http://localhost:8081`. É HTML, CSS e JavaScript puro (`src/main/resources/static`), com o SDK Web do Firebase para o login (e-mail ou Google), o mapa de assentos em tempo real (Firestore) e os contadores ao vivo (Realtime Database). As telas de administração aparecem para quem tem o papel `ADMIN`.

## Massa de teste

Com a API no ar (e Node 18 ou mais novo):

```bash
node scripts/popular-dados.mjs
```

O script cria 12 filmes reais (sinopse e pôster obtidos da Wikipédia, com o pôster enviado ao Storage),
salas, produtos, cupons, sessões para os próximos 7 dias, clientes, ingressos, check-ins, avaliações e
pedidos. Tudo passa pela própria API, então as regras de negócio valem também para os dados de teste.
Ele lê as credenciais de `postman/cinema.local.postman_environment.json` (veja a seção Postman).

Os filmes e produtos já existentes não são duplicados, mas sessões, ingressos e pedidos são acrescentados
a cada execução. Os pôsteres são protegidos por direitos autorais: use-os apenas em ambiente de teste.

## Postman

1. Importe `postman/CinemaFirebase.postman_collection.json`.
2. Importe `postman/cinema.exemplo.postman_environment.json` e preencha `apiKey` (Chave de API da Web, em Configurações do projeto), `adminEmail`, `adminSenha` e `senhaCliente`. Se existir o arquivo `cinema.local.postman_environment.json` (fora do Git), importe-o: já vem preenchido.
3. **Run collection**, com a pasta `99 - Manuais` desmarcada. As requisições dependem umas das outras e devem rodar em ordem.

### Login com Google

1. No Google Cloud Console, em **APIs e serviços → Credenciais**, abra o cliente OAuth "Web client (auto created by Google Service)" e adicione o URI de redirecionamento `https://developers.google.com/oauthplayground`.
2. No [OAuth Playground](https://developers.google.com/oauthplayground), clique na engrenagem, marque **Use your own OAuth credentials** e informe o ID e a chave secreta do cliente.
3. Autorize os escopos `openid email profile`, troque o código e copie o `id_token`.
4. Cole em `googleIdToken` e execute **99 → Login com Google**. Depois chame **Meu perfil**.

## Estrutura

Arquitetura **MVC** em camadas, com [Lombok](https://projectlombok.org/) para construtores, getters, builders e loggers.
Cada requisição segue `controller → service → repository → Firebase`.

```
src/main/java/com/ifgoiano/cinemafirebase
  controller/     endpoints REST: recebem a requisição e delegam ao service
  service/        regras de negócio e transações
    regra/        cálculos puros (preço, conflito de horário)
  repository/     acesso ao Firestore, Realtime Database e Cloud Storage
  model/          documentos do domínio (records com @Builder) e enums
  dto/request/    corpos de requisição, com validação
  dto/response/   respostas que não são documentos
  security/       tokens do Firebase, usuário autenticado, App Check
  config/         Admin SDK, Spring Security, administrador inicial
  exception/      erros da API (ProblemDetail)
  util/           mapeamento record ↔ documento, CPF
src/main/resources/static      View (front de testes)
  index.html, css/
  js/main.js      navegação entre as telas
  js/views/       uma tela por arquivo
  js/components/  tabela, formulário, CRUD, janelas, rótulos
  js/services/    chamadas à API
  js/core/        estado compartilhado
  js/config/      SDK Web do Firebase
firebase/         regras, índices e template do Remote Config
functions/        Cloud Functions (Node)
postman/          collection e ambiente
```

No IntelliJ, o suporte a Lombok já vem instalado; aceite habilitar o processamento de anotações se ele pedir.
