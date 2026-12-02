<?php
require_once 'config.php';
checkAdminAuth();

$pageTitle = 'Comunicados & Updates - uMix Admin';
$headerTitle = 'Emitir Comunicados & Updates';
$headerSubtitle = 'Envie anúncios globais e notificações diretas para os usuários do aplicativo';

$message = '';
$error = '';

// Processa envio de novo comunicado
if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    $action = trim($_POST['action'] ?? '');

    if ($action === 'create_announcement') {
        $title = trim($_POST['title'] ?? '');
        $body = trim($_POST['body'] ?? '');
        $targetAudience = trim($_POST['target_audience'] ?? 'all');
        $type = trim($_POST['type'] ?? 'info');

        if (empty($title) || empty($body)) {
            $error = 'Preencha o título e a mensagem do comunicado.';
        } else {
            $announcementData = [
                'title' => $title,
                'body' => $body,
                'targetAudience' => $targetAudience,
                'type' => $type,
                'sender' => $_SESSION['admin_name'] ?? 'Administração uMix',
                'createdAt' => time()
            ];

            $annId = 'ann_' . time();
            if (saveFirestoreDocument('announcements', $annId, $announcementData)) {

                // Dispara notificação no Firestore para os usuários alvo
                $allUsers = getFirestoreCollection('users_public');
                $sentCount = 0;

                foreach ($allUsers as $u) {
                    $userUid = $u['uid'] ?? '';
                    if (empty($userUid)) continue;

                    $isPremium = !empty($u['isPremium']);
                    $isAdmin = !empty($u['isAdmin']);

                    $shouldSend = false;
                    if ($targetAudience === 'all') $shouldSend = true;
                    if ($targetAudience === 'premium' && $isPremium) $shouldSend = true;
                    if ($targetAudience === 'admin' && $isAdmin) $shouldSend = true;

                    if ($shouldSend) {
                        $notifData = [
                            'title' => $title,
                            'body' => $body,
                            'type' => 'system',
                            'read' => false,
                            'createdAt' => time()
                        ];
                        $notifId = 'notif_' . time() . '_' . rand(1000, 9999);
                        saveFirestoreDocument("users/{$userUid}/notifications", $notifId, $notifData);
                        $sentCount++;
                    }
                }

                $message = "Comunicado publicado com sucesso! Enviado para {$sentCount} usuários no aplicativo.";
            } else {
                $error = 'Erro ao registrar comunicado no Firestore.';
            }
        }
    } elseif ($action === 'delete_announcement') {
        $annId = trim($_POST['announcement_id'] ?? '');
        if (!empty($annId)) {
            deleteFirestoreDocument('announcements', $annId);
            $message = 'Comunicado removido do servidor.';
        }
    }
}

// Carrega comunicados emitidos
$announcements = getFirestoreCollection('announcements');

require_once 'includes/header.php';
?>

<?php if (!empty($message)): ?>
    <div class="bg-emerald-500/10 border border-emerald-500/30 text-emerald-300 px-5 py-3.5 rounded-2xl text-sm flex items-center space-x-3">
        <i class="fa-solid fa-circle-check text-emerald-400 text-lg"></i>
        <span><?= htmlspecialchars($message) ?></span>
    </div>
<?php endif; ?>

<?php if (!empty($error)): ?>
    <div class="bg-rose-500/10 border border-rose-500/30 text-rose-300 px-5 py-3.5 rounded-2xl text-sm flex items-center space-x-3">
        <i class="fa-solid fa-circle-exclamation text-rose-400 text-lg"></i>
        <span><?= htmlspecialchars($error) ?></span>
    </div>
<?php endif; ?>

