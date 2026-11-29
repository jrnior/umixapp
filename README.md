# uMix — Rede Social Musical (Android / Jetpack Compose)

**uMix** é um aplicativo Android desenvolvido em **Kotlin + Jetpack Compose** para descobrir álbuns, ouvir prévias musicais de 30 segundos, publicar avaliações com estrelas, criar playlists, participar de comunidades e interagir com outros usuários.

---

## Funcionalidades implementadas

### 1. Autenticação e Recuperação de Senha (Firebase Auth + Firestore)
- Cadastro de conta (`SignUpScreen`) com cálculo automático de signo e criação de `@usuário` único.
- Login por **e-mail** ou **`@usuário`** (`SignInScreen`).
- **Esqueci minha senha** funcional: diálogo integrado que resolve `@usuário` ou e-mail e dispara o e-mail de redefinição via `FirebaseAuth.sendPasswordResetEmail`.
- Restauração automática de sessão ao abrir o app.

### 2. Banco de Dados Real na Nuvem (Cloud Firestore)
- Perfis privados (`users/{uid}`) e públicos (`users_public/{uid}`).
- Índice de `@usuário` (`usernames/{handle}`).
- Feed público de avaliações (`posts/{postId}` + subcoleção `comments`).
- Comunidades (`communities/{communityId}` + subcoleção `topics`).
- Notificações (`users/{uid}/notifications`).
- Registro de pagamentos (`payments/{paymentId}`).
- **Modo Fallback Automático**: caso o arquivo `app/google-services.json` ainda não tenha sido adicionado, o app funciona com repositórios em memória (`Session*Repository`) para demonstração imediata sem falhas.

### 3. Descoberta Musical (iTunes Search API) & Player
- Busca de álbuns, músicas por gênero e faixas reais via **iTunes Search API** (`Retrofit` + `Kotlinx Serialization`).
- Reprodução de **prévias de 30 segundos** com barra de progresso na tela de detalhes do álbum e nas playlists (`PreviewPlayer`).

### 4. Telas Sociais, Playlists e Comunidades
- **Início (`HomeScreen`)**: destaques semanais, reviews em alta de outros usuários, tópicos e comunidades.
- **Feed de Posts de Outros Usuários (`FeedScreen`)**: filtros (*Todos*, *Seguindo*, *Melhores notas*), curtidas, comentários em tempo real e acesso ao perfil público do autor.
- **Perfil Público (`PublicProfileScreen`)**: visualização de bio, estatísticas, posts, comunidades e botão **Seguir / Seguindo**.
- **Criação e Detalhe de Playlists (`CreatePlaylistScreen` / `PlaylistDetailScreen` / `AddToPlaylistDialog`)**: escolha de capa, busca de faixas reais na API do iTunes, reprodução de prévias e adição rápida a partir de qualquer álbum.
- **Tela de Comunidades (`CreateCommunityScreen` / `CommunityDetailScreen`)**: criação de comunidades com foto, participação/saída de membros e criação de tópicos de discussão.

### 5. Assinatura Premium & API do Mercado Pago (Mercado Livre)
- **Tela Premium (`PremiumScreen`)**: planos **Mensal (R$ 15,00/mês)** e **Anual (R$ 150,00/ano)**.
- **Tela de Pagamento (`PaymentScreen`)** integrada à REST API oficial do **Mercado Pago (`https://api.mercadopago.com/`)**:
  - **PIX**: geração de código Copia e Cola (`POST /v1/payments`) e consulta de status (`GET /v1/payments/{id}`).
  - **Cartão de Crédito**: tokenização via `POST /v1/card_tokens` e pagamento parcelado (`POST /v1/payments`).
  - **Checkout Pro (Mercado Livre / Mercado Pago)**: geração de preferência (`POST /checkout/preferences`) com abertura do ambiente de pagamento.

### 6. Painel Administrativo (`AdminScreen`)
- Acessível no topo do **Perfil** para usuários com `isAdmin = true` (ícone de escudo).
- **Resumo**: métricas de usuários, assinantes Premium, posts, comunidades e receita aprovada.
- **Usuários**: busca e alteração de status `Premium`, `ADM` e `Banido`.
- **Posts**: moderação e exclusão de avaliações.
- **Comunidades**: destaque e remoção de comunidades.
- **Pagamentos**: listagem de transações Mercado Pago e aprovação manual.

---

## Tecnologias Utilizadas

- **Linguagem**: Kotlin 2.2.10
- **UI**: Jetpack Compose + Material 3 + Material Icons Extended
- **Rede & Serialização**: Retrofit 2.11.0, OkHttp 4.12.0, Kotlinx Serialization 1.7.3
- **Imagens**: Coil 3 (`coil-compose` + `coil-network-okhttp`)
- **Backend / Banco de Dados**: Firebase BoM 33.16.0 (`firebase-auth`, `firebase-firestore`)
- **APIs Externas**: iTunes Search API e Mercado Pago API (Mercado Livre)

