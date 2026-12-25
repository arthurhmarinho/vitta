package com.vitta.app

import kotlinx.serialization.json.JsonObject
import com.vitta.app.data.remote.UpdateExerciseRequest
import com.vitta.app.data.remote.ExerciseData
import com.vitta.app.data.remote.AssignWorkoutRequest
import com.vitta.app.data.local.CachedExerciseEntity
import com.vitta.app.data.remote.ImportPreviewDto
import com.vitta.app.data.remote.ImportRequestDto
import com.vitta.app.data.remote.ImportResultDto
import com.vitta.app.data.remote.PreviewImportRequest
import com.vitta.app.data.local.CachedWorkoutEntity
import com.vitta.app.data.local.CachedWorkoutExerciseEntity
import com.vitta.app.data.local.LocalSessionEntity
import com.vitta.app.data.local.LocalSetEntity
import com.vitta.app.data.local.SessionDao
import com.vitta.app.data.local.SyncStatus
import com.vitta.app.data.local.WorkoutDao
import com.vitta.app.data.remote.ApiResponse
import com.vitta.app.data.remote.AuthSessionResponse
import com.vitta.app.data.remote.AuthUserDto
import com.vitta.app.data.remote.CoachDto
import com.vitta.app.data.remote.NetworkClientFactory
import com.vitta.app.data.remote.CreateInviteRequest
import com.vitta.app.data.remote.CreateWorkoutRequest
import com.vitta.app.data.remote.ExerciseSummaryDto
import com.vitta.app.data.remote.ExercisesData
import com.vitta.app.data.remote.InviteData
import com.vitta.app.data.remote.InvitesData
import com.vitta.app.data.remote.MeData
import com.vitta.app.data.remote.ProfileDto
import com.vitta.app.data.remote.ProfileSummaryDto
import com.vitta.app.data.remote.ProgressData
import com.vitta.app.data.remote.RedeemInviteData
import com.vitta.app.data.remote.RedeemInviteRequest
import com.vitta.app.data.remote.RefreshTokenRequest
import com.vitta.app.data.remote.RemoteSessionDto
import com.vitta.app.data.remote.RemoteSessionSetDto
import com.vitta.app.data.remote.SessionsData
import com.vitta.app.data.remote.SignInRequest
import com.vitta.app.data.remote.SignUpRequest
import com.vitta.app.data.remote.SingleWorkoutData
import com.vitta.app.data.remote.StudentsData
import com.vitta.app.data.remote.SupabaseAuthApi
import com.vitta.app.data.remote.SyncSessionsData
import com.vitta.app.data.remote.SyncSessionsRequest
import com.vitta.app.data.remote.TokenStorage
import com.vitta.app.data.remote.UpdateProfileData
import com.vitta.app.data.remote.UpdateProfileRequest
import com.vitta.app.data.remote.UpdateWeeklyGoalRequest
import com.vitta.app.data.remote.VittaApi
import com.vitta.app.data.remote.WorkoutDto
import com.vitta.app.data.remote.WorkoutExerciseDto
import com.vitta.app.data.remote.WorkoutsData
import com.vitta.app.data.repository.SyncResult
import com.vitta.app.data.repository.WorkoutRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonElement
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Call
import retrofit2.Response

class WorkoutRepositoryTest {

    @Test
    fun `mapWorkoutsToEntities preserves coach name and exercise targets`() {
        val dto = WorkoutDto(
            id = "w-1",
            coachId = "c-1",
            studentId = "s-1",
            title = "Inferiores A",
            coachNote = "Controle a descida",
            estimatedMinutes = 50,
            sortOrder = 0,
            updatedAt = "2026-12-21T10:00:00Z",
            coach = ProfileSummaryDto(id = "c-1", fullName = "Coach Carlos"),
            exercises = listOf(
                WorkoutExerciseDto(
                    id = "we-1",
                    workoutId = "w-1",
                    exerciseId = "ex-1",
                    sortOrder = 0,
                    targetSets = 4,
                    targetReps = 8,
                    targetLoadKg = 60.0,
                    targetRpe = 8,
                    exercise = ExerciseSummaryDto(
                        id = "ex-1",
                        name = "Agachamento livre",
                        muscleGroup = "Pernas"
                    )
                )
            )
        )

        val (workouts, exercises) = WorkoutRepository.mapWorkoutsToEntities(listOf(dto))
        assertEquals(1, workouts.size)
        assertEquals("Coach Carlos", workouts[0].coachName)
        assertEquals(1, exercises.size)
        assertEquals("Agachamento livre", exercises[0].exerciseName)
        assertEquals(60.0, exercises[0].targetLoadKg ?: 0.0, 0.001)
    }

