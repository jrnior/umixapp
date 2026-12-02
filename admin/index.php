<?php
require_once 'config.php';
checkAdminAuth();

$pageTitle = 'Dashboard - uMix Admin';
$headerTitle = 'Visão Geral do Aplicativo';
$headerSubtitle = 'Estatísticas em tempo real e controle centralizado do uMix';

// Carrega métricas do Firestore
$users = getFirestoreCollection('users_public');
$payments = getFirestoreCollection('payments');
$reports = getFirestoreCollection('reports');
$announcements = getFirestoreCollection('announcements');

$totalUsers = count($users);
$premiumUsers = count(array_filter($users, fn($u) => !empty($u['isPremium'])));
$bannedUsers = count(array_filter($users, fn($u) => !empty($u['isBanned'])));
$totalPayments = count($payments);
$pendingReports = count(array_filter($reports, fn($r) => ($r['status'] ?? 'pending') === 'pending'));
$totalAnnouncements = count($announcements);

require_once 'includes/header.php';
?>

<!-- Grid de Cards de Estatísticas -->
<div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-6">
    <!-- Card Total Usuários -->
    <div class="bg-slate-900 border border-slate-800 rounded-2xl p-6 shadow-xl relative overflow-hidden group">
        <div class="absolute -right-4 -bottom-4 w-24 h-24 bg-amber-500/10 rounded-full blur-xl group-hover:bg-amber-500/20 transition"></div>
        <div class="flex items-center justify-between">
            <div>
                <p class="text-xs font-bold uppercase tracking-wider text-slate-400">Total de Usuários</p>
                <h3 class="text-3xl font-extrabold text-white mt-2"><?= $totalUsers ?></h3>
                <p class="text-xs text-slate-500 mt-1"><span class="text-rose-400 font-semibold"><?= $bannedUsers ?></span> banidos</p>
            </div>
            <div class="w-12 h-12 rounded-xl bg-amber-500/10 border border-amber-500/20 text-amber-400 flex items-center justify-center text-xl">
                <i class="fa-solid fa-users"></i>
            </div>
        </div>
    </div>

    <!-- Card Usuários Premium -->
    <div class="bg-slate-900 border border-slate-800 rounded-2xl p-6 shadow-xl relative overflow-hidden group">
        <div class="absolute -right-4 -bottom-4 w-24 h-24 bg-emerald-500/10 rounded-full blur-xl group-hover:bg-emerald-500/20 transition"></div>
        <div class="flex items-center justify-between">
            <div>
                <p class="text-xs font-bold uppercase tracking-wider text-slate-400">Assinantes Premium</p>
                <h3 class="text-3xl font-extrabold text-emerald-400 mt-2"><?= $premiumUsers ?></h3>
                <p class="text-xs text-slate-500 mt-1"><?= $totalUsers > 0 ? round(($premiumUsers / $totalUsers) * 100, 1) : 0 ?>% de conversão</p>
            </div>
            <div class="w-12 h-12 rounded-xl bg-emerald-500/10 border border-emerald-500/20 text-emerald-400 flex items-center justify-center text-xl">
                <i class="fa-solid fa-crown"></i>
            </div>
        </div>
    </div>

    <!-- Card Denúncias Pendentes -->
    <div class="bg-slate-900 border border-slate-800 rounded-2xl p-6 shadow-xl relative overflow-hidden group">
        <div class="absolute -right-4 -bottom-4 w-24 h-24 bg-rose-500/10 rounded-full blur-xl group-hover:bg-rose-500/20 transition"></div>
        <div class="flex items-center justify-between">
            <div>
                <p class="text-xs font-bold uppercase tracking-wider text-slate-400">Denúncias Pendentes</p>
                <h3 class="text-3xl font-extrabold text-rose-400 mt-2"><?= $pendingReports ?></h3>
                <p class="text-xs text-slate-500 mt-1">Requer avaliação</p>
            </div>
            <div class="w-12 h-12 rounded-xl bg-rose-500/10 border border-rose-500/20 text-rose-400 flex items-center justify-center text-xl">
                <i class="fa-solid fa-triangle-exclamation"></i>
            </div>
        </div>
    </div>

    <!-- Card Comunicados Emitidos -->
    <div class="bg-slate-900 border border-slate-800 rounded-2xl p-6 shadow-xl relative overflow-hidden group">
        <div class="absolute -right-4 -bottom-4 w-24 h-24 bg-blue-500/10 rounded-full blur-xl group-hover:bg-blue-500/20 transition"></div>
        <div class="flex items-center justify-between">
            <div>
                <p class="text-xs font-bold uppercase tracking-wider text-slate-400">Comunicados Emitidos</p>
                <h3 class="text-3xl font-extrabold text-blue-400 mt-2"><?= $totalAnnouncements ?></h3>
                <p class="text-xs text-slate-500 mt-1">Gerais e Updates</p>
            </div>
            <div class="w-12 h-12 rounded-xl bg-blue-500/10 border border-blue-500/20 text-blue-400 flex items-center justify-center text-xl">
                <i class="fa-solid fa-bullhorn"></i>
            </div>
        </div>
    </div>
</div>

