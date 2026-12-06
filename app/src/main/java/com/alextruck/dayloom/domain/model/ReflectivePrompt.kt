package com.alextruck.dayloom.domain.model

import androidx.annotation.StringRes
import com.alextruck.dayloom.R
import kotlin.random.Random

/** Reflective prompts; the localized text lives in strings.xml. */
enum class ReflectivePrompt(@StringRes val textRes: Int) {
    MORNING_ENERGY(R.string.prompt_morning_energy),
    MOMENT_PAUSE(R.string.prompt_moment_pause),
    SMALL_DETAIL(R.string.prompt_small_detail),
    HEART_FEELING(R.string.prompt_heart_feeling);

    companion object {
        fun random(random: Random = Random.Default): ReflectivePrompt = entries.random(random)

        fun fromKey(key: String?): ReflectivePrompt? = entries.firstOrNull { it.name == key }
    }
}