    @Test
    fun `mapWorkoutsToEntities keeps API order in sortOrder`() {
        val dtos = listOf("a" to "2026-12-01T10:00:00Z", "b" to "2026-12-20T10:00:00Z").map { (id, updated) ->
            WorkoutDto(id = id, coachId = "c-1", title = id, sortOrder = 0, updatedAt = updated)
        }
        val (workouts, _) = WorkoutRepository.mapWorkoutsToEntities(dtos)
        assertEquals(listOf("a" to 0, "b" to 1), workouts.map { it.id to it.sortOrder })
    }

    @Test
    fun `startOrResumeSession reuses existing IN_PROGRESS session`() = runTest {
        val workoutDao = FakeWorkoutDao()
        val sessionDao = FakeSessionDao()
        val repo = createRepository(workoutDao, sessionDao, FakeVittaApi())

        val workout = CachedWorkoutEntity(
            id = "w-1",
            title = "Inferiores A",
            coachName = "Coach",
            coachNote = null,
            estimatedMinutes = 45,
            sortOrder = 0,
            updatedAt = "2026-12-21T10:00:00Z"
        )

        val first = repo.startOrResumeSession(workout)
        val second = repo.startOrResumeSession(workout)
        assertEquals(first.id, second.id)
        assertEquals(SyncStatus.IN_PROGRESS, second.syncStatus)
    }

    @Test
    fun `completeSession marks PENDING and syncPendingSessions transitions to SYNCED`() = runTest {
        val workoutDao = FakeWorkoutDao()
        val sessionDao = FakeSessionDao()
        var capturedRequest: SyncSessionsRequest? = null
        val api = FakeVittaApi(
            syncHandler = { req ->
                capturedRequest = req
                Response.success(
                    ApiResponse(
                        ok = true,
                        data = SyncSessionsData(syncedIds = req.sessions.map { it.id })
                    )
                )
            }
        )
        val repo = createRepository(workoutDao, sessionDao, api)

        val workout = CachedWorkoutEntity(
            id = "w-1",
            title = "Push A",
            coachName = "Coach",
            coachNote = null,
            estimatedMinutes = 40,
            sortOrder = 0,
            updatedAt = "2026-12-21T10:00:00Z"
        )
        val session = repo.startOrResumeSession(workout)
        repo.saveSet(
            sessionId = session.id,
            exerciseId = "ex-1",
            setNumber = 1,
            loadKg = 42.5,
            reps = 10,
            rpe = 7,
            notes = "Boa execução"
        )

        val completed = repo.completeSession(
            sessionId = session.id,
            notes = null,
            painFlag = true,
            painNote = "Leve incômodo no ombro"
        )
        assertNotNull(completed)
        assertEquals(SyncStatus.PENDING, completed?.syncStatus)
        assertTrue(completed?.painFlag == true)

        val syncResult = repo.syncPendingSessions()
        assertEquals(SyncResult.Success(1), syncResult)
        assertEquals(SyncStatus.SYNCED, sessionDao.getSessionById(session.id)?.syncStatus)
        assertEquals(1, capturedRequest?.sessions?.size)
        assertEquals(1, capturedRequest?.sessions?.first()?.sets?.size)
    }

    @Test
    fun `syncPendingSessions keeps PENDING status on HTTP failure`() = runTest {
        val workoutDao = FakeWorkoutDao()
        val sessionDao = FakeSessionDao()
        val api = FakeVittaApi(
            syncHandler = {
                Response.error(500, """{"ok":false,"error":{"code":"ERR","message":"Falha"}}""".toResponseBody())
            }
        )
        val repo = createRepository(workoutDao, sessionDao, api)

        val workout = CachedWorkoutEntity("w-1", "Pull A", "Coach", null, 40, 0, "")
        val session = repo.startOrResumeSession(workout)
        repo.saveSet(session.id, "ex-1", 1, 50.0, 8, 8, null)
        repo.completeSession(session.id, null, false, null)

        val result = repo.syncPendingSessions()
        assertTrue(result is SyncResult.Failure)
        assertEquals(SyncStatus.PENDING, sessionDao.getSessionById(session.id)?.syncStatus)
    }

