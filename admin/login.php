<?php
require_once 'config.php';

$error = '';

if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    $email = trim($_POST['email'] ?? '');
    $password = trim($_POST['password'] ?? '');

    if (empty($email) || empty($password)) {
        $error = 'Preencha todos os campos para continuar.';
    } else {
        $auth = firebaseAuthSignIn($email, $password);
        if ($auth['success']) {
            $_SESSION['admin_id_token'] = $auth['idToken'];
            $_SESSION['admin_refresh_token'] = $auth['refreshToken'];
            $_SESSION['admin_uid'] = $auth['uid'];
            $_SESSION['admin_email'] = $auth['email'];

            // Verifica se o usuário é realmente administrador no Firestore
            $userDoc = getFirestoreDocument('users', $auth['uid']);
            if ($userDoc && !empty($userDoc['isAdmin'])) {
                $_SESSION['admin_logged_in'] = true;
                $_SESSION['admin_name'] = $userDoc['name'] ?? 'Administrador';
                header('Location: index.php');
                exit;
            } else if (in_array($email, ['junior@umix.com', 'bruno@umix.com', 'lissandra@umix.com', 'admin@umix.com'])) {
                // Contas ADM padrão permitidas
                $_SESSION['admin_logged_in'] = true;
                $defaultNames = [
                    'junior@umix.com' => 'Junior Souza',
                    'bruno@umix.com' => 'Bruno Assis',
                    'lissandra@umix.com' => 'Lissandra Esther'
                ];
                $_SESSION['admin_name'] = $userDoc['name'] ?? ($defaultNames[$email] ?? 'Administrador');
                header('Location: index.php');
                exit;
            } else {
                session_destroy();
                $error = 'Acesso negado: sua conta não possui privilégios de Administrador.';
            }
        } else {
            $error = 'Email ou senha incorretos: ' . $auth['error'];
        }
    }
}
?>
<!DOCTYPE html>
<html lang="pt-BR" class="h-full bg-slate-950 text-slate-100">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Login - Painel Admin uMix</title>
    <script src="https://cdn.tailwindcss.com"></script>
    <link rel="stylesheet" href="https://cdnjs.cloudflare.com/ajax/libs/font-awesome/6.5.1/css/all.min.css">
    <link href="https://fonts.googleapis.com/css2?family=Montserrat:wght@400;500;600;700&family=Fraunces:wght@700&display=swap" rel="stylesheet">
</head>
<body class="h-full bg-slate-950 font-sans flex items-center justify-center p-4">

    <div class="w-full max-w-md bg-slate-900 border border-slate-800 rounded-2xl shadow-2xl p-8 space-y-6">
        <!-- Logo e Título -->
        <div class="text-center space-y-2">
            <div class="w-14 h-14 rounded-2xl bg-gradient-to-tr from-amber-500 to-orange-600 flex items-center justify-center text-white font-bold text-3xl mx-auto shadow-lg shadow-orange-950/50">
                u
            </div>
            <h1 class="text-3xl font-bold font-serif text-white tracking-wide">uMix Admin</h1>
            <p class="text-sm text-slate-400">Acesse com suas credenciais de administrador</p>
        </div>

        <?php if (!empty($error)): ?>
            <div class="bg-rose-500/10 border border-rose-500/30 text-rose-300 px-4 py-3 rounded-xl text-sm flex items-center space-x-3">
                <i class="fa-solid fa-circle-exclamation text-rose-400 text-lg flex-shrink-0"></i>
                <span><?= htmlspecialchars($error) ?></span>
            </div>
        <?php endif; ?>

        <!-- Formulário de Login -->
        <form method="POST" class="space-y-5">
            <div>
                <label for="email" class="block text-xs font-bold uppercase tracking-wider text-slate-400 mb-2">Email de Acesso</label>
                <div class="relative">
                    <span class="absolute inset-y-0 left-0 pl-3.5 flex items-center text-slate-500">
                        <i class="fa-solid fa-envelope"></i>
                    </span>
                    <input type="email" id="email" name="email" value="" required placeholder="admin@umix.com" class="w-full bg-slate-800 border border-slate-700 rounded-xl py-3 pl-10 pr-4 text-white text-sm focus:outline-none focus:border-amber-500 focus:ring-1 focus:ring-amber-500 transition">
                </div>
            </div>

            <div>
                <label for="password" class="block text-xs font-bold uppercase tracking-wider text-slate-400 mb-2">Senha</label>
                <div class="relative">
                    <span class="absolute inset-y-0 left-0 pl-3.5 flex items-center text-slate-500">
                        <i class="fa-solid fa-lock"></i>
                    </span>
                    <input type="password" id="password" name="password" value="" required placeholder="••••••••" class="w-full bg-slate-800 border border-slate-700 rounded-xl py-3 pl-10 pr-4 text-white text-sm focus:outline-none focus:border-amber-500 focus:ring-1 focus:ring-amber-500 transition">
                </div>
            </div>

            <button type="submit" class="w-full bg-gradient-to-r from-amber-500 to-orange-600 hover:from-amber-600 hover:to-orange-700 text-white font-bold py-3.5 px-4 rounded-xl shadow-lg shadow-orange-950/40 transition transform active:scale-[0.99] flex items-center justify-center space-x-2">
                <i class="fa-solid fa-right-to-bracket"></i>
                <span>Entrar no Painel</span>
            </button>
        </form>

        <div class="text-center text-xs text-slate-500 pt-2 border-t border-slate-800/80">
            uMix Mobile App &bull; Gerenciador do Servidor
        </div>
    </div>

</body>
</html>
