<?php
require_once 'config.php';
checkAdminAuth();

$pageTitle = 'Gerenciar Usuários - uMix Admin';
$headerTitle = 'Gerenciamento de Usuários';
$headerSubtitle = 'Controle de contas, permissões, assinaturas e suspensão de acesso';

$message = '';
$error = '';

// Processa ações de atualização de usuário (Banir, Promover ADM, Conceder Premium)
if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    $targetUid = trim($_POST['target_uid'] ?? '');
    $action = trim($_POST['action'] ?? '');

    if (!empty($targetUid) && !empty($action)) {
        // Carrega dados atuais do usuário
        $privUser = getFirestoreDocument('users', $targetUid);
        $pubUser = getFirestoreDocument('users_public', $targetUid);

        if ($privUser || $pubUser) {
            $currentData = array_merge($pubUser ?? [], $privUser ?? []);

            switch ($action) {
                case 'toggle_ban':
                    $newStatus = empty($currentData['isBanned']);
                    $currentData['isBanned'] = $newStatus;
                    saveFirestoreDocument('users', $targetUid, ['isBanned' => $newStatus]);
                    saveFirestoreDocument('users_public', $targetUid, ['isBanned' => $newStatus]);
                    $message = $newStatus ? 'Usuário suspenso/banido com sucesso.' : 'Acesso do usuário reativado.';
                    break;

                case 'toggle_admin':
                    $newStatus = empty($currentData['isAdmin']);
                    $currentData['isAdmin'] = $newStatus;
                    saveFirestoreDocument('users', $targetUid, ['isAdmin' => $newStatus]);
                    saveFirestoreDocument('users_public', $targetUid, ['isAdmin' => $newStatus]);
                    $message = $newStatus ? 'Usuário promovido a Administrador.' : 'Privilégios de Administrador removidos.';
                    break;

                case 'toggle_premium':
                    $newStatus = empty($currentData['isPremium']);
                    $currentData['isPremium'] = $newStatus;
                    saveFirestoreDocument('users', $targetUid, ['isPremium' => $newStatus]);
                    saveFirestoreDocument('users_public', $targetUid, ['isPremium' => $newStatus]);
                    $message = $newStatus ? 'Assinatura uMix Premium ativada para o usuário.' : 'Assinatura uMix Premium revogada.';
                    break;
            }
        } else {
            $error = 'Usuário não encontrado no banco de dados.';
        }
    }
}

// Carrega lista de usuários do Firestore
$rawUsers = getFirestoreCollection('users_public');
$privateUsers = getFirestoreCollection('users');

// Junta dados públicos e privados
$userMap = [];
foreach ($rawUsers as $u) {
    if (!empty($u['uid'])) {
        $userMap[$u['uid']] = $u;
    }
}
foreach ($privateUsers as $pu) {
    if (!empty($pu['uid'])) {
        if (isset($userMap[$pu['uid']])) {
            $userMap[$pu['uid']] = array_merge($userMap[$pu['uid']], $pu);
        } else {
            $userMap[$pu['uid']] = $pu;
        }
    }
}

$usersList = array_values($userMap);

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

<!-- Barra de Busca e Filtros -->
<div class="bg-slate-900 border border-slate-800 rounded-2xl p-6 shadow-xl flex flex-col md:flex-row items-center justify-between gap-4">
    <div class="relative w-full md:w-96">
        <span class="absolute inset-y-0 left-0 pl-3.5 flex items-center text-slate-500">
            <i class="fa-solid fa-magnifying-glass"></i>
        </span>
        <input type="text" id="userSearch" onkeyup="filterUsers()" placeholder="Buscar por Nome, Email ou @usuário..." class="w-full bg-slate-800 border border-slate-700 rounded-xl py-2.5 pl-10 pr-4 text-white text-sm focus:outline-none focus:border-amber-500 transition">
    </div>

    <div class="flex items-center space-x-2 text-xs font-semibold text-slate-400">
        <span>Total: <strong class="text-white"><?= count($usersList) ?></strong> cadastrados</span>
    </div>
