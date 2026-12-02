package com.felixbrucker.simklcalendar.extensions

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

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