---

## Como Configurar e Executar

### Pré-requisitos
- Android Studio atualizado com JDK 11+ e Android SDK (API 37).
- Conta no [Firebase Console](https://console.firebase.google.com/) (para banco de dados em nuvem real).
- Conta no [Mercado Pago Developers](https://www.mercadopago.com.br/developers) (para pagamentos reais/sandbox).

### 1. Configurar o Firebase (Auth + Cloud Firestore)
1. Crie um projeto no Firebase Console.
2. Ative **Authentication** com o provedor **E-mail/senha**.
3. Crie um banco **Cloud Firestore**.
4. Adicione um app Android com o package `com.example.umix`.
5. Baixe o arquivo `google-services.json` e coloque em:
   ```text
   app/google-services.json
   ```
   > O `app/build.gradle.kts` detecta automaticamente o arquivo `app/google-services.json` e ativa o plugin `com.google.gms.google-services`.
6. Publique as regras de segurança do arquivo [`firestore.rules`](./firestore.rules) no Firestore (aba *Regras*).

### 2. Configurar a API do Mercado Pago (Mercado Livre)
Adicione suas credenciais de teste (Sandbox) ou produção no arquivo `local.properties` na raiz do projeto (arquivo ignorado pelo Git):

```properties
MERCADO_PAGO_ACCESS_TOKEN=TEST-seu-access-token-aqui
MERCADO_PAGO_PUBLIC_KEY=TEST-sua-public-key-aqui
```

> Caso as chaves não sejam informadas no `local.properties`, a tela de pagamento opera em **Modo Sandbox local** para demonstração do fluxo completo.

### 3. Executar o Projeto
1. Abra o projeto no Android Studio e aguarde o **Gradle Sync**.
2. Execute no emulador ou dispositivo físico Android (API 24+), ou via terminal:
   ```bash
   ./gradlew assembleDebug
   ```

### Conta ADM de exemplo (Modo Sessão / Firebase)
- **Modo sessão local** (sem `google-services.json`): entre com `junior@umix.com` / `junior123` (já possui `isAdmin = true`) ou cadastre `admin@umix.com`.
- **Modo Firebase (produção)**: por segurança (`firestore.rules`), toda conta criada pelo app inicia com `isAdmin = false`. Para promover um usuário a ADM, altere `isAdmin: true` no documento do usuário em `users/{uid}` e `users_public/{uid}` no console do Firestore (ou via outro ADM no próprio Painel ADM).

---

## Estrutura Principal do Projeto

```text
app/src/main/java/com/example/umix/
├── MainActivity.kt                  # Navegação principal e restauração de sessão
├── UmixApplication.kt               # Inicialização do runtime Firebase
├── data/
│   ├── AccountRepository.kt         # Firebase Auth + Firestore (login, cadastro, reset de senha, seguir, ADM)
│   ├── AlbumRepository.kt           # Consulta de álbuns, músicas e faixas na iTunes API
│   ├── CommunityRepository.kt       # Comunidades e tópicos no Firestore
│   ├── PostRepository.kt            # Feed de posts, curtidas e comentários
│   ├── NotificationRepository.kt    # Notificações do usuário
│   ├── MercadoPagoApi.kt            # Endpoints REST do Mercado Pago
│   ├── PaymentRepository.kt         # Fluxo de pagamento PIX, Cartão e Checkout Pro + Firestore
│   └── UserProfile.kt               # Modelos de dados do domínio
├── player/
│   └── PreviewPlayer.kt             # Player de prévias de 30s
└── ui/screens/
    ├── AuthScreens.kt               # Boas-vindas, Login, Cadastro e Recuperação de senha
    ├── HomeScreen.kt                # Tela inicial
    ├── SearchScreen.kt              # Busca de álbuns, gêneros e comunidades
    ├── FeedScreen.kt                # Feed com posts de outros usuários
    ├── PublicProfileScreen.kt       # Perfil público de outros usuários
    ├── ProfileScreen.kt             # Perfil do usuário logado
    ├── CreatePlaylistScreen.kt      # Criação de playlists
    ├── PlaylistDetailScreen.kt      # Visualização e player de playlist
    ├── CreateCommunityScreen.kt     # Criação de comunidades
    ├── CommunityDetailScreen.kt     # Detalhe da comunidade e tópicos
    ├── AlbumDetailScreen.kt         # Detalhes do álbum e faixas
    ├── EvaluationScreen.kt          # Avaliação de álbum
    ├── ReviewDetailScreen.kt        # Leitura de review + curtidas e comentários
    ├── PremiumScreen.kt             # Planos Premium
    ├── PaymentScreen.kt             # Checkout com PIX, Cartão e Mercado Pago Pro
    └── AdminScreen.kt               # Painel de Administração (ADM)
```
