package com.felixbrucker.simklcalendar.extensions

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.transformLatest
import kotlin.time.Duration

fun <T> Flow<T>.onFirst(action: suspend (T) -> Unit): Flow<T> = flow {
    var isFirst = true
    collect { value ->
        if (isFirst) {
            isFirst = false
            action(value)
        }
        emit(value)
    }
}

/**
 * Emits the value from the flow and then periodically re-emits it at the given [interval]
 * while [predicate] holds true.
 */
@OptIn(ExperimentalCoroutinesApi::class)
fun <T> Flow<T>.pollWhile(
    interval: Duration,
    predicate: (T) -> Boolean
): Flow<T> = transformLatest { value ->
    emit(value)
    while (predicate(value)) {
        delay(interval)
        emit(value)
    }
}
