<?php
require_once 'config.php';
checkAdminAuth();

$pageTitle = 'Moderar Denúncias - uMix Admin';
$headerTitle = 'Moderação & Avaliação de Denúncias';
$headerSubtitle = 'Avalie relatórios enviados por usuários sobre posts, comentários ou perfis';

$message = '';
$error = '';

// Processa ações de moderação (Aprovar / Rejeitar)
if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    $reportId = trim($_POST['report_id'] ?? '');
    $action = trim($_POST['action'] ?? '');

    if (!empty($reportId) && !empty($action)) {
        if ($action === 'approve') {
            $report = getFirestoreDocument('reports', $reportId);
            $type = $report['type'] ?? 'post';
            $targetId = $report['targetId'] ?? '';

            if ($type === 'user' && !empty($targetId)) {
                // Denúncia de Perfil aceita -> suspende/bane o perfil do usuário imediatamente
                saveFirestoreDocument('users', $targetId, ['isBanned' => true]);
                saveFirestoreDocument('users_public', $targetId, ['isBanned' => true]);
                $message = 'Denúncia de Perfil APROVADA! O usuário foi suspenso/banido automaticamente.';
            } elseif ($type === 'comment' && !empty($targetId)) {
                // Denúncia de Comentário aceita -> remove o comentário do Firestore
                if (strpos($targetId, '/') !== false) {
                    list($postId, $commentId) = explode('/', $targetId, 2);
                    deleteFirestoreDocument("posts/{$postId}/comments", $commentId);
                } else {
                    deleteFirestoreDocument('comments', $targetId);
                }
                $message = 'Denúncia de Comentário APROVADA! O comentário foi removido do aplicativo.';
            } elseif ($type === 'post' && !empty($targetId)) {
                // Denúncia de Post aceita -> remove a publicação do Firestore
                deleteFirestoreDocument('posts', $targetId);
                $message = 'Denúncia de Publicação APROVADA! O post foi removido do aplicativo.';
            } else {
                $message = 'Denúncia APROVADA com sucesso.';
            }

            saveFirestoreDocument('reports', $reportId, ['status' => 'approved', 'moderatedAt' => time()]);
        } elseif ($action === 'reject') {
            saveFirestoreDocument('reports', $reportId, ['status' => 'rejected', 'moderatedAt' => time()]);
            $message = 'Denúncia REJEITADA e descartada com sucesso.';
        } elseif ($action === 'create_sample') {
            // Cria denúncia de exemplo para teste
            $sampleReport = [
                'type' => 'post',
                'targetId' => 'post_demo_1',
                'targetTitle' => 'Review ofensiva em álbum do Radiohead',
                'reason' => 'Uso de linguagem imprópria e comportamento tóxico nos comentários.',
                'reportedByUid' => 'uid_bruno',
                'reportedByName' => 'Bruno Batista',
                'createdAt' => time(),
                'status' => 'pending'
            ];
            $newId = 'rep_' . time();
            saveFirestoreDocument('reports', $newId, $sampleReport);
            $message = 'Denúncia de teste criada no Firestore com sucesso!';
        }
    }
}

// Carrega denúncias do Firestore
$reports = getFirestoreCollection('reports');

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

<!-- Barra Superior com Criar Teste -->
<div class="flex items-center justify-between bg-slate-900 border border-slate-800 rounded-2xl p-6 shadow-xl">
    <div>
        <h3 class="text-base font-bold text-white">Fila de Denúncias</h3>
        <p class="text-xs text-slate-400">Total de <strong class="text-white"><?= count($reports) ?></strong> denúncias no banco de dados</p>
    </div>

    <form method="POST">
        <input type="hidden" name="report_id" value="demo">
        <input type="hidden" name="action" value="create_sample">
        <button type="submit" class="bg-slate-800 hover:bg-slate-700 text-slate-300 border border-slate-700 px-4 py-2.5 rounded-xl text-xs font-bold transition flex items-center space-x-2">
            <i class="fa-solid fa-plus text-amber-400"></i>
            <span>Gerar Denúncia de Teste</span>
        </button>
    </form>
</div>

