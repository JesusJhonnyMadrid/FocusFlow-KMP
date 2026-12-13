package com.app.data.local

import com.app.domain.repository.IdGenerator
import kotlinx.datetime.Clock
import kotlin.random.Random

class RandomIdGenerator : IdGenerator {
    override fun nextId(): String {
        val timePart = Clock.System.now().toEpochMilliseconds().toString(16)
        val randomPart = Random.nextLong().toULong().toString(16).padStart(16, '0').take(12)
        return "$timePart-$randomPart"
    }
}
