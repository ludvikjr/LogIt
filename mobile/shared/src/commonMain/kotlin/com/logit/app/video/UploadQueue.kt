package com.logit.app.video

import com.logit.app.core.network.ApiResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class UploadStatus { PREPARING, UPLOADING, UPLOADED, FAILED }

/** The upload of one video as the feedback sheet shows it (Figma 395:15900). */
data class UploadState(
    val id: String,
    val setNumber: Int,
    val durationSeconds: Int,
    val status: UploadStatus,
    val progress: Float = 0f,
    val thumbnail: ByteArray? = null,
    /** The video exists on the server, so the saved log may list it (research R3, R4). */
    val created: Boolean = false,
) {
    override fun equals(other: Any?) = other is UploadState && other.id == id && other.status == status &&
        other.progress == progress && other.created == created && other.setNumber == setNumber && (other.thumbnail != null) == (thumbnail != null)

    override fun hashCode() = id.hashCode()
}

/**
 * Reduces, creates and uploads videos in the background of the session (010 research R2 – R4). A
 * failure only marks the video failed; the workout, the comment and the actual RPE never depend on
 * it (constitution IV). Uploads continue after the workout is saved.
 */
class UploadQueue(private val api: VideoApi, private val reducer: VideoReducer, private val scope: CoroutineScope) {
    private val _states = MutableStateFlow<Map<String, UploadState>>(emptyMap())
    val states: StateFlow<Map<String, UploadState>> = _states.asStateFlow()

    private val sources = mutableMapOf<String, String>()
    private val locals = mutableMapOf<String, LocalVideo>()
    private val jobs = mutableMapOf<String, Job>()

    fun add(id: String, source: String, setNumber: Int, durationSeconds: Int) {
        sources[id] = source
        _states.update { it + (id to UploadState(id, setNumber, durationSeconds, UploadStatus.PREPARING)) }
        start(id)
    }

    /** A video of a workout restored after a restart: uploaded, or failed and waiting for a retry (research R4). */
    fun restore(id: String, source: String, setNumber: Int, durationSeconds: Int, created: Boolean, uploaded: Boolean) {
        if (id in _states.value) return
        if (source.isNotEmpty()) sources[id] = source
        val status = if (uploaded) UploadStatus.UPLOADED else UploadStatus.FAILED
        _states.update { it + (id to UploadState(id, setNumber, durationSeconds, status, if (uploaded) 1f else 0f, created = created)) }
    }

    fun retry(id: String) {
        if (_states.value[id]?.status == UploadStatus.FAILED && (id in locals || id in sources)) start(id)
    }

    /** Removes a video from the workout and from the server (5a, FR-019). */
    fun remove(id: String) {
        jobs.remove(id)?.cancel()
        val state = _states.value[id]
        _states.update { it - id }
        sources.remove(id)
        locals.remove(id)
        if (state?.created == true) scope.launch { api.delete(id) }
    }

    fun created(id: String) = _states.value[id]?.created == true

    private fun start(id: String) {
        jobs[id]?.cancel()
        jobs[id] = scope.launch {
            set(id) { it.copy(status = UploadStatus.PREPARING, progress = 0f) }
            val local = locals[id] ?: runCatching { reducer.reduce(sources.getValue(id)) }.getOrNull()?.also { locals[id] = it }
            if (local == null) return@launch set(id) { it.copy(status = UploadStatus.FAILED) }
            set(id) { it.copy(thumbnail = local.thumbnail) }
            val state = _states.value[id] ?: return@launch
            if (!state.created) {
                if (api.create(id, state.setNumber, local.durationSeconds) !is ApiResult.Success) return@launch set(id) { it.copy(status = UploadStatus.FAILED) }
                set(id) { it.copy(created = true) }
            }
            set(id) { it.copy(status = UploadStatus.UPLOADING) }
            val result = api.upload(id, local) { p -> set(id) { it.copy(progress = p) } }
            set(id) { it.copy(status = if (result is ApiResult.Success) UploadStatus.UPLOADED else UploadStatus.FAILED, progress = if (result is ApiResult.Success) 1f else it.progress) }
        }
    }

    private fun set(id: String, change: (UploadState) -> UploadState) =
        _states.update { map -> map[id]?.let { map + (id to change(it)) } ?: map }
}
