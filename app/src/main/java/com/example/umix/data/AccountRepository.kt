package com.example.umix.data

/**
 * Contas do app. As telas só conversam com esta interface.
 *
 * Hoje a implementação é [SessionAccountRepository] (tudo em memória, some ao fechar o app).
 * Para o banco na nuvem, crie outra classe que implemente esta interface
 * (ex.: FirebaseAccountRepository usando Firebase Auth + Firestore) e troque em [Accounts].
 */
interface AccountRepository {
    /** Cria a conta e devolve o perfil inicial. Falha com [AccountException] se email/@ já existir. */
    suspend fun signUp(name: String, email: String, password: String, birthDigits: String): Result<UserProfile>

    /** `login` pode ser o email ou o @usuário. */
    suspend fun signIn(login: String, password: String): Result<UserProfile>

    /** Salva alterações do perfil (reviews, comunidades, edição de perfil...). */
    suspend fun update(profile: UserProfile)
}

/** Erro com mensagem pronta para mostrar ao usuário. */
class AccountException(message: String) : Exception(message)

/** Ponto único de troca da implementação. */
object Accounts {
    val repository: AccountRepository = SessionAccountRepository
}

/**
 * Contas só em memória, válidas enquanto o processo do app estiver vivo.
 * Já vem com a conta de exemplo junior@umix.com / junior123.
 *
 * Atenção: a senha fica em texto puro aqui por ser temporário. No backend real,
 * use o próprio serviço de autenticação (ex.: Firebase Auth), nunca guarde senha no perfil.
 */
object SessionAccountRepository : AccountRepository {
    private class Account(val password: String, var profile: UserProfile)

    // chave = email em minúsculas
    private val accounts = mutableMapOf(
        sampleUser.email to Account("junior123", sampleUser)
    )

    override suspend fun signUp(name: String, email: String, password: String, birthDigits: String): Result<UserProfile> {
        val key = email.trim().lowercase()
        val handle = toHandle(name)
        return when {
            handle.isEmpty() -> Result.failure(AccountException("Use letras ou números no nome de usuário"))
            accounts.containsKey(key) -> Result.failure(AccountException("Já existe uma conta com este email"))
            accounts.values.any { it.profile.username == handle } ->
                Result.failure(AccountException("O usuário @$handle já está em uso"))
            else -> {
                val profile = newUserProfile(name.trim(), handle, key, birthDigits)
                accounts[key] = Account(password, profile)
                Result.success(profile)
            }
        }
    }

    override suspend fun signIn(login: String, password: String): Result<UserProfile> {
        val typed = login.trim().lowercase().removePrefix("@")
        val account = accounts[typed] ?: accounts.values.firstOrNull { it.profile.username == typed }
        return if (account != null && account.password == password) {
            Result.success(account.profile)
        } else {
            Result.failure(AccountException("Email ou senha incorretos"))
        }
    }

    override suspend fun update(profile: UserProfile) {
        accounts[profile.email.lowercase()]?.profile = profile
    }
}
