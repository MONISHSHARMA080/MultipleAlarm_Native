package com.coolApps.MultipleAlarmClock

import android.app.Application
import android.content.Context
import androidx.test.runner.AndroidJUnitRunner
import com.coolApps.MultipleAlarmClock.di.TestAlarmApp

class CustomTestRunner : AndroidJUnitRunner() {
	override fun newApplication(cl: ClassLoader?, name: String?, context: Context?): Application {
		return super.newApplication(cl, TestAlarmApp::class.java.name, context)
	}
}
