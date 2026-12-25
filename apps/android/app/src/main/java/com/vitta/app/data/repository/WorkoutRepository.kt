package com.vitta.app.data.repository

import com.vitta.app.data.local.CachedExerciseEntity
import com.vitta.app.data.local.CachedWorkoutEntity
import com.vitta.app.data.local.CachedWorkoutExerciseEntity
import com.vitta.app.data.local.LocalSessionEntity
import com.vitta.app.data.local.LocalSetEntity
import com.vitta.app.data.local.SessionDao
import com.vitta.app.data.local.SyncStatus
import com.vitta.app.data.local.WorkoutDao
import com.vitta.app.data.remote.ApiResponse
import com.vitta.app.data.remote.CoachDto
import com.vitta.app.data.remote.NetworkClientFactory
import com.vitta.app.data.remote.ProfileDto
import com.vitta.app.data.remote.RedeemInviteRequest
import com.vitta.app.data.remote.RemoteSessionDto
import com.vitta.app.data.remote.SignInRequest
import com.vitta.app.data.remote.SignUpMetadata
import com.vitta.app.data.remote.SignUpRequest
import com.vitta.app.data.remote.SupabaseAuthApi
import com.vitta.app.data.remote.SupabaseErrorResponse
import com.vitta.app.data.remote.SyncSessionPayload
import com.vitta.app.data.remote.SyncSessionsRequest
import com.vitta.app.data.remote.SyncSetPayload
import com.vitta.app.data.remote.TokenStorage
import com.vitta.app.data.remote.UpdateProfileRequest
import com.vitta.app.data.remote.VittaApi
import com.vitta.app.data.remote.WorkoutDto
import com.vitta.app.data.remote.WorkoutExerciseDto
import com.vitta.app.util.SetLimits
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import retrofit2.Response
import java.time.Instant
import java.util.UUID

sealed interface SyncResult {
    data class Success(val syncedCount: Int) : SyncResult
    data object NothingToSync : SyncResult
    data class Failure(val message: String) : SyncResult
}

data class SessionSummary(
    val session: LocalSessionEntity,
    val sets: List<LocalSetEntity>,
    val workoutExercises: List<CachedWorkoutExerciseEntity>
)

/** Quem está logado, como os topos mostram. */
data class UserIdentity(
    val name: String?,
    val handle: String?,
    val email: String?,
    val avatarUrl: String?
)

