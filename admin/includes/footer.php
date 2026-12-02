        </div>

        <!-- Footer Global -->
        <footer class="bg-slate-900/40 border-t border-slate-800/80 px-8 py-4 text-center text-xs text-slate-500 flex flex-col sm:flex-row justify-between items-center gap-2">
            <div>
                &copy; <?= date('Y') ?> <strong class="text-slate-400">uMix App</strong> — Painel Administrativo Oficial
            </div>
            <div class="flex items-center space-x-4">
                <span class="text-slate-600">v1.0.0 PHP</span>
                <span class="text-slate-600">•</span>
                <span class="text-slate-400 font-mono text-[11px]">project: umix-45b23</span>
            </div>
        </footer>
    </main>

    <!-- Modal de Feedback (Toasts) -->
    <div id="toast" class="fixed bottom-6 right-6 z-50 transform translate-y-20 opacity-0 transition-all duration-300 pointer-events-none">
        <div class="bg-slate-800 border border-slate-700 text-white px-5 py-3.5 rounded-xl shadow-2xl flex items-center space-x-3">
            <i id="toast-icon" class="fa-solid fa-circle-check text-emerald-400 text-lg"></i>
            <span id="toast-message" class="text-sm font-medium">Operação realizada com sucesso!</span>
        </div>
    </div>

    <script>
        function showToast(message, isError = false) {
            const toast = document.getElementById('toast');
            const toastMsg = document.getElementById('toast-message');
            const toastIcon = document.getElementById('toast-icon');

            toastMsg.textContent = message;
            if (isError) {
                toastIcon.className = 'fa-solid fa-circle-xmark text-rose-400 text-lg';
            } else {
                toastIcon.className = 'fa-solid fa-circle-check text-emerald-400 text-lg';
            }

            toast.classList.remove('translate-y-20', 'opacity-0', 'pointer-events-none');
            setTimeout(() => {
                toast.classList.add('translate-y-20', 'opacity-0', 'pointer-events-none');
            }, 3500);
        }
    </script>
</body>
</html>