    @Test
    fun `pullRemoteSessions imports completed sessions and preserves PENDING and IN_PROGRESS`() = runTest {
        val workoutDao = FakeWorkoutDao()
        val sessionDao = FakeSessionDao()

        // Seed local PENDING and IN_PROGRESS sessions that must not be overwritten
        sessionDao.upsertSession(
            LocalSessionEntity(
                id = "sess-pending",
                workoutId = "w-1",
                title = "Local Pending",
                startedAt = "2026-12-20T10:00:00Z",
                completedAt = "2026-12-20T11:00:00Z",
                notes = "offline",
                painFlag = false,
                painNote = null,
                syncStatus = SyncStatus.PENDING
            )
        )
        sessionDao.upsertSession(
            LocalSessionEntity(
                id = "sess-active",
                workoutId = "w-1",
                title = "Local Active",
                startedAt = "2026-12-21T10:00:00Z",
                completedAt = null,
                notes = null,
                painFlag = false,
                painNote = null,
                syncStatus = SyncStatus.IN_PROGRESS
            )
        )

        val remoteSessions = listOf(
            RemoteSessionDto(
                id = "sess-pending",
                workoutId = "w-1",
                title = "Remote Overwrite Attempt",
                startedAt = "2026-12-20T10:00:00Z",
                completedAt = "2026-12-20T11:00:00Z"
            ),
            RemoteSessionDto(
                id = "sess-active",
                workoutId = "w-1",
                title = "Remote Active Attempt",
                startedAt = "2026-12-21T10:00:00Z",
                completedAt = "2026-12-21T11:00:00Z"
            ),
            RemoteSessionDto(
                id = "sess-remote-open",
                workoutId = "w-1",
                title = "Unfinished Remote",
                startedAt = "2026-12-19T10:00:00Z",
                completedAt = null
            ),
            RemoteSessionDto(
                id = "sess-cloud-1",
                workoutId = "w-1",
                title = "Inferiores Cloud",
                startedAt = "2026-12-18T10:00:00Z",
                completedAt = "2026-12-18T11:00:00Z",
                sets = listOf(
                    RemoteSessionSetDto(
                        id = "set-1",
                        sessionId = "sess-cloud-1",
                        exerciseId = "ex-1",
                        setNumber = 1,
                        loadKg = 82.5,
                        reps = 8,
                        rpe = 8,
                        performedAt = "2026-12-18T10:15:00Z"
                    )
                )
            )
        )

        val api = FakeVittaApi(
            sessionsHandler = {
                Response.success(ApiResponse(ok = true, data = SessionsData(remoteSessions)))
            }
        )
        val repo = createRepository(workoutDao, sessionDao, api)
        val imported = repo.pullRemoteSessions()

        assertEquals(1, imported)
        assertEquals("Local Pending", sessionDao.getSessionById("sess-pending")?.title)
        assertEquals(SyncStatus.PENDING, sessionDao.getSessionById("sess-pending")?.syncStatus)
        assertEquals("Local Active", sessionDao.getSessionById("sess-active")?.title)
        assertEquals(SyncStatus.IN_PROGRESS, sessionDao.getSessionById("sess-active")?.syncStatus)
        assertEquals(null, sessionDao.getSessionById("sess-remote-open"))
        assertEquals(SyncStatus.SYNCED, sessionDao.getSessionById("sess-cloud-1")?.syncStatus)
        assertEquals(1, sessionDao.getSetsForSession("sess-cloud-1").size)
        assertEquals(82.5, sessionDao.getSetsForSession("sess-cloud-1").first().loadKg, 0.001)
    }

    @Test
    fun `pullRemoteSessions baixa todas as paginas e nao regrava na segunda vez`() = runTest {
        val remote = (1..5).map { n ->
            RemoteSessionDto(
                id = "s$n",
                title = "Importado $n",
                startedAt = "2025-11-0${n}T12:00:00+00:00",
                completedAt = "2025-11-0${n}T12:00:00+00:00",
                sets = listOf(
                    RemoteSessionSetDto("set-$n", "s$n", "ex", 1, 40.0, 10, 8, null, "2025-11-0${n}T12:00:00+00:00")
                )
            )
        }
        val offsets = mutableListOf<Int>()
        val api = FakeVittaApi(pageHandler = { offset ->
            offsets += offset
            Response.success(ApiResponse(ok = true, data = SessionsData(remote.drop(offset).take(2))))
        })
        val repo = createRepository(FakeWorkoutDao(), FakeSessionDao(), api)

        assertEquals(5, repo.pullRemoteSessions(limit = 2))
        assertEquals(listOf(0, 2, 4), offsets)
        assertEquals(0, repo.pullRemoteSessions(limit = 2))
    }