</div>

<!-- Tabela Principal de Usuários -->
<div class="bg-slate-900 border border-slate-800 rounded-2xl shadow-xl overflow-hidden">
    <div class="overflow-x-auto">
        <table class="w-full text-left text-sm" id="usersTable">
            <thead class="text-xs uppercase bg-slate-800/80 text-slate-400 border-b border-slate-800 tracking-wider">
                <tr>
                    <th class="py-3.5 px-6">Usuário</th>
                    <th class="py-3.5 px-6">Email / Contato</th>
                    <th class="py-3.5 px-6">Plano</th>
                    <th class="py-3.5 px-6">Tipo</th>
                    <th class="py-3.5 px-6">Status</th>
                    <th class="py-3.5 px-6 text-right">Ações de Gerenciamento</th>
                </tr>
            </thead>
            <tbody class="divide-y divide-slate-800/80">
                <?php if (empty($usersList)): ?>
                    <tr>
                        <td colspan="6" class="py-10 text-center text-slate-500">
                            <i class="fa-solid fa-users-slash text-3xl mb-3 block opacity-40"></i>
                            Nenhum usuário cadastrado no servidor.
                        </td>
                    </tr>
                <?php else: ?>
                    <?php foreach ($usersList as $user): ?>
                        <?php
                            $uid = $user['uid'] ?? '';
                            $name = $user['name'] ?? 'Usuário Sem Nome';
                            $username = $user['username'] ?? 'usuario';
                            $email = $user['email'] ?? 'Sem email registrado';
                            $isPremium = !empty($user['isPremium']);
                            $isAdmin = !empty($user['isAdmin']);
                            $isBanned = !empty($user['isBanned']);
                        ?>
                        <tr class="user-row hover:bg-slate-800/40 transition">
                            <td class="py-4 px-6">
                                <div class="flex items-center space-x-3">
                                    <div class="w-10 h-10 rounded-xl bg-slate-800 border border-slate-700 text-amber-400 font-bold flex items-center justify-center text-base flex-shrink-0">
                                        <?= strtoupper(substr($name, 0, 1)) ?>
                                    </div>
                                    <div>
                                        <p class="font-bold text-white text-sm name-field"><?= htmlspecialchars($name) ?></p>
                                        <p class="text-xs text-slate-400 username-field">@<?= htmlspecialchars($username) ?></p>
                                    </div>
                                </div>
                            </td>

                            <td class="py-4 px-6 text-xs text-slate-300 email-field">
                                <?= htmlspecialchars($email) ?>
                            </td>

                            <td class="py-4 px-6">
                                <?php if ($isPremium): ?>
                                    <span class="inline-flex items-center px-2.5 py-1 rounded-full text-xs font-bold bg-amber-500/10 text-amber-400 border border-amber-500/20">
                                        <i class="fa-solid fa-crown text-[10px] mr-1.5"></i> PREMIUM
                                    </span>
                                <?php else: ?>
                                    <span class="inline-flex items-center px-2.5 py-1 rounded-full text-xs font-semibold bg-slate-800 text-slate-400">
                                        GRATUITO
                                    </span>
                                <?php endif; ?>
                            </td>

                            <td class="py-4 px-6">
                                <?php if ($isAdmin): ?>
                                    <span class="inline-flex items-center px-2.5 py-1 rounded-full text-xs font-bold bg-blue-500/10 text-blue-400 border border-blue-500/20">
                                        <i class="fa-solid fa-shield-halved text-[10px] mr-1.5"></i> ADMIN
                                    </span>
                                <?php else: ?>
                                    <span class="text-xs text-slate-400">Comum</span>
                                <?php endif; ?>
                            </td>

                            <td class="py-4 px-6">
                                <?php if ($isBanned): ?>
                                    <span class="inline-flex items-center px-2.5 py-1 rounded-full text-xs font-bold bg-rose-500/10 text-rose-400 border border-rose-500/20">
                                        <i class="fa-solid fa-ban text-[10px] mr-1.5"></i> BANIDO
                                    </span>
                                <?php else: ?>
                                    <span class="inline-flex items-center px-2.5 py-1 rounded-full text-xs font-semibold bg-emerald-500/10 text-emerald-400 border border-emerald-500/20">
                                        ATIVO
                                    </span>
                                <?php endif; ?>
                            </td>

                            <td class="py-4 px-6 text-right">
                                <div class="flex items-center justify-end space-x-2">
                                    <!-- Ver Atividades / Detalhes -->
                                    <a href="user-detail.php?uid=<?= htmlspecialchars($uid) ?>" title="Ver Atividades e Detalhes" class="p-2 rounded-lg bg-slate-800 hover:bg-slate-700 text-slate-300 hover:text-white border border-slate-700 transition">
                                        <i class="fa-solid fa-eye text-xs"></i>
                                    </a>

                                    <!-- Alternar Premium -->
                                    <form method="POST" class="inline">
                                        <input type="hidden" name="target_uid" value="<?= htmlspecialchars($uid) ?>">
                                        <input type="hidden" name="action" value="toggle_premium">
                                        <button type="submit" title="<?= $isPremium ? 'Revogar Premium' : 'Conceder Premium' ?>" class="p-2 rounded-lg bg-slate-800 hover:bg-amber-500/20 text-slate-300 hover:text-amber-400 border border-slate-700 transition">
                                            <i class="fa-solid fa-crown text-xs"></i>
                                        </button>
                                    </form>

                                    <!-- Alternar Admin -->
                                    <form method="POST" class="inline">
                                        <input type="hidden" name="target_uid" value="<?= htmlspecialchars($uid) ?>">
                                        <input type="hidden" name="action" value="toggle_admin">
                                        <button type="submit" title="<?= $isAdmin ? 'Remover ADM' : 'Promover a ADM' ?>" class="p-2 rounded-lg bg-slate-800 hover:bg-blue-500/20 text-slate-300 hover:text-blue-400 border border-slate-700 transition">
                                            <i class="fa-solid fa-user-shield text-xs"></i>
                                        </button>
                                    </form>

                                    <!-- Banir / Desbanir -->
                                    <form method="POST" class="inline" onsubmit="return confirm('Deseja realmente alterar o status deste usuário?')">
                                        <input type="hidden" name="target_uid" value="<?= htmlspecialchars($uid) ?>">
                                        <input type="hidden" name="action" value="toggle_ban">
                                        <button type="submit" title="<?= $isBanned ? 'Desbanir Usuário' : 'Banir Usuário' ?>" class="p-2 rounded-lg <?= $isBanned ? 'bg-emerald-500/20 text-emerald-400 border border-emerald-500/30' : 'bg-rose-500/10 hover:bg-rose-500/20 text-rose-400 border border-rose-500/30' ?> transition">
                                            <i class="fa-solid <?= $isBanned ? 'fa-user-check' : 'fa-user-slash' ?> text-xs"></i>
                                        </button>
                                    </form>
                                </div>
                            </td>
                        </tr>
                    <?php endforeach; ?>
                <?php endif; ?>
            </tbody>
        </table>
    </div>
</div>

<script>
function filterUsers() {
    const input = document.getElementById('userSearch').value.toLowerCase();
    const rows = document.querySelectorAll('.user-row');

    rows.forEach(row => {
        const name = row.querySelector('.name-field').textContent.toLowerCase();
        const username = row.querySelector('.username-field').textContent.toLowerCase();
        const email = row.querySelector('.email-field').textContent.toLowerCase();

        if (name.includes(input) || username.includes(input) || email.includes(input)) {
            row.style.display = '';
        } else {
            row.style.display = 'none';
        }
    });
}
</script>

<?php require_once 'includes/footer.php'; ?>
