package com.logit.backend.export.domain

import com.logit.backend.auth.persistence.UserAccount
import com.logit.backend.block.domain.BlockCalendar
import com.logit.backend.block.domain.BlockStatus
import com.logit.backend.block.domain.CoachClientAccess
import com.logit.backend.block.persistence.ExerciseRepository
import com.logit.backend.block.persistence.TrainingBlock
import com.logit.backend.block.persistence.TrainingBlockRepository
import com.logit.backend.block.persistence.WorkoutRepository
import com.logit.backend.common.api.ApiException
import com.logit.backend.common.api.ProblemCode
import com.logit.backend.common.config.LogItProperties
import com.logit.backend.export.api.CurrentBlockDto
import com.logit.backend.export.api.ExportSummaryDto
import com.logit.backend.feedback.persistence.ExerciseCommentRepository
import com.logit.backend.feedback.persistence.WorkoutFeedbackRepository
import com.logit.backend.invite.domain.InviteService
import com.logit.backend.log.persistence.WorkoutLog
import com.logit.backend.log.persistence.WorkoutLogExerciseRepository
import com.logit.backend.log.persistence.WorkoutLogRepository
import com.logit.backend.video.persistence.ExerciseVideoRepository
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

/**
 * Exports the results of one client or of all active clients (011 FR-001 – FR-015, research R1 –
 * R7, R10). Reads only; the file is built in memory and never stored. Logs carry no names,
 * comments or check-in answers.
 */