    @Test
    fun `updateProfile persists name handle and avatar url in token storage`() = runTest {
        val workoutDao = FakeWorkoutDao()
        val sessionDao = FakeSessionDao()
        val tokenStorage = FakeTokenStorage()
        val api = FakeVittaApi(
            updateMeHandler = { req ->
                Response.success(
                    ApiResponse(
                        ok = true,
                        data = UpdateProfileData(
                            profile = ProfileDto(
                                id = "user-1",
                                role = "student",
                                fullName = req.fullName ?: "Arthur Marinho",
                                handle = req.handle ?: "arthur",
                                avatarUrl = req.avatarUrl ?: "https://example.com/avatar.jpg"
                            )
                        )
                    )
                )
            }
        )
        val repo = WorkoutRepository(
            workoutDao = workoutDao,
            sessionDao = sessionDao,
            authApi = FakeAuthApi(),
            vittaApi = api,
            tokenStorage = tokenStorage
        )

        val result = repo.updateProfile(fullName = "Arthur Marinho", handle = "@arthur")
        assertTrue(result.isSuccess)
        assertEquals("Arthur Marinho", repo.currentUserName())
        assertEquals("arthur", repo.currentUserHandle())
        assertEquals("https://example.com/avatar.jpg", repo.currentUserAvatarUrl())
    }

    @Test
    fun `weekly goal is stored, survives failures and profile updates, and is cleared on logout`() = runTest {
        val tokenStorage = FakeTokenStorage()
        val profile = ProfileDto(id = "user-1", role = "student", fullName = "Aluno")
        var online = true
        val api = FakeVittaApi(
            meHandler = {
                if (online) {
                    Response.success(
                        ApiResponse(
                            ok = true,
                            data = MeData(AuthUserDto("user-1"), profile, weeklyGoal = 3)
                        )
                    )
                } else {
                    Response.error(500, "{}".toResponseBody())
                }
            },
            updateMeHandler = {
                Response.success(ApiResponse(ok = true, data = UpdateProfileData(profile)))
            }
        )
        val repo = WorkoutRepository(FakeWorkoutDao(), FakeSessionDao(), FakeAuthApi(), api, tokenStorage)

        assertTrue(repo.refreshWorkouts().isSuccess)
        assertEquals(3, repo.weeklyGoal.value)
        assertEquals(3, tokenStorage.getWeeklyGoal())

        online = false
        assertTrue(repo.refreshWorkouts().isSuccess)
        assertEquals(3, repo.weeklyGoal.value)

        repo.updateProfile(fullName = "Aluno").getOrThrow()
        assertEquals(3, repo.weeklyGoal.value)

        repo.logout()
        assertEquals(null, repo.weeklyGoal.value)
        assertEquals(null, tokenStorage.getWeeklyGoal())
    }

    @Test
    fun `coach is stored, survives failures, follows the API and is cleared on logout`() = runTest {
        val tokenStorage = FakeTokenStorage()
        val profile = ProfileDto(id = "user-1", role = "student", fullName = "Aluno")
        val coach = CoachDto(id = "c-1", fullName = "Coach Carlos", handle = "carlos")
        var online = true
        var linked: CoachDto? = coach
        val api = FakeVittaApi(meHandler = {
            if (online) {
                Response.success(ApiResponse(ok = true, data = MeData(AuthUserDto("user-1"), profile, coach = linked)))
            } else {
                Response.error(500, "{}".toResponseBody())
            }
        })
        val repo = WorkoutRepository(FakeWorkoutDao(), FakeSessionDao(), FakeAuthApi(), api, tokenStorage)

        repo.fetchAndStoreProfile()
        assertEquals(coach, repo.coach.value)
        assertEquals(coach, tokenStorage.getCoach())

        online = false
        repo.fetchAndStoreProfile()
        assertEquals(coach, repo.coach.value)

        online = true
        linked = null
        repo.fetchAndStoreProfile()
        assertEquals(null, repo.coach.value)
        assertEquals(null, tokenStorage.getCoach())

        linked = coach
        repo.fetchAndStoreProfile()
        repo.logout()
        assertEquals(null, repo.coach.value)
        assertEquals(null, tokenStorage.getCoach())
    }

