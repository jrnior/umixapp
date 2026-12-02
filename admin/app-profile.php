<?php
require_once 'config.php';
checkAdminAuth();

$pageTitle = 'Perfil do App - uMix Admin';
$headerTitle = 'Perfil & Configurações do App';
$headerSubtitle = 'Edite nome, regras, avisos globais e o modo de manutenção do aplicativo';

$message = '';
$error = '';

// Processa salvamento das configurações do App
if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    $appName = trim($_POST['app_name'] ?? 'uMix');
    $appVersion = trim($_POST['app_version'] ?? '1.0.0');
    $globalBanner = trim($_POST['global_banner'] ?? '');
    $maintenanceMode = !empty($_POST['maintenance_mode']);
    $featuredArtist = trim($_POST['featured_artist'] ?? '');
    $appRules = trim($_POST['app_rules'] ?? '');

    $configData = [
        'appName' => $appName,
        'appVersion' => $appVersion,
        'globalBanner' => $globalBanner,
        'maintenanceMode' => $maintenanceMode,
        'featuredArtist' => $featuredArtist,
        'appRules' => $appRules,
        'updatedAt' => time()
    ];

    if (saveFirestoreDocument('app_config', 'settings', $configData)) {
        $message = 'Perfil e configurações do aplicativo atualizados com sucesso no Firestore!';
    } else {
        $error = 'Não foi possível salvar as configurações no Firestore.';
    }
}

// Carrega configurações atuais do Firestore
$currentConfig = getFirestoreDocument('app_config', 'settings') ?? [
    'appName' => 'uMix',
    'appVersion' => '1.0.0',
    'globalBanner' => 'Bem-vindo ao uMix! Descubra novos álbuns e opiniões diariamente.',
    'maintenanceMode' => false,
    'featuredArtist' => 'Radiohead',
    'appRules' => "1. Respeite os outros ouvintes nas comunidades.\n2. Não publique conteúdos ofensivos ou spam.\n3. Divirta-se descobrindo música!"
];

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

<form method="POST" class="space-y-8">
    <div class="grid grid-cols-1 lg:grid-cols-3 gap-8">

        <!-- Coluna Esquerda: Informações Gerais do App -->
        <div class="lg:col-span-2 bg-slate-900 border border-slate-800 rounded-2xl p-6 shadow-xl space-y-6">
            <div class="border-b border-slate-800 pb-4">
                <h3 class="text-lg font-bold text-white flex items-center space-x-2">
                    <i class="fa-solid fa-mobile-screen-button text-amber-400"></i>
                    <span>Informações & Banner do App</span>
                </h3>
                <p class="text-xs text-slate-400">Dados exibidos na tela inicial do aplicativo móvel</p>
            </div>

            <div class="grid grid-cols-1 md:grid-cols-2 gap-6">
                <div>
                    <label class="block text-xs font-bold uppercase tracking-wider text-slate-400 mb-2">Nome do Aplicativo</label>
                    <input type="text" name="app_name" value="<?= htmlspecialchars($currentConfig['appName'] ?? 'uMix') ?>" required class="w-full bg-slate-800 border border-slate-700 rounded-xl py-2.5 px-4 text-white text-sm focus:outline-none focus:border-amber-500 transition">
                </div>

                <div>
                    <label class="block text-xs font-bold uppercase tracking-wider text-slate-400 mb-2">Versão Atual</label>
                    <input type="text" name="app_version" value="<?= htmlspecialchars($currentConfig['appVersion'] ?? '1.0.0') ?>" required class="w-full bg-slate-800 border border-slate-700 rounded-xl py-2.5 px-4 text-white text-sm focus:outline-none focus:border-amber-500 transition">
                </div>
            </div>

            <div>
                <label class="block text-xs font-bold uppercase tracking-wider text-slate-400 mb-2">Comunicado Global (Banner Superior no App)</label>
                <textarea name="global_banner" rows="3" placeholder="Mensagem exibida no topo do aplicativo para todos os usuários..." class="w-full bg-slate-800 border border-slate-700 rounded-xl p-3.5 text-white text-sm focus:outline-none focus:border-amber-500 transition"><?= htmlspecialchars($currentConfig['globalBanner'] ?? '') ?></textarea>
                <p class="text-[11px] text-slate-500 mt-1">Deixe em branco para ocultar o banner global no aplicativo.</p>
            </div>

            <div>
                <label class="block text-xs font-bold uppercase tracking-wider text-slate-400 mb-2">Artista do Mês em Destaque</label>
                <input type="text" name="featured_artist" value="<?= htmlspecialchars($currentConfig['featuredArtist'] ?? '') ?>" placeholder="Ex: Radiohead, Tame Impala, Caetano Veloso" class="w-full bg-slate-800 border border-slate-700 rounded-xl py-2.5 px-4 text-white text-sm focus:outline-none focus:border-amber-500 transition">
            </div>

            <div>
                <label class="block text-xs font-bold uppercase tracking-wider text-slate-400 mb-2">Regras da Comunidade / Termos</label>
                <textarea name="app_rules" rows="4" class="w-full bg-slate-800 border border-slate-700 rounded-xl p-3.5 text-white text-sm focus:outline-none focus:border-amber-500 transition"><?= htmlspecialchars($currentConfig['appRules'] ?? '') ?></textarea>
            </div>
        </div>

        <!-- Coluna Direita: Modo de Manutenção e Publicação -->
        <div class="space-y-6">
            <!-- Card de Manutenção -->
            <div class="bg-slate-900 border border-slate-800 rounded-2xl p-6 shadow-xl space-y-5">
                <div class="border-b border-slate-800 pb-3">
                    <h3 class="text-base font-bold text-white flex items-center space-x-2">
                        <i class="fa-solid fa-power-off text-rose-400"></i>
                        <span>Modo de Manutenção</span>
                    </h3>
                    <p class="text-xs text-slate-400">Bloqueie temporariamente o acesso do app</p>
                </div>

                <div class="flex items-center justify-between p-4 bg-slate-800/60 rounded-xl border border-slate-700/60">
                    <div>
                        <p class="text-sm font-semibold text-white">Ativar Manutenção</p>
                        <p class="text-xs text-slate-400">Apenas admins poderão logar</p>
                    </div>
                    <label class="relative inline-flex items-center cursor-pointer">
                        <input type="checkbox" name="maintenance_mode" value="1" <?= !empty($currentConfig['maintenanceMode']) ? 'checked' : '' ?> class="sr-only peer">
                        <div class="w-11 h-6 bg-slate-700 peer-focus:outline-none rounded-full peer peer-checked:after:translate-x-full peer-checked:after:border-white after:content-[''] after:absolute after:top-[2px] after:left-[2px] after:bg-white after:border-gray-300 after:border after:rounded-full after:h-5 after:w-5 after:transition-all peer-checked:bg-rose-500"></div>
                    </label>
                </div>
            </div>

            <!-- Botão de Salvar -->
            <button type="submit" class="w-full bg-gradient-to-r from-amber-500 to-orange-600 hover:from-amber-600 hover:to-orange-700 text-white font-bold py-3.5 px-6 rounded-2xl shadow-xl shadow-orange-950/40 transition flex items-center justify-center space-x-2">
                <i class="fa-solid fa-floppy-disk"></i>
                <span>Salvar Configurações no Firestore</span>
            </button>
        </div>

    </div>
</form>

<?php require_once 'includes/footer.php'; ?>