<!-- Lista de Denúncias -->
<div class="space-y-4">
    <?php if (empty($reports)): ?>
        <div class="bg-slate-900 border border-slate-800 rounded-2xl p-12 text-center text-slate-500 space-y-3">
            <i class="fa-solid fa-shield-check text-4xl opacity-40 text-emerald-400 block"></i>
            <h4 class="text-base font-bold text-slate-300">Nenhuma denúncia pendente</h4>
            <p class="text-xs text-slate-500">O aplicativo não possui denúncias aguardando moderação no momento.</p>
        </div>
    <?php else: ?>
        <?php foreach ($reports as $report): ?>
            <?php
                $repId = $report['id'] ?? '';
                $type = $report['type'] ?? 'post';
                $targetTitle = $report['targetTitle'] ?? 'Conteúdo sem título';
                $reason = $report['reason'] ?? 'Sem motivo informado';
                $reporter = $report['reportedByName'] ?? 'Usuário Anônimo';
                $status = $report['status'] ?? 'pending';
                $createdAt = !empty($report['createdAt']) ? date('d/m/Y H:i', $report['createdAt']) : 'Data desconhecida';
            ?>
            <div class="bg-slate-900 border border-slate-800 rounded-2xl p-6 shadow-xl flex flex-col md:flex-row items-start md:items-center justify-between gap-6 hover:border-slate-700 transition">
                <div class="space-y-2 flex-1">
                    <div class="flex items-center space-x-3">
                        <span class="px-2.5 py-1 rounded-full text-[11px] font-bold bg-amber-500/10 text-amber-400 border border-amber-500/20 uppercase">
                            <?= htmlspecialchars($type) ?>
                        </span>
                        <span class="text-xs text-slate-500"><?= $createdAt ?></span>
                        <?php if ($status === 'approved'): ?>
                            <span class="px-2.5 py-0.5 rounded-full text-[10px] font-bold bg-emerald-500/10 text-emerald-400 border border-emerald-500/20">APROVADA</span>
                        <?php elseif ($status === 'rejected'): ?>
                            <span class="px-2.5 py-0.5 rounded-full text-[10px] font-bold bg-slate-800 text-slate-400">DESCAR TADA</span>
                        <?php else: ?>
                            <span class="px-2.5 py-0.5 rounded-full text-[10px] font-bold bg-rose-500/10 text-rose-400 border border-rose-500/20">PENDENTE</span>
                        <?php endif; ?>
                    </div>

                    <h4 class="text-base font-bold text-white"><?= htmlspecialchars($targetTitle) ?></h4>
                    <p class="text-xs text-slate-300 bg-slate-800/60 p-3 rounded-xl border border-slate-700/50">
                        <strong class="text-slate-400 block mb-1">Motivo da Denúncia:</strong>
                        <?= htmlspecialchars($reason) ?>
                    </p>
                    <p class="text-xs text-slate-500">Denunciado por: <strong class="text-slate-400"><?= htmlspecialchars($reporter) ?></strong></p>
                </div>

                <!-- Ações -->
                <?php if ($status === 'pending'): ?>
                    <div class="flex items-center space-x-3 self-end md:self-center">
                        <form method="POST">
                            <input type="hidden" name="report_id" value="<?= htmlspecialchars($repId) ?>">
                            <input type="hidden" name="action" value="reject">
                            <button type="submit" class="bg-slate-800 hover:bg-slate-700 text-slate-300 border border-slate-700 px-4 py-2.5 rounded-xl text-xs font-bold transition">
                                Rejeitar
                            </button>
                        </form>

                        <form method="POST">
                            <input type="hidden" name="report_id" value="<?= htmlspecialchars($repId) ?>">
                            <input type="hidden" name="action" value="approve">
                            <button type="submit" class="bg-rose-600 hover:bg-rose-700 text-white px-4 py-2.5 rounded-xl text-xs font-bold transition shadow-lg shadow-rose-950/40">
                                Aprovar & Punir
                            </button>
                        </form>
                    </div>
                <?php endif; ?>
            </div>
        <?php endforeach; ?>
    <?php endif; ?>
</div>

<?php require_once 'includes/footer.php'; ?>