    @Test
    fun `identity follows updateProfile and logout`() = runTest {
        val api = FakeVittaApi(updateMeHandler = {
            val profile = ProfileDto(id = "user-1", role = "student", fullName = "Novo Nome", handle = "novo")
            Response.success(ApiResponse(ok = true, data = UpdateProfileData(profile)))
        })
        val repo = createRepository(FakeWorkoutDao(), FakeSessionDao(), api)
        assertEquals("Aluno", repo.identity.value.name)

        repo.updateProfile(fullName = "Novo Nome").getOrThrow()
        assertEquals("Novo Nome", repo.identity.value.name)
        assertEquals("novo", repo.identity.value.handle)

        repo.logout()
        assertEquals(null, repo.identity.value.name)
        assertEquals(null, repo.identity.value.email)
    }

    @Test
    fun `saveSet keeps load and reps inside the API limits`() = runTest {
        val repo = createRepository(FakeWorkoutDao(), FakeSessionDao(), FakeVittaApi())
        val set = repo.saveSet("s", "ex-1", 1, 1500.0, 300, 8, null)
        assertEquals(1000.0, set.loadKg, 0.0)
        assertEquals(200, set.reps)
    }

    @Test
    fun `MeData without coach is still read`() {
        val me = NetworkClientFactory.json.decodeFromString<MeData>(
            """{"user":{"id":"u"},"profile":{"id":"u","role":"student"}}"""
        )
        assertEquals(null, me.coach)
    }

    private fun createRepository(
        workoutDao: WorkoutDao,
        sessionDao: SessionDao,
        vittaApi: VittaApi
    ): WorkoutRepository {
        return WorkoutRepository(
            workoutDao = workoutDao,
            sessionDao = sessionDao,
            authApi = FakeAuthApi(),
            vittaApi = vittaApi,
            tokenStorage = FakeTokenStorage()
        )
    }
}

private class FakeTokenStorage : TokenStorage {
    private var access: String? = "token"
    private var refresh: String? = "refresh"
    private var userId: String? = "user-1"
    private var email: String? = "aluno@vitta.app"
    private var name: String? = "Aluno"
    private var handle: String? = null
    private var avatarUrl: String? = null
    private var role: String? = "student"

    override fun getAccessToken() = access
    override fun getRefreshToken() = refresh
    override fun getUserId() = userId
    override fun getUserEmail() = email
    override fun getUserName() = name
    override fun getUserHandle() = handle
    override fun getUserAvatarUrl() = avatarUrl
    override fun getUserRole() = role
    private var weeklyGoal: Int? = null
    override fun getWeeklyGoal() = weeklyGoal
    override fun saveWeeklyGoal(goal: Int?) {
        weeklyGoal = goal
    }
    private var coach: CoachDto? = null
    override fun getCoach() = coach
    override fun saveCoach(coach: CoachDto?) {
        this.coach = coach
    }
    override fun saveSession(
        accessToken: String,
        refreshToken: String,
        userId: String?,
        email: String?,
        fullName: String?,
        role: String?
    ) {
        access = accessToken
        refresh = refreshToken
        this.userId = userId
        this.email = email
        if (fullName != null) name = fullName
        if (role != null) this.role = role
    }
    override fun saveUserName(fullName: String) {
        name = fullName
    }
    override fun saveUserHandle(handle: String?) {
        this.handle = handle
    }
    override fun saveUserAvatarUrl(avatarUrl: String?) {
        this.avatarUrl = avatarUrl
    }
    override fun saveUserRole(role: String) {
        this.role = role
    }
    override fun clear() {
        access = null
        refresh = null
        email = null
        name = null
        coach = null
        handle = null
        avatarUrl = null
        role = null
        weeklyGoal = null
    }
}

private class FakeAuthApi : SupabaseAuthApi {
    override suspend fun signInWithPassword(request: SignInRequest): Response<AuthSessionResponse> =
        throw NotImplementedError()

    override suspend fun signUp(request: SignUpRequest): Response<AuthSessionResponse> =
        throw NotImplementedError()

    override fun refreshTokenCall(request: RefreshTokenRequest): Call<AuthSessionResponse> =
        throw NotImplementedError()

