# uMix Admin Panel (PHP)

Painel Web de Administração em PHP para o aplicativo móvel **uMix**.

## 🚀 Funcionalidades

1. **Gerenciar Usuários (`users.php`)**:
   - Lista todos os usuários cadastrados no Firestore (`users` e `users_public`).
   - Busca em tempo real por Nome, Email ou `@username`.
   - Ações diretas: **Banir/Desbanir** (`isBanned`), **Promover a ADM** (`isAdmin`), **Conceder/Revogar Premium** (`isPremium`).

2. **Gerenciar o Perfil do App (`app-profile.php`)**:
   - Edição de nome do aplicativo, versão atual, artista em destaque e regras da comunidade.
   - **Banner Comunicado Global**: Exibido no topo do app para todos os usuários.
   - **Modo de Manutenção**: Ativação/desativação imediata.

3. **Moderar e Avaliar Denúncias (`reports.php`)**:
   - Fila de moderação de denúncias enviadas por usuários sobre posts, comentários ou perfis.
   - Avaliação com ações de **Aprovar & Punir** ou **Rejeitar/Descartar**.

4. **Emitir Comunicados e Updates (`announcements.php`)**:
   - Transmita comunicados gerais, novos lançamentos/updates (v1.x) ou alertas.
   - Seleção de público-alvo: *Todos os Usuários*, *Apenas Usuários Premium* ou *Apenas Administradores*.
   - Disparo automático de notificações em tempo real na subcoleção `/users/{uid}/notifications` do Firestore.

---

## 🛠️ Como Executar Localmente

### Opção 1: Servidor Embutido do PHP
Abra o terminal na pasta `admin` e execute:

```bash
cd admin
php -S localhost:8000
```

Acesse no seu navegador: **`http://localhost:8000`**

### Opção 2: XAMPP / Laragon / WampServer / Apache / Nginx
Cole a pasta `admin` dentro do diretório `htdocs` ou `www` do seu servidor web local e acesse no navegador:

**`http://localhost/umixapp/admin/`**

---

## 🔐 Credenciais de Acesso ao Painel

- **Email:** `junior@umix.com` (ou qualquer conta com `isAdmin = true`)
- **Senha:** `junior123`
