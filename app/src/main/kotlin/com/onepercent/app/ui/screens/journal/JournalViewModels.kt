package com.onepercent.app.ui.screens.journal

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.onepercent.app.data.core.TimeProvider
import com.onepercent.app.data.core.friendlyMessage
import com.onepercent.app.data.prefs.SettingsStore
import com.onepercent.app.data.repo.GrowthRepository
import com.onepercent.app.data.repo.JournalDraft
import com.onepercent.app.data.repo.JournalRepository
import com.onepercent.app.ui.common.UiState
import com.onepercent.app.ui.common.asUiState
import com.onepercent.app.ui.navigation.JournalDetailRoute
import com.onepercent.app.ui.navigation.JournalEditRoute
import com.onepercent.domain.model.JournalAttachment
import com.onepercent.domain.model.JournalEntry
import com.onepercent.domain.model.MediaKind
import com.onepercent.domain.logic.JournalMediaRules
import com.onepercent.app.data.media.JournalMediaRepository
import com.onepercent.app.data.media.PendingMedia
import com.onepercent.app.data.media.VoicePlayer
import com.onepercent.app.data.media.VoiceRecorder
import android.content.Context
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import java.io.File
import com.onepercent.domain.model.Mood
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
@HiltViewModel
class JournalListViewModel @Inject constructor(private val repo: JournalRepository, media: JournalMediaRepository, private val time: TimeProvider) : ViewModel() {
    /** date -> (photos, voice notes) for the little badges on each card. */
    val mediaCounts: StateFlow<Map<LocalDate, Pair<Int, Int>>> = media.counts.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val query = MutableStateFlow("")
    val month = MutableStateFlow(YearMonth.from(time.today()))
    val today: LocalDate get() = time.today()

    val entries: StateFlow<UiState<List<JournalEntry>>> = query.debounce(200).flatMapLatest { q -> if (q.isBlank()) repo.entries else repo.search(q) }
        .asUiState().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState.Loading)

    val all: StateFlow<List<JournalEntry>> = repo.entries.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun shiftMonth(by: Long) = month.update { it.plusMonths(by) }
}

data class JournalEditState(
    val date: LocalDate,
    /** Saved photos / voice notes for this day, minus any the user removed in this edit. */
    val media: List<JournalAttachment> = emptyList(),
    /** Added in this edit, saved with the entry. */
    val pending: List<PendingMedia> = emptyList(),
    val removed: Set<String> = emptySet(),
    val recording: Boolean = false,
    val recordMs: Long = 0,
    val importing: Boolean = false,
    val playing: String? = null,
    val mood: Mood? = null,
    val accomplished: String = "",
    val learned: String = "",
    val improve: String = "",
    val gratitude: String = "",
    val notes: String = "",
    val loading: Boolean = true,
    val saving: Boolean = false,
    val error: String? = null,
    val existing: Boolean = false,
) {
    val photos: Int get() = media.count { it.kind == MediaKind.PHOTO && it.id !in removed } + pending.count { it.kind == MediaKind.PHOTO }
    val voices: Int get() = media.count { it.kind == MediaKind.VOICE && it.id !in removed } + pending.count { it.kind == MediaKind.VOICE }
    val hasMedia: Boolean get() = photos + voices > 0
}

