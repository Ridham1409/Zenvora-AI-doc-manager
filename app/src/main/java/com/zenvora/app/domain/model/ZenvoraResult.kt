package com.zenvora.app.domain.model

sealed interface ZenvoraResult<out T> {
    data class Success<out T>(val data: T) : ZenvoraResult<T>
    data class Error(val error: ZenvoraError) : ZenvoraResult<Nothing>

    val isSuccess: Boolean get() = this is Success
    val isError: Boolean get() = this is Error

    fun getOrNull(): T? = when (this) {
        is Success -> data
        is Error -> null
    }

    fun errorOrNull(): ZenvoraError? = when (this) {
        is Success -> null
        is Error -> error
    }
}
