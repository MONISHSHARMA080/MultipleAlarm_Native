package com.coolApps.MultipleAlarmClock.di

import android.content.Context
import androidx.work.ListenableWorker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.MapKey
import dev.zacsweers.metro.SingleIn
import kotlin.reflect.KClass

@MapKey
@Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION)
annotation class WorkerKey(val value: KClass<out ListenableWorker>)

interface AssistedWorkerFactory {
	fun create(appContext: Context, workerParams: WorkerParameters): ListenableWorker
}

@Inject
@SingleIn(AppScope::class)
class MetroWorkerFactory(
	private val workerFactories: Map<KClass<out ListenableWorker>, () -> AssistedWorkerFactory>,
) : WorkerFactory() {

	override fun createWorker(
		appContext: Context,
		workerClassName: String,
		workerParameters: WorkerParameters,
	): ListenableWorker? {
		val workerClass = runCatching {
			Class.forName(workerClassName).asSubclass(ListenableWorker::class.java).kotlin
		}.getOrNull() ?: return null
		return workerFactories[workerClass]?.invoke()?.create(appContext, workerParameters)
	}
}
