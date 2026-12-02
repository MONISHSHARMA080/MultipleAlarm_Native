package com.coolApps.MultipleAlarmClock.util

import com.coolApps.MultipleAlarmClock.domain.model.AlarmControllerError
import com.coolApps.MultipleAlarmClock.domain.model.toDebugString
import kotlinx.coroutines.CancellationException

sealed class Result<out SuccessType, out ErrorType : AlarmControllerError> {

	data class Success<out T>(val value: T) : Result<T, Nothing>()
	data class Failure<out E : AlarmControllerError>(val errorClass: E) : Result<Nothing, E>()

	fun isOk(): Boolean = this is Success
	fun isErr(): Boolean = this is Failure

	override fun toString(): String = when (this) {
		is Failure -> "Result_Failure: errorClass:${errorClass.toDebugString()}"
		is Success -> "Result_Success: value:${value.toString()}"
	}

	inline fun <R> map(transform: (SuccessType) -> R): Result<R, ErrorType> = when (this) {
		is Success -> Success(transform(value))
		is Failure -> Failure(errorClass)
	}

	inline fun <R> fold(
		onSuccess: (SuccessType) -> R,
		onError: (ErrorType) -> R,
	): R = when (this) {
		is Success -> onSuccess(value)
		is Failure -> onError(errorClass)
	}

	companion object {
		inline fun <SuccessType, ErrorType : AlarmControllerError> runCatching(
			makeError: (Throwable) -> ErrorType,
			codeBlock: () -> SuccessType,
		): Result<SuccessType, ErrorType> {
			return try {
				Success(codeBlock())
			} catch (e: CancellationException) {
				throw e
			} catch (e: Exception) {
				Failure(makeError(e))
			}
		}

		inline fun <SuccessType, ErrorType : AlarmControllerError> runCatching(
			defaultError: ErrorType,
			codeBlock: () -> SuccessType,
		): Result<SuccessType, ErrorType> {
			return try {
				Success(codeBlock())
			} catch (e: CancellationException) {
				throw e
			} catch (e: Exception) {
				Failure(defaultError)
			}
		}
	}
}
