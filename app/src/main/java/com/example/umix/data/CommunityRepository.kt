package com.example.umix.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Comunidades criadas pelos usuários do app (visíveis para todos, na Home e na Busca).
 *
 * Hoje a implementação é [SessionCommunityRepository] (em memória). Para a nuvem, crie outra
 * classe que implemente esta interface (ex.: coleção "communities" no Firestore) e troque em [Communities].
 */
interface CommunityRepository {
    /** Lista sempre atualizada, da mais nova para a mais antiga. */
    val communities: StateFlow<List<ProfileCommunity>>

    /** Falha com [AccountException] se já existir uma comunidade com o mesmo nome. */
    suspend fun create(community: ProfileCommunity): Result<ProfileCommunity>
}

object Communities {
    val repository: CommunityRepository = SessionCommunityRepository
}

object SessionCommunityRepository : CommunityRepository {
    private val state = MutableStateFlow<List<ProfileCommunity>>(emptyList())
    override val communities: StateFlow<List<ProfileCommunity>> = state.asStateFlow()

    override suspend fun create(community: ProfileCommunity): Result<ProfileCommunity> {
        if (state.value.any { it.name.equals(community.name, ignoreCase = true) }) {
            return Result.failure(AccountException("Já existe uma comunidade chamada “${community.name}”"))
        }
        state.update { listOf(community) + it }
        return Result.success(community)
    }
}
