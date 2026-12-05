package com.coolApps.MultipleAlarmClock.data.mission

import android.content.Context
import com.coolApps.MultipleAlarmClock.R
import com.coolApps.MultipleAlarmClock.di.ApplicationContext
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class AndroidTypingPhraseProvider(
	@ApplicationContext private val context: Context,
) : TypingPhraseProvider {
	override fun phrases(): List<String> =
		context.resources.getStringArray(R.array.mission_typing_phrases).toList()
}