    override suspend fun logout(authorization: String): Response<Unit> = Response.success(Unit)
}

private class FakeVittaApi(
    private val syncHandler: (SyncSessionsRequest) -> Response<ApiResponse<SyncSessionsData>> = {
        Response.success(ApiResponse(ok = true, data = SyncSessionsData()))
    },
    private val pageHandler: ((Int) -> Response<ApiResponse<SessionsData>>)? = null,
    private val sessionsHandler: () -> Response<ApiResponse<SessionsData>> = {
        Response.success(ApiResponse(ok = true, data = SessionsData()))
    },
    private val meHandler: () -> Response<ApiResponse<MeData>> = {
        Response.error(500, "{}".toResponseBody())
    },
    private val updateMeHandler: (UpdateProfileRequest) -> Response<ApiResponse<UpdateProfileData>> = {
        throw NotImplementedError()
    }
) : VittaApi {
    override suspend fun getMe(): Response<ApiResponse<MeData>> = meHandler()
    override suspend fun updateStudent(
        studentId: String,
        request: UpdateWeeklyGoalRequest
    ): Response<ApiResponse<JsonElement>> = throw NotImplementedError()
    override suspend fun updateMe(request: UpdateProfileRequest): Response<ApiResponse<UpdateProfileData>> =
        updateMeHandler(request)
    override suspend fun getWorkouts(studentId: String?, templates: Boolean?): Response<ApiResponse<WorkoutsData>> =
        Response.success(ApiResponse(ok = true, data = WorkoutsData()))
    override suspend fun getWorkout(workoutId: String): Response<ApiResponse<SingleWorkoutData>> =
        throw NotImplementedError()
    override suspend fun updateWorkout(workoutId: String, request: JsonObject): Response<ApiResponse<SingleWorkoutData>> =
        throw NotImplementedError()
    override suspend fun updateWorkoutExercise(
        workoutId: String,
        itemId: String,
        request: UpdateExerciseRequest
    ): Response<ApiResponse<ExerciseData>> = throw NotImplementedError()
    override suspend fun assignWorkout(workoutId: String, request: AssignWorkoutRequest): Response<ApiResponse<SingleWorkoutData>> =
        throw NotImplementedError()
    override suspend fun deleteWorkout(workoutId: String): Response<ApiResponse<JsonElement>> =
        throw NotImplementedError()
    override suspend fun createWorkout(request: CreateWorkoutRequest): Response<ApiResponse<SingleWorkoutData>> =
        throw NotImplementedError()
    override suspend fun getStudents(status: String): Response<ApiResponse<StudentsData>> =
        throw NotImplementedError()
    override suspend fun getInvites(): Response<ApiResponse<InvitesData>> =
        throw NotImplementedError()
    override suspend fun createInvite(request: CreateInviteRequest): Response<ApiResponse<InviteData>> =
        throw NotImplementedError()
    override suspend fun redeemInvite(request: RedeemInviteRequest): Response<ApiResponse<RedeemInviteData>> =
        throw NotImplementedError()
    override suspend fun getExercises(query: String?): Response<ApiResponse<ExercisesData>> =
        throw NotImplementedError()
    override suspend fun getProgress(studentId: String, weeks: Int): Response<ApiResponse<ProgressData>> =
        throw NotImplementedError()
    override suspend fun getSessions(limit: Int, includeSets: Boolean, offset: Int): Response<ApiResponse<SessionsData>> =
        pageHandler?.invoke(offset) ?: sessionsHandler()
    override suspend fun previewImport(request: PreviewImportRequest): Response<ApiResponse<ImportPreviewDto>> =
        throw NotImplementedError()
    override suspend fun importWorkouts(request: ImportRequestDto): Response<ApiResponse<ImportResultDto>> =
        throw NotImplementedError()
    override suspend fun undoImport(importId: String): Response<ApiResponse<JsonElement>> =
        throw NotImplementedError()
    override suspend fun syncSessions(request: SyncSessionsRequest): Response<ApiResponse<SyncSessionsData>> =
        syncHandler(request)
}

private class FakeWorkoutDao : WorkoutDao {
    private val workouts = MutableStateFlow<List<CachedWorkoutEntity>>(emptyList())
    private val exercises = MutableStateFlow<List<CachedWorkoutExerciseEntity>>(emptyList())

