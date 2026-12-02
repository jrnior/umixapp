<?php
require_once 'config.php';
checkAdminAuth();

$uid = trim($_GET['uid'] ?? '');
if (empty($uid)) {
    header('Location: users.php');
    exit;
}

$message = '';
$error = '';

// Processa atualização do perfil do usuário pelo Admin
if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    $action = trim($_POST['action'] ?? '');

    if ($action === 'update_profile') {
        $newName = trim($_POST['name'] ?? '');
        $newBio = trim($_POST['bio'] ?? '');
        $isPremium = !empty($_POST['is_premium']);
        $isAdmin = !empty($_POST['is_admin']);
        $isBanned = !empty($_POST['is_banned']);

        if (empty($newName)) {
            $error = 'O nome do usuário não pode ficar em branco.';
        } else {
            $updateData = [
                'name' => $newName,
                'bio' => $newBio,
                'isPremium' => $isPremium,
                'isAdmin' => $isAdmin,
                'isBanned' => $isBanned
            ];

            saveFirestoreDocument('users', $uid, $updateData);
            saveFirestoreDocument('users_public', $uid, $updateData);
            $message = 'Perfil do usuário atualizado com sucesso no Firestore!';
        }
    }
}

// Carrega dados atualizados do usuário
$privUser = getFirestoreDocument('users', $uid);
$pubUser = getFirestoreDocument('users_public', $uid);
$userData = array_merge($pubUser ?? [], $privUser ?? []);

if (empty($userData)) {
    header('Location: users.php');
    exit;
}

$pageTitle = 'Detalhes do Usuário - uMix Admin';
$headerTitle = 'Gerenciamento: ' . ($userData['name'] ?? 'Usuário');
$headerSubtitle = 'Edite dados, permissões, assinaturas e veja o histórico do usuário';

// Carrega posts/reviews do usuário no Firestore
$allPosts = getFirestoreCollection('posts');
$userPosts = array_filter($allPosts, fn($p) => ($p['authorUid'] ?? '') === $uid);

require_once 'includes/header.php';
?>

<div class="mb-6 flex items-center justify-between">
    <a href="users.php" class="text-xs font-semibold text-amber-400 hover:text-amber-300 transition flex items-center space-x-2">
        <i class="fa-solid fa-arrow-left"></i>
        <span>Voltar para Lista de Usuários</span>
    </a>
</div>

<?php if (!empty($message)): ?>
    <div class="mb-6 bg-emerald-500/10 border border-emerald-500/30 text-emerald-300 px-5 py-3.5 rounded-2xl text-sm flex items-center space-x-3">
        <i class="fa-solid fa-circle-check text-emerald-400 text-lg"></i>
        <span><?= htmlspecialchars($message) ?></span>
    </div>
<?php endif; ?>

<?php if (!empty($error)): ?>
    <div class="mb-6 bg-rose-500/10 border border-rose-500/30 text-rose-300 px-5 py-3.5 rounded-2xl text-sm flex items-center space-x-3">
        <i class="fa-solid fa-circle-exclamation text-rose-400 text-lg"></i>
        <span><?= htmlspecialchars($error) ?></span>
    </div>
<?php endif; ?>

<div class="grid grid-cols-1 lg:grid-cols-3 gap-8">
    <!-- Coluna Esquerda: Edição Direta do Perfil pelo Admin -->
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

        <form method="POST" class="space-y-4">
            <input type="hidden" name="action" value="update_profile">

            <div>
                <label class="block text-xs font-bold uppercase tracking-wider text-slate-400 mb-1">Nome Exibido</label>
                <input type="text" name="name" value="<?= htmlspecialchars($userData['name'] ?? '') ?>" required class="w-full bg-slate-800 border border-slate-700 rounded-xl py-2 px-3 text-white text-xs focus:outline-none focus:border-amber-500 transition">
            </div>

            <div>
                <label class="block text-xs font-bold uppercase tracking-wider text-slate-400 mb-1">Biografia</label>
                <textarea name="bio" rows="3" class="w-full bg-slate-800 border border-slate-700 rounded-xl p-2.5 text-white text-xs focus:outline-none focus:border-amber-500 transition"><?= htmlspecialchars($userData['bio'] ?? '') ?></textarea>
            </div>

            <div class="pt-2 border-t border-slate-800 space-y-3">
                <label class="block text-xs font-bold uppercase tracking-wider text-slate-400">Permissões & Status</label>

                <!-- Toggle Premium -->
                <div class="flex items-center justify-between p-3 bg-slate-800/60 rounded-xl border border-slate-700/50">
                    <span class="text-xs font-semibold text-slate-200">uMix Premium</span>
                    <label class="relative inline-flex items-center cursor-pointer">
                        <input type="checkbox" name="is_premium" value="1" <?= !empty($userData['isPremium']) ? 'checked' : '' ?> class="sr-only peer">
                        <div class="w-9 h-5 bg-slate-700 peer-focus:outline-none rounded-full peer peer-checked:after:translate-x-full peer-checked:after:border-white after:content-[''] after:absolute after:top-[2px] after:left-[2px] after:bg-white after:border-gray-300 after:border after:rounded-full after:h-4 after:w-4 after:transition-all peer-checked:bg-amber-500"></div>
                    </label>
                </div>

                <!-- Toggle Admin -->
                <div class="flex items-center justify-between p-3 bg-slate-800/60 rounded-xl border border-slate-700/50">
                    <span class="text-xs font-semibold text-slate-200">Administrador</span>
                    <label class="relative inline-flex items-center cursor-pointer">
                        <input type="checkbox" name="is_admin" value="1" <?= !empty($userData['isAdmin']) ? 'checked' : '' ?> class="sr-only peer">
                        <div class="w-9 h-5 bg-slate-700 peer-focus:outline-none rounded-full peer peer-checked:after:translate-x-full peer-checked:after:border-white after:content-[''] after:absolute after:top-[2px] after:left-[2px] after:bg-white after:border-gray-300 after:border after:rounded-full after:h-4 after:w-4 after:transition-all peer-checked:bg-blue-500"></div>
                    </label>
                </div>

                <!-- Toggle Ban -->
                <div class="flex items-center justify-between p-3 bg-slate-800/60 rounded-xl border border-slate-700/50">
                    <span class="text-xs font-semibold text-slate-200">Banir Usuário</span>
                    <label class="relative inline-flex items-center cursor-pointer">
                        <input type="checkbox" name="is_banned" value="1" <?= !empty($userData['isBanned']) ? 'checked' : '' ?> class="sr-only peer">
                        <div class="w-9 h-5 bg-slate-700 peer-focus:outline-none rounded-full peer peer-checked:after:translate-x-full peer-checked:after:border-white after:content-[''] after:absolute after:top-[2px] after:left-[2px] after:bg-white after:border-gray-300 after:border after:rounded-full after:h-4 after:w-4 after:transition-all peer-checked:bg-rose-500"></div>
                    </label>
                </div>
            </div>

            <button type="submit" class="w-full bg-amber-500 hover:bg-amber-600 text-slate-950 font-bold py-2.5 px-4 rounded-xl shadow-lg transition text-xs flex items-center justify-center space-x-2">
                <i class="fa-solid fa-floppy-disk"></i>
                <span>Salvar Alterações</span>
            </button>
        </form>
    </div>

    <!-- Coluna Direita: Atividades e Reviews do Usuário -->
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
