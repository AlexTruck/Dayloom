package com.alextruck.dayloom.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.alextruck.dayloom.R
import com.alextruck.dayloom.data.repository.DayloomRepository
import com.alextruck.dayloom.domain.WeaveGenerator
import com.alextruck.dayloom.domain.model.ReflectivePrompt
import com.alextruck.dayloom.domain.model.Thread
import com.alextruck.dayloom.domain.model.ThreadType
import com.alextruck.dayloom.domain.model.Weave
import com.alextruck.dayloom.ui.appContainer
import com.alextruck.dayloom.util.DateUtils
import com.alextruck.dayloom.util.StringProvider
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HomeViewModel(
    private val repository: DayloomRepository,
    private val strings: StringProvider,
    private val clock: () -> Long = System::currentTimeMillis
) : ViewModel() {

    private val currentDateString: String
        get() = DateUtils.toStorageString(clock())

    val todayThreads: StateFlow<List<Thread>> = repository.getThreadsForDate(currentDateString)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todayWeave: StateFlow<Weave?> = repository.getWeaveFlowForDate(currentDateString)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val echoThread: StateFlow<Thread?> = flow { emit(repository.getEchoThread()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    /** Chosen once per ViewModel so the prompt doesn't change on every recomposition. */
    val currentPrompt: ReflectivePrompt = ReflectivePrompt.random()

    fun addThread(type: ThreadType, content: String, prompt: String, note: String? = null) {
        viewModelScope.launch {
            val date = currentDateString
            repository.insertThread(
                Thread(
                    timestamp = clock(),
                    dateString = date,
                    type = type,
                    content = content,
                    promptQuestion = prompt,
                    note = note
                )
            )
            generateWeaveIfReady(date)
        }
    }

    private suspend fun generateWeaveIfReady(date: String) {
        if (repository.getWeaveForDate(date) != null) return
        val weave = WeaveGenerator.generate(
            dateString = date,
            threads = repository.getThreadsForDateOnce(date),
            summaryWithWords = { words -> strings.get(R.string.weave_summary_words, words) },
            quietSummary = strings.get(R.string.weave_summary_quiet),
            createdAt = clock()
        ) ?: return
        repository.saveWeave(weave)
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = appContainer()
                HomeViewModel(container.repository, container.stringProvider)
            }
        }
    }
}