@Service
class ExportService(
    private val access: CoachClientAccess,
    private val invites: InviteService,
    private val blocks: TrainingBlockRepository,
    private val workouts: WorkoutRepository,
    private val exercises: ExerciseRepository,
    private val logs: WorkoutLogRepository,
    private val logExercises: WorkoutLogExerciseRepository,
    private val comments: ExerciseCommentRepository,
    private val feedback: WorkoutFeedbackRepository,
    private val videos: ExerciseVideoRepository,
    private val calendar: BlockCalendar,
    private val properties: LogItProperties,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    /** Header of the export sheet (data-model.md `ExportSummary`, research R5). */
    @Transactional(readOnly = true)
    fun summary(coach: UserAccount, clientId: UUID?): ExportSummaryDto {
        val clients = clients(coach, clientId)
        val ids = clients.map { it.id }
        val today = calendar.today()
        val started = blocks.findByClientIdInOrderByStartDate(ids).filter { it.startDate <= today }
        val current = started.filter { calendar.status(it, today) == BlockStatus.CURRENT }
        val single = clientId != null
        return ExportSummaryDto(
            clientCount = clients.size,
            clientName = if (single) clients.single().displayName() else null,
            blockCount = started.size,
            workoutsLogged = logs.findByClientIdIn(ids).size,
            hasCurrentBlock = current.isNotEmpty(),
            currentBlock = if (single) current.firstOrNull()?.let { CurrentBlockDto(it.name, it.startDate, it.endDate) } else null,
            firstBlockStart = started.minOfOrNull { it.startDate },
        )
    }

    /** Builds the file (FR-007 – FR-009, FR-012); `422 NOTHING_TO_EXPORT` without a performed set (FR-013). */
    @Transactional(readOnly = true)
    fun export(coach: UserAccount, request: ExportRequest): ExportFile {
        val clients = clients(coach, request.clientId)
        val today = calendar.today()
        val clientBlocks = blocks.findByClientIdInOrderByStartDate(clients.map { it.id })
        val currentBlocks = clientBlocks.filter { calendar.status(it, today) == BlockStatus.CURRENT }
        val periodLogs = logs.findByClientIdIn(clients.map { it.id }).filter { log ->
            when (request.period) {
                ExportPeriod.CURRENT_BLOCK -> currentBlocks.any { it.id == log.blockId }
                ExportPeriod.ALL_BLOCKS -> true
                ExportPeriod.RANGE -> log.logDate >= request.from!! && log.logDate <= request.to!!
            }
        }
        val records = records(clients, periodLogs, clientBlocks, request.content)
        if (records.isEmpty()) throw ApiException(HttpStatus.UNPROCESSABLE_CONTENT, ProblemCode.NOTHING_TO_EXPORT)

        val header = ExportRows.header(request.content)
        val baseUrl = properties.publicBaseUrl
        val bytes = when (request.format) {
            ExportFormat.CSV -> CsvWriter.write(Table("Sets", header, records.map { ExportRows.cells(it, request.content, baseUrl) }))
            ExportFormat.XLSX -> {
                val byClient = clients.mapNotNull { client -> records.filter { it.clientId == client.id }.takeIf { it.isNotEmpty() }?.let { client to it } }
                val names = SheetNames.unique(byClient.map { it.first.displayName() })
                XlsxWriter.write(byClient.mapIndexed { i, (_, rows) -> Table(names[i], header, rows.map { ExportRows.cells(it, request.content, baseUrl) }) })
            }
        }
        val single = request.clientId?.let { clients.single() }
        val currentOfSingle = single?.let { s -> currentBlocks.firstOrNull { it.clientId == s.id } }
        val periodName = when {
            request.period == ExportPeriod.CURRENT_BLOCK && currentOfSingle != null ->
                ExportFileNames.period(request.period, currentOfSingle.startDate, currentOfSingle.endDate)
            else -> ExportFileNames.period(request.period, request.from, request.to)
        }
        log.info(
            "Export by coach {}: format {}, period {}, clients {}, rows {}",
            coach.id, request.format, request.period, if (single == null) "all" else "one", records.size,
        )
        return ExportFile(ExportFileNames.name(single?.displayName(), periodName, request.format), request.format, bytes)
    }

    /** One active client of the coach (never the own training), or all of them in the client list order (research R6). */
    private fun clients(coach: UserAccount, clientId: UUID?): List<UserAccount> =
        if (clientId != null) {
            if (clientId == coach.id) throw ApiException(HttpStatus.NOT_FOUND, ProblemCode.NOT_FOUND)
            listOf(access.client(coach, clientId))
        } else {
            invites.clients(coach).active
        }

    private fun records(
        clients: List<UserAccount>,
        periodLogs: List<WorkoutLog>,
        clientBlocks: List<TrainingBlock>,
        content: Set<ExportContent>,
    ): List<ExportRecord> {
        if (periodLogs.isEmpty()) return emptyList()
        val logIds = periodLogs.map { it.id }
        val loggedExercises = logExercises.findByLogIdInOrderByPosition(logIds)
        val exerciseNames = exercises.findAllById(loggedExercises.flatMap { listOf(it.exerciseId, it.originalExerciseId) }.toSet())
            .associate { it.id to it.name }
        val workoutNames = workouts.findAllById(periodLogs.map { it.workoutId }.toSet()).associate { it.id to it.name }
        val blockNames = clientBlocks.associate { it.id to it.name }
        val coachComments = if (ExportContent.COMMENTS in content) comments.findByLogIdIn(logIds).associate { it.logExerciseId to it.text } else emptyMap()
        val workoutFeedback = if (ExportContent.COMMENTS in content) feedback.findByLogIdIn(logIds).associate { it.logId to it.text } else emptyMap()
        val setVideos = if (ExportContent.VIDEOS in content) {
            videos.findByLogExerciseIdIn(loggedExercises.map { it.id })
                .filter { it.available }
                .sortedBy { it.createdAt }
                .groupBy({ it.logExerciseId!! to it.setNumber }, { it.id })
        } else {
            emptyMap()
        }
        val exercisesByLog = loggedExercises.groupBy { it.logId }
        val clientOrder = clients.withIndex().associate { (i, c) -> c.id to i }
        val names = clients.associate { it.id to it.displayName() }

        return periodLogs
            .sortedWith(compareBy<WorkoutLog> { clientOrder[it.clientId] }.thenBy { it.logDate }.thenBy { it.startedAt })
            .flatMap { log ->
                exercisesByLog[log.id].orEmpty().sortedBy { it.position }.flatMap { e ->
                    e.loggedSets.sortedBy { it.number }.map { set ->
                        ExportRecord(
                            clientId = log.clientId,
                            clientName = names.getValue(log.clientId),
                            date = log.logDate,
                            block = blockNames[log.blockId].orEmpty(),
                            week = log.weekNumber,
                            workout = workoutNames[log.workoutId].orEmpty(),
                            loggedByCoach = log.loggedByCoach,
                            exercise = exerciseNames[e.exerciseId].orEmpty(),
                            plannedExercise = if (e.swapped) exerciseNames[e.originalExerciseId] else null,
                            setNumber = set.number,
                            plannedAmountMin = e.amountMin,
                            plannedAmountMax = e.amountMax,
                            plannedWeightKg = e.weightKg,
                            weightMode = e.weightMode,
                            amount = set.amount,
                            unit = e.unit,
                            weightKg = set.weightKg,
                            plannedRpeMin = e.rpeMin,
                            plannedRpeMax = e.rpeMax,
                            actualRpe = e.actualRpe,
                            exerciseComment = e.feedbackComment,
                            coachComment = coachComments[e.id],
                            workoutFeedback = workoutFeedback[log.id],
                            sleepHours = log.sleepHours,
                            pain = log.pain,
                            otherFactors = log.otherFactors,
                            videoIds = setVideos[e.id to set.number].orEmpty(),
                        )
                    }
                }
            }
    }

    private fun UserAccount.displayName() = "$firstName $lastName".trim()
}
