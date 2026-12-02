<?php
require_once 'config.php';
checkAdminAuth();

$uid = trim($_GET['uid'] ?? '');
if (empty($uid)) {
    header('Location: users.php');
    exit;
}

// Carrega dados do usuário
$privUser = getFirestoreDocument('users', $uid);
$pubUser = getFirestoreDocument('users_public', $uid);
$userData = array_merge($pubUser ?? [], $privUser ?? []);

if (empty($userData)) {
    header('Location: users.php');
    exit;
}

$pageTitle = 'Detalhes do Usuário - uMix Admin';
$headerTitle = 'Perfil & Atividades de ' . ($userData['name'] ?? 'Usuário');
$headerSubtitle = 'Visualização de reviews, posts, comentários e status da conta';

// Carrega posts/reviews do usuário no Firestore
$allPosts = getFirestoreCollection('posts');
$userPosts = array_filter($allPosts, fn($p) => ($p['authorUid'] ?? '') === $uid);

require_once 'includes/header.php';
?>

<div class="mb-6">
    <a href="users.php" class="text-xs font-semibold text-amber-400 hover:text-amber-300 transition flex items-center space-x-2">
        <i class="fa-solid fa-arrow-left"></i>
        <span>Voltar para Lista de Usuários</span>
    </a>
</div>

<div class="grid grid-cols-1 lg:grid-cols-3 gap-8">
    <!-- Card de Perfil -->
    <div class="bg-slate-900 border border-slate-800 rounded-2xl p-6 shadow-xl space-y-6">
        <div class="text-center space-y-3 border-b border-slate-800 pb-6">
            <div class="w-20 h-20 rounded-2xl bg-gradient-to-tr from-amber-500 to-orange-600 text-white font-bold text-3xl flex items-center justify-center mx-auto shadow-lg shadow-orange-950/50">
                <?= strtoupper(substr($userData['name'] ?? 'U', 0, 1)) ?>
            </div>
            <div>
                <h3 class="text-xl font-bold text-white"><?= htmlspecialchars($userData['name'] ?? 'Sem Nome') ?></h3>
                <p class="text-xs text-amber-400 font-medium">@<?= htmlspecialchars($userData['username'] ?? 'usuario') ?></p>
            </div>
        </div>

        <div class="space-y-3 text-xs">
            <div class="flex justify-between py-2 border-b border-slate-800">
                <span class="text-slate-400">Email:</span>
                <span class="text-white font-medium"><?= htmlspecialchars($userData['email'] ?? 'Não informado') ?></span>
            </div>
            <div class="flex justify-between py-2 border-b border-slate-800">
                <span class="text-slate-400">Signo / Aniversário:</span>
                <span class="text-white font-medium"><?= htmlspecialchars(($userData['sign'] ?? '-') . ' (' . ($userData['birthDate'] ?? '-') . ')') ?></span>
            </div>
            <div class="flex justify-between py-2 border-b border-slate-800">
                <span class="text-slate-400">Assinatura Premium:</span>
                <span class="<?= !empty($userData['isPremium']) ? 'text-emerald-400 font-bold' : 'text-slate-400' ?>"><?= !empty($userData['isPremium']) ? 'Sim (Ativo)' : 'Não (Gratuito)' ?></span>
            </div>
            <div class="flex justify-between py-2 border-b border-slate-800">
                <span class="text-slate-400">Administrador:</span>
                <span class="<?= !empty($userData['isAdmin']) ? 'text-blue-400 font-bold' : 'text-slate-400' ?>"><?= !empty($userData['isAdmin']) ? 'Sim' : 'Não' ?></span>
            </div>
            <div class="flex justify-between py-2 border-b border-slate-800">
                <span class="text-slate-400">Status da Conta:</span>
                <span class="<?= !empty($userData['isBanned']) ? 'text-rose-400 font-bold' : 'text-emerald-400' ?>"><?= !empty($userData['isBanned']) ? 'Banido' : 'Ativo' ?></span>
            </div>
        </div>

        <?php if (!empty($userData['bio'])): ?>
            <div class="bg-slate-800/60 p-4 rounded-xl border border-slate-700/50">
                <p class="text-[11px] font-bold text-slate-400 uppercase tracking-wider mb-1">Biografia</p>
                <p class="text-xs text-slate-200 italic"><?= htmlspecialchars($userData['bio']) ?></p>
            </div>
        <?php endif; ?>
    </div>

    <!-- Atividades e Reviews do Usuário -->
    <div class="lg:col-span-2 bg-slate-900 border border-slate-800 rounded-2xl p-6 shadow-xl space-y-6">
        <div class="border-b border-slate-800 pb-4">
            <h3 class="text-lg font-bold text-white flex items-center space-x-2">
                <i class="fa-solid fa-note-sticky text-amber-400"></i>
                <span>Avaliações e Posts Publicados (<?= count($userPosts) ?>)</span>
            </h3>
            <p class="text-xs text-slate-400">Reviews de álbuns compartilhadas no feed do uMix</p>
        </div>

        <div class="space-y-4">
            <?php if (empty($userPosts)): ?>
                <div class="py-12 text-center text-slate-500 text-xs">
                    <i class="fa-solid fa-comment-slash text-3xl mb-2 block opacity-40"></i>
                    Este usuário ainda não publicou nenhum review ou post no feed.
                </div>
            <?php else: ?>
                <?php foreach ($userPosts as $post): ?>
                    <div class="bg-slate-800/60 border border-slate-700/60 rounded-xl p-4 space-y-2">
                        <div class="flex items-center justify-between text-xs">
                            <span class="font-bold text-amber-400">★ <?= $post['stars'] ?? 5 ?>/5 - <?= htmlspecialchars($post['album']['title'] ?? 'Álbum') ?></span>
                            <span class="text-slate-500"><?= !empty($post['createdAt']) ? date('d/m/Y H:i', $post['createdAt']) : '' ?></span>
                        </div>
                        <p class="text-xs text-slate-200"><?= htmlspecialchars($post['text'] ?? '') ?></p>
                        <div class="text-[11px] text-slate-400 flex items-center space-x-4 pt-1">
                            <span><i class="fa-solid fa-heart text-rose-400 mr-1"></i> <?= $post['likesCount'] ?? 0 ?> curtidas</span>
                            <span><i class="fa-solid fa-comments text-blue-400 mr-1"></i> <?= $post['commentsCount'] ?? 0 ?> comentários</span>
                        </div>
                    </div>
                <?php endforeach; ?>
            <?php endif; ?>
        </div>
    </div>
</div>

<?php require_once 'includes/footer.php'; ?>