    override fun observeWorkouts(): Flow<List<CachedWorkoutEntity>> = workouts
    override suspend fun getWorkouts(): List<CachedWorkoutEntity> = workouts.value
    override suspend fun getWorkoutById(workoutId: String) = workouts.value.find { it.id == workoutId }
    override fun observeExercises(workoutId: String): Flow<List<CachedWorkoutExerciseEntity>> =
        exercises.map { list -> list.filter { it.workoutId == workoutId } }
    override suspend fun getExercisesForWorkout(workoutId: String) =
        exercises.value.filter { it.workoutId == workoutId }
    private val names = MutableStateFlow<List<CachedExerciseEntity>>(emptyList())
    override fun observeExerciseNames(): Flow<List<CachedExerciseEntity>> = names
    override suspend fun upsertExerciseNames(exercises: List<CachedExerciseEntity>) {
        names.value = (exercises + names.value).distinctBy { it.id }
    }
    override suspend fun clearExerciseNames() {
        names.value = emptyList()
    }
    override suspend fun insertWorkouts(workouts: List<CachedWorkoutEntity>) {
        this.workouts.value = workouts
    }
    override suspend fun insertExercises(exercises: List<CachedWorkoutExerciseEntity>) {
        this.exercises.value = exercises
    }
    override suspend fun clearWorkouts() {
        workouts.value = emptyList()
    }
    override suspend fun clearExercises() {
        exercises.value = emptyList()
    }
}

private class FakeSessionDao : SessionDao {
    private val sessions = MutableStateFlow<List<LocalSessionEntity>>(emptyList())
    private val sets = MutableStateFlow<List<LocalSetEntity>>(emptyList())

    override fun observeActiveSession(): Flow<LocalSessionEntity?> =
        sessions.map { list -> list.firstOrNull { it.syncStatus == SyncStatus.IN_PROGRESS } }
    override suspend fun getActiveSession(): LocalSessionEntity? =
        sessions.value.firstOrNull { it.syncStatus == SyncStatus.IN_PROGRESS }
    override suspend fun getSessionById(sessionId: String): LocalSessionEntity? =
        sessions.value.find { it.id == sessionId }
    override suspend fun getPendingSessions(): List<LocalSessionEntity> =
        sessions.value.filter { it.syncStatus == SyncStatus.PENDING }
    override fun observePendingCount(): Flow<Int> =
        sessions.map { list -> list.count { it.syncStatus == SyncStatus.PENDING } }
    override fun observeCompletedCountSince(sinceIso: String): Flow<Int> =
        sessions.map { list ->
            list.count { it.syncStatus != SyncStatus.IN_PROGRESS && it.startedAt >= sinceIso }
        }
    override suspend fun upsertSession(session: LocalSessionEntity) {
        sessions.value = sessions.value.filterNot { it.id == session.id } + session
    }
    override suspend fun updateSyncStatus(ids: List<String>, status: String) {
        sessions.value = sessions.value.map {
            if (it.id in ids) it.copy(syncStatus = status) else it
        }
    }
    override fun observeSetsForSession(sessionId: String): Flow<List<LocalSetEntity>> =
        sets.map { list -> list.filter { it.sessionId == sessionId } }
    override suspend fun getSetsForSession(sessionId: String): List<LocalSetEntity> =
        sets.value.filter { it.sessionId == sessionId }
    override fun observeCompletedSessions(): Flow<List<LocalSessionEntity>> =
        sessions.map { list ->
            list.filter { it.syncStatus != SyncStatus.IN_PROGRESS }
                .sortedByDescending { it.startedAt }
        }
    override fun observeCompletedSets(): Flow<List<LocalSetEntity>> =
        sets.map { list ->
            val completedIds = sessions.value
                .filter { it.syncStatus != SyncStatus.IN_PROGRESS }
                .map { it.id }
                .toSet()
            list.filter { it.sessionId in completedIds }
        }
    override suspend fun upsertSet(set: LocalSetEntity) {
        sets.value = sets.value.filterNot { it.id == set.id } + set
    }
    override suspend fun deleteUnsyncedSession(id: String) {
        val removed = sessions.value.filter { it.id == id && it.syncStatus != SyncStatus.SYNCED }
        sessions.value = sessions.value - removed.toSet()
        sets.value = sets.value.filterNot { set -> removed.any { it.id == set.sessionId } }
    }
    override suspend fun clearAllSessions() {
        sessions.value = emptyList()
        sets.value = emptyList()
    }
}
