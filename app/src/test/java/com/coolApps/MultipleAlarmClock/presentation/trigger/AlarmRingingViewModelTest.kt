package com.coolApps.MultipleAlarmClock.presentation.trigger

import com.coolApps.MultipleAlarmClock.data.local.AlarmData
import com.coolApps.MultipleAlarmClock.data.mission.TypingPhraseProvider
import com.coolApps.MultipleAlarmClock.data.sensor.ShakeSensorSource
import com.coolApps.MultipleAlarmClock.domain.mission.AccelSample
import com.coolApps.MultipleAlarmClock.domain.mission.DEFAULT_MATH_PROBLEMS
import com.coolApps.MultipleAlarmClock.domain.mission.DEFAULT_SHAKES
import com.coolApps.MultipleAlarmClock.domain.mission.MissionType
import com.coolApps.MultipleAlarmClock.domain.mission.ShakeDetector
import com.coolApps.MultipleAlarmClock.domain.mission.generateMathProblems
import com.coolApps.MultipleAlarmClock.domain.mission.isTypingMatch
import com.coolApps.MultipleAlarmClock.domain.repository.AlarmRepository
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.random.Random

@OptIn(ExperimentalCoroutinesApi::class)
class AlarmRingingViewModelTest {

	private val testDispatcher = StandardTestDispatcher()

	@Before
	fun setUp() {
		Dispatchers.setMain(testDispatcher)
	}

	@After
	fun tearDown() {
		Dispatchers.resetMain()
	}

	private fun sampleAlarm(
		id: Int = 7,
		mission: MissionType? = null,
		message: String = "Wake up",
		ringDurationInMin: Long = 2,
	) = AlarmData(
		id = id,
		startTime = 1_700_000_000_000L,
		endTime = 1_700_003_600_000L,
		message = message,
		frequencyInMin = 5,
		sound = null,
		isReadyToUse = true,
		ringDurationInMin = ringDurationInMin,
		mission = mission,
	)

	private fun solveExpression(expression: String): Int {
		val parts = expression.split(" ")
		val a = parts[0].toInt()
		val b = parts[2].toInt()
		return when (parts[1]) {
			"+" -> a + b
			"-" -> a - b
			"×" -> a * b
			else -> error("Unexpected operator ${parts[1]}")
		}
	}

	@Test
	fun shakeDetector_respectsThresholdAndDebounce() {
		val detector = ShakeDetector()
		assertThat(detector.onSample(AccelSample(0f, 9.8f, 0f, 1000L))).isFalse()
		assertThat(detector.onSample(AccelSample(25f, 0f, 0f, 1000L))).isTrue()
		assertThat(detector.onSample(AccelSample(25f, 0f, 0f, 1200L))).isFalse()
		assertThat(detector.onSample(AccelSample(25f, 0f, 0f, 1300L))).isTrue()
	}

	@Test
	fun generateMathProblems_producesValidAnswers() {
		val problems = generateMathProblems(10, Random(42))
		assertThat(problems).hasSize(10)
		problems.forEach { problem ->
			assertThat(problem.answer).isEqualTo(solveExpression(problem.expression))
		}
	}

	@Test
	fun isTypingMatch_trimsAndIgnoresCase() {
		assertThat(isTypingMatch("  rise and shine ", "Rise and shine")).isTrue()
		assertThat(isTypingMatch("Rise and", "Rise and shine")).isFalse()
	}

	@Test
	fun rollOverIfTimeIntervalPassed_preservesMission() {
		val alarm = sampleAlarm(mission = MissionType.SHAKE)
		val rolled = alarm.rollOverIfTimeIntervalPassed(alarm.endTime + 60_000L)
		assertThat(rolled.mission).isEqualTo(MissionType.SHAKE)
	}

	@Test
	fun shakeMission_dismissesAfterTargetShakes_andStartsFreshOnNextRingInSeries() = runTest(testDispatcher) {
		val repo: AlarmRepository = mockk {
			coEvery { getAlarmById(7) } returns sampleAlarm(id = 7, mission = MissionType.SHAKE)
		}
		val samples = MutableSharedFlow<AccelSample>()
		val viewModel = AlarmRingingViewModel(repo, ShakeSensorSource { samples }, TypingPhraseProvider { emptyList() })

		viewModel.loadAlarm(alarmId = 7, triggerTime = 1_700_000_000_000L, fallbackMessage = "", fallbackRingDurationInMin = 2L)
		runCurrent()

		assertThat(viewModel.uiState.value).isEqualTo(
			AlarmRingingUiState.ShakeMission("Wake up", currentShakes = 0, targetShakes = DEFAULT_SHAKES)
		)

		samples.emit(AccelSample(30f, 0f, 0f, 1_000L))
		runCurrent()
		assertThat((viewModel.uiState.value as AlarmRingingUiState.ShakeMission).currentShakes).isEqualTo(1)

		// Reloading the exact same ring (e.g. configuration change) keeps progress
		viewModel.loadAlarm(alarmId = 7, triggerTime = 1_700_000_000_000L, fallbackMessage = "", fallbackRingDurationInMin = 2L)
		runCurrent()
		assertThat((viewModel.uiState.value as AlarmRingingUiState.ShakeMission).currentShakes).isEqualTo(1)

		// Next ring in the same repeating series (5 min later) resets to a fresh shake mission
		viewModel.loadAlarm(alarmId = 7, triggerTime = 1_700_000_300_000L, fallbackMessage = "", fallbackRingDurationInMin = 2L)
		runCurrent()
		assertThat((viewModel.uiState.value as AlarmRingingUiState.ShakeMission).currentShakes).isEqualTo(0)

		for (i in 1..DEFAULT_SHAKES) {
			samples.emit(AccelSample(30f, 0f, 0f, 10_000L + i * 400L))
			runCurrent()
		}
		assertThat(viewModel.uiState.value).isEqualTo(AlarmRingingUiState.Dismissed)

		// Rotation after dismissal with the same ringKey must not restart the mission
		viewModel.loadAlarm(alarmId = 7, triggerTime = 1_700_000_300_000L, fallbackMessage = "", fallbackRingDurationInMin = 2L)
		runCurrent()
		assertThat(viewModel.uiState.value).isEqualTo(AlarmRingingUiState.Dismissed)
	}