<div class="grid grid-cols-1 lg:grid-cols-3 gap-8">

    <!-- Formulário de Criação -->
    <div class="lg:col-span-1 bg-slate-900 border border-slate-800 rounded-2xl p-6 shadow-xl space-y-6">
        <div class="border-b border-slate-800 pb-3">
            <h3 class="text-base font-bold text-white flex items-center space-x-2">
                <i class="fa-solid fa-paper-plane text-blue-400"></i>
                <span>Novo Comunicado / Update</span>
            </h3>
            <p class="text-xs text-slate-400">Transmita anúncios para os usuários</p>
        </div>

        <form method="POST" class="space-y-4">
            <input type="hidden" name="action" value="create_announcement">

            <div>
                <label class="block text-xs font-bold uppercase tracking-wider text-slate-400 mb-2">Público Alvo</label>
                <select name="target_audience" class="w-full bg-slate-800 border border-slate-700 rounded-xl py-2.5 px-3 text-white text-sm focus:outline-none focus:border-amber-500 transition">
                    <option value="all">Todos os Usuários</option>
                    <option value="premium">Apenas Usuários Premium</option>
                    <option value="admin">Apenas Administradores</option>
                </select>
            </div>

            <div>
                <label class="block text-xs font-bold uppercase tracking-wider text-slate-400 mb-2">Categoria</label>
                <select name="type" class="w-full bg-slate-800 border border-slate-700 rounded-xl py-2.5 px-3 text-white text-sm focus:outline-none focus:border-amber-500 transition">
                    <option value="info">Comunicado Geral</option>
                    <option value="update">Nova Atualização (Update v1.x)</option>
                    <option value="alert">Alerta Importante</option>
                    <option value="promo">Promoção uMix Premium</option>
                </select>
            </div>

            <div>
                <label class="block text-xs font-bold uppercase tracking-wider text-slate-400 mb-2">Título do Comunicado</label>
                <input type="text" name="title" required placeholder="Ex: Nova Versão v1.1 Lançada!" class="w-full bg-slate-800 border border-slate-700 rounded-xl py-2.5 px-4 text-white text-sm focus:outline-none focus:border-amber-500 transition">
            </div>

            <div>
                <label class="block text-xs font-bold uppercase tracking-wider text-slate-400 mb-2">Mensagem</label>
                <textarea name="body" rows="4" required placeholder="Escreva os detalhes da mensagem para os usuários..." class="w-full bg-slate-800 border border-slate-700 rounded-xl p-3 text-white text-sm focus:outline-none focus:border-amber-500 transition"></textarea>
            </div>

            <button type="submit" class="w-full bg-gradient-to-r from-blue-600 to-indigo-600 hover:from-blue-700 hover:to-indigo-700 text-white font-bold py-3 px-4 rounded-xl shadow-lg shadow-indigo-950/40 transition flex items-center justify-center space-x-2">
                <i class="fa-solid fa-bullhorn"></i>
                <span>Publicar & Notificar</span>
            </button>
        </form>
    </div>

    <!-- Lista de Comunicados Emitidos -->
    <div class="lg:col-span-2 bg-slate-900 border border-slate-800 rounded-2xl p-6 shadow-xl space-y-6">
        <div class="border-b border-slate-800 pb-3 flex items-center justify-between">
            <div>
                <h3 class="text-base font-bold text-white">Histórico de Transmissões</h3>
                <p class="text-xs text-slate-400">Comunicados enviados via servidor</p>
            </div>
            <span class="text-xs text-slate-400">Total: <strong class="text-white"><?= count($announcements) ?></strong></span>
        </div>

        <div class="space-y-4">
            <?php if (empty($announcements)): ?>
                <div class="py-10 text-center text-slate-500 text-xs">
                    <i class="fa-solid fa-inbox text-3xl mb-2 block opacity-40"></i>
                    Nenhum comunicado enviado ainda.
                </div>
            <?php else: ?>
                <?php foreach ($announcements as $ann): ?>
                    <?php
                        $annId = $ann['id'] ?? '';
                        $title = $ann['title'] ?? 'Sem título';
                        $body = $ann['body'] ?? '';
                        $audience = $ann['targetAudience'] ?? 'all';
                        $type = $ann['type'] ?? 'info';
                        $createdAt = !empty($ann['createdAt']) ? date('d/m/Y H:i', $ann['createdAt']) : 'Data desconhecida';
                    ?>
                    <div class="bg-slate-800/50 border border-slate-700/60 rounded-xl p-4 space-y-2 relative group">
                        <div class="flex items-center justify-between">
                            <div class="flex items-center space-x-2">
                                <span class="px-2 py-0.5 rounded text-[10px] font-bold uppercase bg-blue-500/10 text-blue-400 border border-blue-500/20">
                                    <?= htmlspecialchars($type) ?>
                                </span>
                                <span class="text-xs text-slate-400">Público: <strong class="text-slate-300"><?= $audience === 'all' ? 'Todos' : ($audience === 'premium' ? 'Premium' : 'Admins') ?></strong></span>
                            </div>
                            <span class="text-xs text-slate-500"><?= $createdAt ?></span>
                        </div>

                        <h4 class="text-sm font-bold text-white"><?= htmlspecialchars($title) ?></h4>
                        <p class="text-xs text-slate-300 whitespace-pre-line"><?= htmlspecialchars($body) ?></p>

                        <div class="pt-2 flex justify-end">
                            <form method="POST" onsubmit="return confirm('Deseja excluir este comunicado?')">
                                <input type="hidden" name="action" value="delete_announcement">
                                <input type="hidden" name="announcement_id" value="<?= htmlspecialchars($annId) ?>">
                                <button type="submit" class="text-xs text-rose-400 hover:text-rose-300 transition flex items-center space-x-1">
                                    <i class="fa-solid fa-trash-can"></i>
                                    <span>Excluir</span>
                                </button>
                            </form>
                        </div>
                    </div>
                <?php endforeach; ?>
            <?php endif; ?>
        </div>
    </div>

</div>

<?php require_once 'includes/footer.php'; ?>