@HiltViewModel
class JournalEditViewModel @Inject constructor(
    handle: SavedStateHandle,
    private val repo: JournalRepository,
    private val media: JournalMediaRepository,
    private val time: TimeProvider,
    @ApplicationContext context: Context,
) : ViewModel() {
    private val date = handle.toRoute<JournalEditRoute>().date?.let(LocalDate::parse) ?: time.today()
    private val _state = MutableStateFlow(JournalEditState(date))
    val state: StateFlow<JournalEditState> = _state
    private val recorder = VoiceRecorder(context)
    private val player = VoicePlayer()
    private var saved = false

    init {
        viewModelScope.launch {
            val e = repo.forDate(date)
            val m = media.forDate(date).first()
            _state.value = if (e == null) JournalEditState(date, media = m, loading = false)
            else JournalEditState(date, m, mood = e.mood, accomplished = e.accomplished, learned = e.learned, improve = e.improve, gratitude = e.gratitude, notes = e.notes, loading = false, existing = true)
            media.sweepOrphans()
        }
    }

    fun file(name: String) = media.file(name)

    fun update(t: (JournalEditState) -> JournalEditState) = _state.update { t(it).copy(error = null) }

    private fun fail(msg: String) = _state.update { it.copy(error = msg, importing = false) }

    fun addPhoto(uri: Uri) = import { media.importPhoto(uri) }
    fun addPhoto(file: File) = import { media.importPhoto(file).also { file.delete() } }

    private fun import(block: suspend () -> PendingMedia) {
        if (!JournalMediaRules.canAdd(_state.value.photos, _state.value.voices, addingVoice = false)) { fail("Up to ${JournalMediaRules.MAX_PHOTOS} photos per entry."); return }
        _state.update { it.copy(importing = true, error = null) }
        viewModelScope.launch {
            runCatching { block() }
                .onSuccess { p -> _state.update { it.copy(pending = it.pending + p, importing = false) } }
                .onFailure { e -> fail(e.message ?: "Couldn't add that photo.") }
        }
    }

    fun startRecording() {
        if (!JournalMediaRules.canAdd(_state.value.photos, _state.value.voices, addingVoice = true)) { fail("Up to ${JournalMediaRules.MAX_VOICE_NOTES} voice notes per entry."); return }
        player.stop()
        runCatching { recorder.start(media.newVoiceFile()) { viewModelScope.launch { stopRecording() } } }
            .onFailure { fail("Couldn't start recording. Check that the microphone isn't in use."); return }
        _state.update { it.copy(recording = true, recordMs = 0, playing = null, error = null) }
        viewModelScope.launch {
            while (recorder.isRecording) { _state.update { it.copy(recordMs = recorder.elapsedMs()) }; delay(200) }
        }
    }

    fun stopRecording() {
        val r = recorder.stop()
        _state.update { s -> s.copy(recording = false, pending = if (r != null) s.pending + PendingMedia(r.first.name, MediaKind.VOICE, r.second) else s.pending) }
    }

    fun removeSaved(id: String) = _state.update { it.copy(removed = it.removed + id) }

    fun removePending(p: PendingMedia) {
        if (_state.value.playing == p.fileName) stopPlayback()
        _state.update { it.copy(pending = it.pending - p) }
        viewModelScope.launch { media.discard(listOf(p)) }
    }

    /** [key] is the attachment id or pending file name. */
    fun togglePlay(key: String, fileName: String) {
        if (_state.value.playing == key) { stopPlayback(); return }
        player.play(key, media.file(fileName)) { _state.update { it.copy(playing = null) } }
        _state.update { it.copy(playing = player.playingId) }
    }

    private fun stopPlayback() { player.stop(); _state.update { it.copy(playing = null) } }

    fun save(onDone: () -> Unit) {
        if (_state.value.recording) stopRecording()
        val s = _state.value
        val draft = JournalDraft(s.mood, s.accomplished, s.learned, s.improve, s.gratitude, s.notes)
        if (draft.isEmpty && !s.hasMedia) { _state.update { it.copy(error = "Pick a mood, write a few words or add a photo or voice note first.") }; return }
        _state.update { it.copy(saving = true) }
        player.stop()
        viewModelScope.launch {
            runCatching {
                repo.save(s.date, draft)
                media.commit(s.date, s.pending, s.removed)
            }
                .onSuccess { saved = true; onDone() }
                .onFailure { e -> _state.update { it.copy(saving = false, error = e.friendlyMessage()) } }
        }
    }

    override fun onCleared() {
        recorder.stopQuietly()
        player.stop()
        // Closed without saving: throw away files added in this edit.
        if (!saved) {
            val pending = _state.value.pending
            if (pending.isNotEmpty()) CoroutineScope(Dispatchers.IO).launch { media.discard(pending) }
        }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class JournalDetailViewModel @Inject constructor(handle: SavedStateHandle, private val repo: JournalRepository, private val media: JournalMediaRepository) : ViewModel() {
    private val id = handle.toRoute<JournalDetailRoute>().entryId
    val state: StateFlow<UiState<JournalEntry?>> = repo.entry(id).asUiState().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState.Loading)
    val attachments: StateFlow<List<JournalAttachment>> = repo.entry(id).flatMapLatest { e -> if (e == null) flowOf(emptyList()) else media.forDate(e.date) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    private val player = VoicePlayer()
    val playing = MutableStateFlow<String?>(null)

    fun file(name: String) = media.file(name)

    fun togglePlay(a: JournalAttachment) {
        if (playing.value == a.id) { player.stop(); playing.value = null; return }
        player.play(a.id, media.file(a.fileName)) { playing.value = null }
        playing.value = player.playingId
    }

    fun delete(onDone: () -> Unit) = viewModelScope.launch { player.stop(); repo.delete(id); onDone() }

    override fun onCleared() = player.stop()
}
data class MoodData(
    val last30: List<Pair<LocalDate, Mood?>>,
    val counts: Map<Mood, Int>,
    val average: Double?,
    /** Average habit completion on days with each mood (premium insight). */
    val completionByMood: Map<Mood, Int>,
    val isPremium: Boolean,
    val today: LocalDate,
)

@HiltViewModel
class MoodViewModel @Inject constructor(journal: JournalRepository, growth: GrowthRepository, settings: SettingsStore, private val time: TimeProvider) : ViewModel() {
    val state: StateFlow<UiState<MoodData>> = combine(journal.entries, growth.snapshot, settings.settings) { entries, s, prefs ->
        val today = time.today()
        val byDate = entries.associateBy { it.date }
        val last30 = (29 downTo 0).map { today.minusDays(it.toLong()) }.map { it to byDate[it]?.mood }
        val moods = entries.mapNotNull { it.mood }
        val completion = entries.filter { it.mood != null }.groupBy { it.mood!! }.mapValues { (_, list) ->
            val days = list.map { s.calc.day(it.date) }.filter { it.total > 0 }
            if (days.isEmpty()) -1 else days.sumOf { it.percent } / days.size
        }.filterValues { it >= 0 }
        MoodData(last30, moods.groupingBy { it }.eachCount(), moods.takeIf { it.isNotEmpty() }?.map { it.score }?.average(), completion, prefs.isPremium(time.now()), today)
    }.asUiState().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState.Loading)
}
