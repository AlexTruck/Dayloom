package com.alextruck.dayloom.data.repository

import com.alextruck.dayloom.data.local.dao.EchoInteractionDao
import com.alextruck.dayloom.data.local.dao.ThreadDao
import com.alextruck.dayloom.data.local.dao.WeaveDao
import com.alextruck.dayloom.data.local.entity.EchoInteractionEntity
import com.alextruck.dayloom.domain.model.Thread
import com.alextruck.dayloom.domain.model.Weave
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class DayloomRepository(
    private val threadDao: ThreadDao,
    private val weaveDao: WeaveDao,
    private val echoInteractionDao: EchoInteractionDao,
    private val clock: () -> Long = System::currentTimeMillis
) {
    fun getThreadsForDate(dateString: String): Flow<List<Thread>> =
        threadDao.getThreadsForDate(dateString).map { entities -> entities.map { it.toDomain() } }

    suspend fun getThreadsForDateOnce(dateString: String): List<Thread> =
        threadDao.getThreadsForDateSync(dateString).map { it.toDomain() }

    suspend fun getThreadById(id: Long): Thread? = threadDao.getThreadById(id)?.toDomain()

    suspend fun insertThread(thread: Thread): Long = threadDao.insertThread(thread.toEntity())

    fun getAllThreads(): Flow<List<Thread>> =
        threadDao.getAllThreads().map { entities -> entities.map { it.toDomain() } }

    /** Returns a random thread written roughly 30 days ago (±2 days), if any. */
    suspend fun getEchoThread(): Thread? {
        val target = clock() - ECHO_AGE_MILLIS
        val min = target - ECHO_WINDOW_MILLIS
        val max = target + ECHO_WINDOW_MILLIS
        return threadDao.getRandomEchoThread(max, min)?.toDomain()
    }

    suspend fun saveEchoReflection(threadId: Long, reflection: String) {
        echoInteractionDao.insertInteraction(
            EchoInteractionEntity(
                originalThreadId = threadId,
                reflectionContent = reflection,
                interactedAt = clock()
            )
        )
    }

    suspend fun getWeaveForDate(dateString: String): Weave? =
        weaveDao.getWeaveForDate(dateString)?.toDomain()

    fun getWeaveFlowForDate(dateString: String): Flow<Weave?> =
        weaveDao.getWeaveFlowForDate(dateString).map { it?.toDomain() }

    suspend fun saveWeave(weave: Weave) {
        weaveDao.insertWeave(weave.toEntity())
    }

    companion object {
        private const val DAY_MILLIS = 24L * 60 * 60 * 1000
        const val ECHO_AGE_MILLIS = 30L * DAY_MILLIS
        const val ECHO_WINDOW_MILLIS = 2L * DAY_MILLIS
    }
}