<!-- Seção Principal: Ações Rápidas & Usuários Recentes -->
<div class="grid grid-cols-1 lg:grid-cols-3 gap-8">
    <!-- Tabela de Usuários Recentes -->
    <div class="lg:col-span-2 bg-slate-900 border border-slate-800 rounded-2xl p-6 shadow-xl space-y-4">
        <div class="flex items-center justify-between border-b border-slate-800 pb-4">
            <div>
                <h3 class="text-lg font-bold text-white">Usuários do Aplicativo</h3>
                <p class="text-xs text-slate-400">Últimos perfis cadastrados no Firestore</p>
            </div>
            <a href="users.php" class="text-xs font-semibold text-amber-400 hover:text-amber-300 transition">Ver todos &rarr;</a>
        </div>

        <div class="overflow-x-auto">
            <table class="w-full text-left text-sm">
                <thead class="text-xs uppercase bg-slate-800/50 text-slate-400 border-b border-slate-800">
                    <tr>
                        <th class="py-3 px-4">Usuário</th>
                        <th class="py-3 px-4">Modo</th>
                        <th class="py-3 px-4">Status</th>
                        <th class="py-3 px-4 text-right">Ação</th>
                    </tr>
                </thead>
                <tbody class="divide-y divide-slate-800">
                    <?php if (empty($users)): ?>
                        <tr>
                            <td colspan="4" class="py-6 text-center text-slate-500 text-xs">Nenhum usuário cadastrado no Firestore.</td>
                        </tr>
                    <?php else: ?>
                        <?php foreach (array_slice($users, 0, 5) as $u): ?>
                            <tr class="hover:bg-slate-800/30 transition">
                                <td class="py-3 px-4 flex items-center space-x-3">
                                    <div class="w-8 h-8 rounded-lg bg-slate-800 border border-slate-700 text-amber-400 flex items-center justify-center font-bold text-xs">
                                        <?= strtoupper(substr($u['name'] ?? 'U', 0, 1)) ?>
                                    </div>
                                    <div>
                                        <p class="font-semibold text-white text-xs"><?= htmlspecialchars($u['name'] ?? 'Sem Nome') ?></p>
                                        <p class="text-[11px] text-slate-400">@<?= htmlspecialchars($u['username'] ?? 'usuario') ?></p>
                                    </div>
                                </td>
                                <td class="py-3 px-4">
                                    <?php if (!empty($u['isPremium'])): ?>
                                        <span class="px-2 py-0.5 rounded-full text-[10px] font-bold bg-amber-500/10 text-amber-400 border border-amber-500/20">PREMIUM</span>
                                    <?php else: ?>
                                        <span class="px-2 py-0.5 rounded-full text-[10px] font-bold bg-slate-800 text-slate-400">GRATUITO</span>
                                    <?php endif; ?>
                                </td>
                                <td class="py-3 px-4">
                                    <?php if (!empty($u['isBanned'])): ?>
                                        <span class="px-2 py-0.5 rounded-full text-[10px] font-bold bg-rose-500/10 text-rose-400 border border-rose-500/20">BANIDO</span>
                                    <?php else: ?>
                                        <span class="px-2 py-0.5 rounded-full text-[10px] font-bold bg-emerald-500/10 text-emerald-400 border border-emerald-500/20">ATIVO</span>
                                    <?php endif; ?>
                                </td>
                                <td class="py-3 px-4 text-right">
                                    <a href="users.php?uid=<?= urlencode($u['uid'] ?? '') ?>" class="text-xs text-slate-400 hover:text-white transition">Gerenciar</a>
                                </td>
                            </tr>
                        <?php endforeach; ?>
                    <?php endif; ?>
                </tbody>
            </table>
        </div>
    </div>

    <!-- Painel de Atalhos do Servidor -->
    <div class="bg-slate-900 border border-slate-800 rounded-2xl p-6 shadow-xl space-y-5">
        <div class="border-b border-slate-800 pb-3">
            <h3 class="text-lg font-bold text-white">Ações de Controle</h3>
            <p class="text-xs text-slate-400">Atalhos para tarefas administrativas</p>
        </div>

        <div class="space-y-3">
            <a href="announcements.php" class="block bg-slate-800/80 hover:bg-slate-800 border border-slate-700/60 rounded-xl p-4 transition group">
                <div class="flex items-center space-x-3">
                    <div class="w-10 h-10 rounded-lg bg-blue-500/10 border border-blue-500/20 text-blue-400 flex items-center justify-center">
                        <i class="fa-solid fa-paper-plane"></i>
                    </div>
                    <div>
                        <h4 class="text-sm font-semibold text-white group-hover:text-blue-400 transition">Enviar Comunicado Geral</h4>
                        <p class="text-xs text-slate-400">Notificar todos os usuários do app</p>
                    </div>
                </div>
            </a>

            <a href="app-profile.php" class="block bg-slate-800/80 hover:bg-slate-800 border border-slate-700/60 rounded-xl p-4 transition group">
                <div class="flex items-center space-x-3">
                    <div class="w-10 h-10 rounded-lg bg-amber-500/10 border border-amber-500/20 text-amber-400 flex items-center justify-center">
                        <i class="fa-solid fa-[#000] fa-sliders"></i>
                    </div>
                    <div>
                        <h4 class="text-sm font-semibold text-white group-hover:text-amber-400 transition">Perfil do App</h4>
                        <p class="text-xs text-slate-400">Editar versão, banner e regras</p>
                    </div>
                </div>
            </a>

            <a href="reports.php" class="block bg-slate-800/80 hover:bg-slate-800 border border-slate-700/60 rounded-xl p-4 transition group">
                <div class="flex items-center space-x-3">
                    <div class="w-10 h-10 rounded-lg bg-rose-500/10 border border-rose-500/20 text-rose-400 flex items-center justify-center">
                        <i class="fa-solid fa-gavel"></i>
                    </div>
                    <div>
                        <h4 class="text-sm font-semibold text-white group-hover:text-rose-400 transition">Moderação de Denúncias</h4>
                        <p class="text-xs text-slate-400">Avaliar denúncias de posts/usuários</p>
                    </div>
                </div>
            </a>
        </div>
    </div>
</div>

<?php require_once 'includes/footer.php'; ?>