class WorkoutRepository(
    private val workoutDao: WorkoutDao,
    private val sessionDao: SessionDao,
    private val authApi: SupabaseAuthApi,
    private val vittaApi: VittaApi,
    private val tokenStorage: TokenStorage,
    private val json: Json = NetworkClientFactory.json
) {
    private val _weeklyGoal = MutableStateFlow(tokenStorage.getWeeklyGoal())

    /** Meta definida pelo coach; null sem vínculo. Persistida para uso offline. */
    val weeklyGoal: StateFlow<Int?> = _weeklyGoal.asStateFlow()

    private val _coach = MutableStateFlow(tokenStorage.getCoach())

    /** Coach vinculado; null sem vínculo. Persistido para uso offline. */
    val coach: StateFlow<CoachDto?> = _coach.asStateFlow()

    private val _identity = MutableStateFlow(readIdentity())
    val identity: StateFlow<UserIdentity> = _identity.asStateFlow()

    private fun readIdentity() = UserIdentity(
        name = tokenStorage.getUserName(),
        handle = tokenStorage.getUserHandle(),
        email = tokenStorage.getUserEmail(),
        avatarUrl = tokenStorage.getUserAvatarUrl()
    )

    fun observeWorkouts(): Flow<List<CachedWorkoutEntity>> = workoutDao.observeWorkouts()

    fun observeExercises(workoutId: String): Flow<List<CachedWorkoutExerciseEntity>> =
        workoutDao.observeExercises(workoutId)

    fun observeActiveSession(): Flow<LocalSessionEntity?> = sessionDao.observeActiveSession()

    fun observePendingCount(): Flow<Int> = sessionDao.observePendingCount()

    fun observeCompletedCountSince(sinceIso: String): Flow<Int> =
        sessionDao.observeCompletedCountSince(sinceIso)

    fun observeSetsForSession(sessionId: String): Flow<List<LocalSetEntity>> =
        sessionDao.observeSetsForSession(sessionId)

    fun observeCompletedSessions(): Flow<List<LocalSessionEntity>> =
        sessionDao.observeCompletedSessions()

    fun observeCompletedSets(): Flow<List<LocalSetEntity>> =
        sessionDao.observeCompletedSets()

    fun observeExerciseNames(): Flow<List<CachedExerciseEntity>> =
        workoutDao.observeExerciseNames()

    fun isLoggedIn(): Boolean = tokenStorage.hasSession()

    fun currentUserName(): String? = tokenStorage.getUserName()

    fun currentUserEmail(): String? = tokenStorage.getUserEmail()

    fun currentUserHandle(): String? = tokenStorage.getUserHandle()

    fun currentUserAvatarUrl(): String? = tokenStorage.getUserAvatarUrl()

    fun currentUserRole(): String = tokenStorage.getUserRole() ?: "student"

    fun isCoach(): Boolean = currentUserRole() == "coach"

    suspend fun login(email: String, password: String): Result<String> = runCatching {
        val response = authApi.signInWithPassword(SignInRequest(email.trim(), password))
        if (!response.isSuccessful) {
            error(parseSupabaseError(response, "Email ou senha inválidos."))
        }
        val body = response.body()
        val access = body?.accessToken ?: error("Resposta de login sem token.")
        val refresh = body.refreshToken ?: error("Resposta de login sem refresh token.")
        tokenStorage.saveSession(access, refresh, body.user?.id, body.user?.email ?: email.trim())
        _identity.value = readIdentity()
        // Sessão expirada limpa o storage sem passar por logout: não herdar o coach anterior.
        _coach.value = tokenStorage.getCoach()
        val role = fetchAndStoreProfile()
        if (role != "coach") {
            runCatching { refreshWorkouts() }
        }
        role
    }

    suspend fun signUp(
        fullName: String,
        email: String,
        password: String,
        role: String = "student"
    ): Result<String?> =
        runCatching {
            val normalizedRole = if (role == "coach") "coach" else "student"
            val response = authApi.signUp(
                SignUpRequest(
                    email = email.trim(),
                    password = password,
                    data = SignUpMetadata(fullName = fullName.trim(), role = normalizedRole)
                )
            )
            if (!response.isSuccessful) {
                error(parseSupabaseError(response, "Não foi possível criar sua conta."))
            }
            val body = response.body()
            val access = body?.accessToken
            val refresh = body?.refreshToken
            if (!access.isNullOrBlank() && !refresh.isNullOrBlank()) {
                tokenStorage.saveSession(
                    access,
                    refresh,
                    body.user?.id,
                    body.user?.email ?: email.trim(),
                    fullName.trim(),
                    normalizedRole
                )
                _identity.value = readIdentity()
                _coach.value = tokenStorage.getCoach()
                val resolvedRole = fetchAndStoreProfile()
                if (resolvedRole != "coach") {
                    runCatching { refreshWorkouts() }
                }
                null
            } else {
                "Conta criada! Confirme seu email e depois entre no app."
            }
        }

    suspend fun logout() {
        val token = tokenStorage.getAccessToken()
        if (!token.isNullOrBlank()) {
            runCatching { authApi.logout("Bearer $token") }
        }
        tokenStorage.clear()
        _weeklyGoal.value = null
        _coach.value = null
        _identity.value = readIdentity()
        workoutDao.replaceAll(emptyList(), emptyList())
        workoutDao.clearExerciseNames()
        sessionDao.clearAllSessions()
    }

    suspend fun fetchAndStoreProfile(): String {
        runCatching {
            val res = vittaApi.getMe()
            if (res.isSuccessful) {
                val data = res.body()?.data
                if (data != null) {
                    val profile = data.profile
                    storeProfile(profile)
                    tokenStorage.saveWeeklyGoal(data.weeklyGoal)
                    _weeklyGoal.value = data.weeklyGoal
                    tokenStorage.saveCoach(data.coach)
                    _coach.value = data.coach
                    if (profile.role == "coach" || profile.role == "student") {
                        return profile.role
                    }
                }
            }
        }
        return currentUserRole()
    }

    suspend fun updateProfile(
        fullName: String? = null,
        handle: String? = null,
        avatarUrl: String? = null
    ): Result<ProfileDto> = runCatching {
        val cleanName = fullName?.trim()?.takeIf { it.isNotEmpty() }
        val cleanHandle = handle?.trim()?.removePrefix("@")?.takeIf { it.isNotEmpty() }
        val request = UpdateProfileRequest(
            fullName = cleanName,
            handle = if (handle != null) cleanHandle else null,
            avatarUrl = avatarUrl
        )
        val res = vittaApi.updateMe(request)
        if (!res.isSuccessful) {
            error(parseVittaError(res, "Não foi possível atualizar o perfil."))
        }
        val body = res.body()
        val profile = body?.data?.profile
        if (body == null || !body.ok || profile == null) {
            error(body?.error?.message ?: "Não foi possível atualizar o perfil.")
        }
        storeProfile(profile)
        profile
    }

    private fun storeProfile(profile: ProfileDto) {
        if (profile.fullName.isNotBlank()) {
            tokenStorage.saveUserName(profile.fullName)
        }
        tokenStorage.saveUserHandle(profile.handle)
        tokenStorage.saveUserAvatarUrl(profile.avatarUrl)
        if (profile.role == "coach" || profile.role == "student") {
            tokenStorage.saveUserRole(profile.role)
        }
        _identity.value = readIdentity()
    }

    suspend fun refreshWorkouts(): Result<List<CachedWorkoutEntity>> = runCatching {
        fetchAndStoreProfile() // atualiza a meta; engole as próprias falhas
        val response = vittaApi.getWorkouts()
        if (!response.isSuccessful) {
            error(parseVittaError(response, "Não foi possível carregar os treinos."))
        }
        val payload = response.body()
        if (payload == null || !payload.ok || payload.data == null) {
            error(payload?.error?.message ?: "Não foi possível carregar os treinos.")
        }
        val (workouts, exercises) = mapWorkoutsToEntities(payload.data.workouts)
        workoutDao.replaceAll(workouts, exercises)
        cacheExerciseNames(payload.data.workouts)
        runCatching { pullRemoteSessions() }
        workouts
    }

    /** Só acrescenta: um exercício importado continua com nome depois que o treino sai da lista. */
    private suspend fun cacheExerciseNames(workouts: List<WorkoutDto>) {
        val fromWorkouts = workouts.flatMap { it.exercises }.mapNotNull { item ->
            item.exercise?.let { CachedExerciseEntity(item.exerciseId, it.name, it.muscleGroup) }
        }
        val fromLibrary = runCatching { vittaApi.getExercises().body()?.data?.exercises }
            .getOrNull().orEmpty()
            .map { CachedExerciseEntity(it.id, it.name, it.muscleGroup) }
        workoutDao.upsertExerciseNames(fromWorkouts + fromLibrary)
    }

    suspend fun pullRemoteSessions(limit: Int = 50): Int {
        var offset = 0
        var imported = 0
        val seen = mutableSetOf<String>()
        while (true) {
            val response = vittaApi.getSessions(limit = limit, includeSets = true, offset = offset)
            val payload = response.body()
            if (!response.isSuccessful || payload?.ok != true || payload.data == null) return imported
            val page = payload.data.sessions
            imported += mergeRemoteSessions(page)
            // Página repetida também encerra: nunca fica em laço.
            if (page.size < limit || !seen.addAll(page.map { it.id })) return imported
            offset += page.size
        }
    }

    private suspend fun mergeRemoteSessions(remoteSessions: List<RemoteSessionDto>): Int {
        var imported = 0
        remoteSessions.forEach { remote ->
            if (remote.completedAt.isNullOrBlank()) return@forEach
            val existing = sessionDao.getSessionById(remote.id)
            if (existing != null &&
                (existing.syncStatus == SyncStatus.IN_PROGRESS || existing.syncStatus == SyncStatus.PENDING)
            ) {
                return@forEach
            }
            if (existing?.syncStatus == SyncStatus.SYNCED &&
                sessionDao.getSetsForSession(remote.id).isNotEmpty()
            ) {
                return@forEach
            }
            val sessionEntity = LocalSessionEntity(
                id = remote.id,
                workoutId = remote.workoutId,
                title = remote.title,
                startedAt = remote.startedAt,
                completedAt = remote.completedAt,
                notes = remote.notes,
                painFlag = remote.painFlag,
                painNote = remote.painNote,
                syncStatus = SyncStatus.SYNCED
            )
            sessionDao.saveWithSets(
                sessionEntity,
                remote.sets.map { set ->
                    LocalSetEntity(
                        id = set.id,
                        sessionId = remote.id,
                        exerciseId = set.exerciseId,
                        setNumber = set.setNumber,
                        loadKg = set.loadKg,
                        reps = set.reps,
                        rpe = set.rpe,
                        notes = set.notes,
                        performedAt = set.performedAt
                    )
                }
            )
            imported++
        }
        return imported
    }

    suspend fun redeemInvite(code: String): Result<Unit> = runCatching {
        val normalized = code.trim().uppercase()
        val response = vittaApi.redeemInvite(RedeemInviteRequest(normalized))
        if (!response.isSuccessful) {
            error(parseVittaError(response, "Código de convite inválido ou expirado."))
        }
        val payload = response.body()
        if (payload == null || !payload.ok) {
            error(payload?.error?.message ?: "Não foi possível resgatar o convite.")
        }
        refreshWorkouts().getOrThrow()
    }

    suspend fun startOrResumeSession(workout: CachedWorkoutEntity): LocalSessionEntity {
        val existing = sessionDao.getActiveSession()
        if (existing != null) return existing
        val session = LocalSessionEntity(
            id = UUID.randomUUID().toString(),
            workoutId = workout.id,
            title = workout.title,
            startedAt = Instant.now().toString(),
            completedAt = null,
            notes = null,
            painFlag = false,
            painNote = null,
            syncStatus = SyncStatus.IN_PROGRESS
        )
        sessionDao.upsertSession(session)
        return session
    }

    suspend fun discardSession(id: String) = sessionDao.deleteUnsyncedSession(id)

    suspend fun getSessionSummary(sessionId: String): SessionSummary? {
        val session = sessionDao.getSessionById(sessionId) ?: return null
        val sets = sessionDao.getSetsForSession(sessionId)
        val exercises = session.workoutId?.let { workoutDao.getExercisesForWorkout(it) } ?: emptyList()
        return SessionSummary(session = session, sets = sets, workoutExercises = exercises)
    }

    suspend fun saveSet(
        sessionId: String,
        exerciseId: String,
        setNumber: Int,
        loadKg: Double,
        reps: Int,
        rpe: Int?,
        notes: String?
    ): LocalSetEntity {
        val entity = LocalSetEntity(
            id = UUID.randomUUID().toString(),
            sessionId = sessionId,
            exerciseId = exerciseId,
            setNumber = setNumber,
            // Fora da faixa a API recusa o lote inteiro e a sincronização trava.
            loadKg = loadKg.coerceIn(0.0, SetLimits.MAX_LOAD_KG),
            reps = reps.coerceIn(0, SetLimits.MAX_REPS),
            rpe = rpe?.takeIf { it in 1..10 },
            notes = notes?.trim()?.takeIf { it.isNotEmpty() },
            performedAt = Instant.now().toString()
        )
        sessionDao.upsertSet(entity)
        return entity
    }

    suspend fun completeSession(
        sessionId: String,
        notes: String?,
        painFlag: Boolean,
        painNote: String?
    ): LocalSessionEntity? {
        val current = sessionDao.getSessionById(sessionId) ?: return null
        val completed = current.copy(
            completedAt = Instant.now().toString(),
            notes = notes?.trim()?.takeIf { it.isNotEmpty() },
            painFlag = painFlag,
            painNote = if (painFlag) painNote?.trim()?.takeIf { it.isNotEmpty() } else null,
            syncStatus = SyncStatus.PENDING
        )
        sessionDao.upsertSession(completed)
        return completed
    }

    suspend fun syncPendingSessions(): SyncResult {
        val pending = sessionDao.getPendingSessions()
        if (pending.isEmpty()) return SyncResult.NothingToSync

        val payloads = pending.mapNotNull { session ->
            val sets = sessionDao.getSetsForSession(session.id)
            if (sets.isEmpty()) {
                null
            } else {
                SyncSessionPayload(
                    id = session.id,
                    workoutId = session.workoutId,
                    title = session.title,
                    startedAt = session.startedAt,
                    completedAt = session.completedAt,
                    notes = session.notes,
                    painFlag = session.painFlag,
                    painNote = session.painNote,
                    sets = sets.map { set ->
                        SyncSetPayload(
                            id = set.id,
                            exerciseId = set.exerciseId,
                            setNumber = set.setNumber,
                            loadKg = set.loadKg,
                            reps = set.reps,
                            rpe = set.rpe,
                            notes = set.notes,
                            performedAt = set.performedAt
                        )
                    }
                )
            }
        }

        if (payloads.isEmpty()) return SyncResult.NothingToSync

        val batch = payloads.take(20)
        val sentIds = batch.map { it.id }.toSet()

        return runCatching {
            val response = vittaApi.syncSessions(SyncSessionsRequest(batch))
            if (!response.isSuccessful) {
                return SyncResult.Failure(parseVittaError(response, "Falha ao sincronizar."))
            }
            val body = response.body()
            val validSyncedIds = body?.data?.syncedIds.orEmpty().filter { it in sentIds }
            if (body?.ok == true && validSyncedIds.isNotEmpty()) {
                sessionDao.updateSyncStatus(validSyncedIds, SyncStatus.SYNCED)
                SyncResult.Success(validSyncedIds.size)
            } else {
                SyncResult.Failure(body?.error?.message ?: "Resposta inválida ao sincronizar.")
            }
        }.getOrElse {
            SyncResult.Failure("Sem conexão — salvo offline.")
        }
    }

    private fun parseSupabaseError(response: Response<*>, fallback: String): String {
        val raw = runCatching { response.errorBody()?.string() }.getOrNull() ?: return fallback
        return runCatching {
            val parsed = json.decodeFromString<SupabaseErrorResponse>(raw)
            parsed.errorDescription ?: parsed.msg ?: parsed.message ?: fallback
        }.getOrDefault(fallback)
    }

    private fun parseVittaError(response: Response<*>, fallback: String): String {
        val raw = runCatching { response.errorBody()?.string() }.getOrNull() ?: return fallback
        return runCatching {
            val parsed = json.decodeFromString<ApiResponse<JsonElement>>(raw)
            parsed.error?.message ?: fallback
        }.getOrDefault(fallback)
    }

    companion object {
        fun mapWorkoutsToEntities(
            dtos: List<WorkoutDto>
        ): Pair<List<CachedWorkoutEntity>, List<CachedWorkoutExerciseEntity>> {
            // A posição na resposta é a ordem do coach; o DAO desempataria por updatedAt.
            val workouts = dtos.mapIndexed { index, dto ->
                CachedWorkoutEntity(
                    id = dto.id,
                    title = dto.title,
                    coachName = dto.coach?.fullName?.takeIf { it.isNotBlank() } ?: "Coach",
                    coachNote = dto.coachNote,
                    estimatedMinutes = dto.estimatedMinutes,
                    sortOrder = index,
                    updatedAt = dto.updatedAt
                )
            }
            val exercises = dtos.flatMap { dto -> dto.exercises.map { toCachedExercise(it, dto.id) } }
            return workouts to exercises
        }

        /** A forma que a lista de exercícios desenha, para o aluno e para o coach. */
        fun toCachedExercise(ex: WorkoutExerciseDto, workoutId: String) = CachedWorkoutExerciseEntity(
            id = ex.id,
            workoutId = workoutId,
            exerciseId = ex.exerciseId,
            exerciseName = ex.exercise?.name ?: "Exercício",
            muscleGroup = ex.exercise?.muscleGroup ?: "",
            sortOrder = ex.sortOrder,
            targetSets = ex.targetSets,
            targetReps = ex.targetReps,
            targetLoadKg = ex.targetLoadKg,
            targetRpe = ex.targetRpe,
            restSeconds = ex.restSeconds,
            notes = ex.notes
        )
    }
}