	@Test
	fun shakeMission_fallsBackToNormalRingingWhenSensorUnavailableOrClosesEarly() = runTest(testDispatcher) {
		val repo: AlarmRepository = mockk {
			coEvery { getAlarmById(7) } returns sampleAlarm(id = 7, mission = MissionType.SHAKE)
		}
		val unavailableVm = AlarmRingingViewModel(repo, ShakeSensorSource { null }, TypingPhraseProvider { emptyList() })
		unavailableVm.loadAlarm(7, 1000L, "Fallback", 2L)
		runCurrent()
		assertThat(unavailableVm.uiState.value).isEqualTo(AlarmRingingUiState.NormalRinging("Wake up"))

		val earlyCloseVm = AlarmRingingViewModel(repo, ShakeSensorSource { emptyFlow() }, TypingPhraseProvider { emptyList() })
		earlyCloseVm.loadAlarm(7, 2000L, "Fallback", 2L)
		runCurrent()
		assertThat(earlyCloseVm.uiState.value).isEqualTo(AlarmRingingUiState.NormalRinging("Wake up"))
	}

	@Test
	fun missingAlarmInDb_fallsBackToNormalRingingWithFallbackMessageAndTimeout() = runTest(testDispatcher) {
		val repo: AlarmRepository = mockk {
			coEvery { getAlarmById(99) } returns null
		}
		val viewModel = AlarmRingingViewModel(repo, ShakeSensorSource { null }, TypingPhraseProvider { emptyList() })
		viewModel.loadAlarm(99, 1000L, fallbackMessage = "Fallback msg", fallbackRingDurationInMin = 1L)
		runCurrent()

		assertThat(viewModel.uiState.value).isEqualTo(AlarmRingingUiState.NormalRinging("Fallback msg"))
		advanceTimeBy(60_001L)
		runCurrent()
		assertThat(viewModel.uiState.value).isEqualTo(AlarmRingingUiState.Dismissed)
	}

	@Test
	fun typingMission_capsOverflowAndDismissesWhenPhraseMatches() = runTest(testDispatcher) {
		val repo: AlarmRepository = mockk {
			coEvery { getAlarmById(7) } returns sampleAlarm(id = 7, mission = MissionType.TYPING)
		}
		val viewModel = AlarmRingingViewModel(
			repo,
			ShakeSensorSource { null },
			TypingPhraseProvider { listOf("Rise and shine") },
		)

		viewModel.loadAlarm(7, 1000L, "", 2L)
		runCurrent()

		val state = viewModel.uiState.value as AlarmRingingUiState.TypingMission
		assertThat(state.targetPhrase).isEqualTo("Rise and shine")

		val hugeInput = "a".repeat(100)
		viewModel.onTypingInputChanged(hugeInput)
		assertThat((viewModel.uiState.value as AlarmRingingUiState.TypingMission).input.length)
			.isLessThan(hugeInput.length)

		viewModel.onTypingInputChanged("rise and shine")
		assertThat(viewModel.uiState.value).isEqualTo(AlarmRingingUiState.Dismissed)
	}

	@Test
	fun mathMission_handlesWrongAnswerAndCompletesAllProblems() = runTest(testDispatcher) {
		val repo: AlarmRepository = mockk {
			coEvery { getAlarmById(7) } returns sampleAlarm(id = 7, mission = MissionType.MATH, ringDurationInMin = 2)
		}
		val viewModel = AlarmRingingViewModel(repo, ShakeSensorSource { null }, TypingPhraseProvider { emptyList() })

		viewModel.loadAlarm(7, 1000L, "", 2L)
		runCurrent()

		val first = viewModel.uiState.value as AlarmRingingUiState.MathMission
		assertThat(first.totalProblems).isEqualTo(DEFAULT_MATH_PROBLEMS)

		viewModel.onMathInputChanged("999999")
		viewModel.onMathSubmit()
		val afterWrong = viewModel.uiState.value as AlarmRingingUiState.MathMission
		assertThat(afterWrong.isWrongAnswer).isTrue()
		assertThat(afterWrong.input).isEmpty()

		repeat(DEFAULT_MATH_PROBLEMS) {
			val current = viewModel.uiState.value as AlarmRingingUiState.MathMission
			viewModel.onMathInputChanged(solveExpression(current.expression).toString())
			viewModel.onMathSubmit()
		}
		assertThat(viewModel.uiState.value).isEqualTo(AlarmRingingUiState.Dismissed)
	}
}
