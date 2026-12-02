<?php
$currentPage = basename($_SERVER['PHP_SELF']);
$adminEmail = $_SESSION['admin_email'] ?? 'admin@umix.com';
$adminName = $_SESSION['admin_name'] ?? 'Administrador';
?>
<!DOCTYPE html>
<html lang="pt-BR" class="h-full bg-slate-900 text-slate-100">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title><?= $pageTitle ?? 'Painel Admin - uMix' ?></title>
    <!-- Tailwind CSS CDN -->
    <script src="https://cdn.tailwindcss.com"></script>
    <!-- FontAwesome CDN -->
    <link rel="stylesheet" href="https://cdnjs.cloudflare.com/ajax/libs/font-awesome/6.5.1/css/all.min.css">
    <!-- Google Fonts -->
    <link rel="preconnect" href="https://fonts.googleapis.com">
    <link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
    <link href="https://fonts.googleapis.com/css2?family=Montserrat:wght@400;500;600;700;800&family=Fraunces:wght@700&display=swap" rel="stylesheet">
    <script>
        tailwind.config = {
            theme: {
                extend: {
                    colors: {
                        brand: {
                            navy: '#1A2A3A',
                            cream: '#F5F0E8',
                            accent: '#F4A261',
                            gold: '#E76F51',
                            soft: '#2A3C50'
                        }
                    },
                    fontFamily: {
                        sans: ['Montserrat', 'sans-serif'],
                        serif: ['Fraunces', 'serif']
                    }
                }
            }
        }
    </script>
</head>
<body class="h-full bg-slate-950 font-sans text-slate-200 antialiased flex flex-col md:flex-row">

    <!-- Sidebar de Navegação -->
    <aside class="w-full md:w-64 bg-slate-900 border-b md:border-b-0 md:border-r border-slate-800 flex-shrink-0 flex flex-col justify-between min-h-screen">
        <div>
            <!-- Header do Sidebar -->
            <div class="p-6 border-b border-slate-800 flex items-center justify-between">
                <div class="flex items-center space-x-3">
                    <div class="w-10 h-10 rounded-xl bg-gradient-to-tr from-amber-500 to-orange-600 flex items-center justify-center text-white font-bold text-xl shadow-lg shadow-orange-950/50">
                        u
                    </div>
                    <div>
                        <h1 class="text-xl font-bold font-serif text-white tracking-wide">uMix</h1>
                        <p class="text-xs text-amber-500 font-semibold uppercase tracking-wider">Painel Admin</p>
                    </div>
                </div>
            </div>

            <!-- Menus de Navegação -->
            <nav class="p-4 space-y-1.5">
                <a href="index.php" class="flex items-center space-x-3 px-4 py-3 rounded-xl transition-all font-medium <?= $currentPage === 'index.php' ? 'bg-amber-500/10 text-amber-400 font-semibold border border-amber-500/20' : 'text-slate-400 hover:bg-slate-800 hover:text-white' ?>">
                    <i class="fa-solid fa-chart-line w-5"></i>
                    <span>Dashboard</span>
                </a>

                <a href="users.php" class="flex items-center space-x-3 px-4 py-3 rounded-xl transition-all font-medium <?= $currentPage === 'users.php' ? 'bg-amber-500/10 text-amber-400 font-semibold border border-amber-500/20' : 'text-slate-400 hover:bg-slate-800 hover:text-white' ?>">
                    <i class="fa-solid fa-users-gear w-5"></i>
                    <span>Gerenciar Usuários</span>
                </a>

                <a href="app-profile.php" class="flex items-center space-x-3 px-4 py-3 rounded-xl transition-all font-medium <?= $currentPage === 'app-profile.php' ? 'bg-amber-500/10 text-amber-400 font-semibold border border-amber-500/20' : 'text-slate-400 hover:bg-slate-800 hover:text-white' ?>">
                    <i class="fa-solid fa-[#000] fa-sliders w-5"></i>
                    <span>Perfil do App</span>
                </a>

                <a href="reports.php" class="flex items-center space-x-3 px-4 py-3 rounded-xl transition-all font-medium <?= $currentPage === 'reports.php' ? 'bg-amber-500/10 text-amber-400 font-semibold border border-amber-500/20' : 'text-slate-400 hover:bg-slate-800 hover:text-white' ?>">
                    <i class="fa-solid fa-triangle-exclamation w-5"></i>
                    <span>Moderar Denúncias</span>
                </a>

                <a href="announcements.php" class="flex items-center space-x-3 px-4 py-3 rounded-xl transition-all font-medium <?= $currentPage === 'announcements.php' ? 'bg-amber-500/10 text-amber-400 font-semibold border border-amber-500/20' : 'text-slate-400 hover:bg-slate-800 hover:text-white' ?>">
                    <i class="fa-solid fa-bullhorn w-5"></i>
                    <span>Comunicados & Updates</span>
                </a>
            </nav>
        </div>

        <!-- Perfil do Administrador Logado -->
        <div class="p-4 border-t border-slate-800">
            <div class="bg-slate-800/60 rounded-xl p-3 flex items-center justify-between border border-slate-700/50">
                <div class="flex items-center space-x-3 overflow-hidden">
                    <div class="w-9 h-9 rounded-lg bg-amber-500/20 border border-amber-500/40 text-amber-400 flex items-center justify-center font-bold flex-shrink-0">
                        <i class="fa-solid fa-user-shield text-sm"></i>
                    </div>
                    <div class="truncate">
                        <p class="text-sm font-semibold text-white truncate"><?= htmlspecialchars($adminName) ?></p>
                        <p class="text-xs text-slate-400 truncate"><?= htmlspecialchars($adminEmail) ?></p>
                    </div>
                </div>
                <a href="logout.php" title="Sair da Conta" class="text-slate-400 hover:text-rose-400 p-2 transition">
                    <i class="fa-solid fa-right-from-bracket"></i>
                </a>
            </div>
        </div>
    </aside>

    <!-- Conteúdo Principal -->
    <main class="flex-1 flex flex-col min-w-0 bg-slate-950 overflow-y-auto">
        <!-- Header Superior da Página -->
        <header class="bg-slate-900/80 backdrop-blur border-b border-slate-800 px-8 py-5 flex items-center justify-between sticky top-0 z-30">
            <div>
                <h2 class="text-2xl font-bold font-serif text-white tracking-wide"><?= $headerTitle ?? 'Painel de Administração' ?></h2>
                <p class="text-xs text-slate-400 mt-0.5"><?= $headerSubtitle ?? 'Gerencie usuários, relatórios, comunicados e configurações do uMix' ?></p>
            </div>
            <div class="flex items-center space-x-3">
                <span class="inline-flex items-center px-3 py-1 rounded-full text-xs font-semibold bg-emerald-500/10 text-emerald-400 border border-emerald-500/20">
                    <span class="w-2 h-2 rounded-full bg-emerald-400 mr-2 animate-pulse"></span>
                    Firebase Firestore Ativo
                </span>
            </div>
        </header>

        <!-- Corpo da Página -->
        <div class="p-8 space-y-8 flex-1">
