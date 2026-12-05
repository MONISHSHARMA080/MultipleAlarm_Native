package com.coolApps.MultipleAlarmClock.domain.mission

import kotlin.random.Random

private const val OPERATION_COUNT = 3
private val ADD_RANGE = 12..49
private val SUB_RANGE = 20..65
private val MUL_RANGE = 3..12

data class MathProblem(
	val expression: String,
	val answer: Int,
)

fun generateMathProblems(
	count: Int,
	random: Random = Random.Default,
): List<MathProblem> = List(count.coerceAtLeast(1)) {
	when (random.nextInt(OPERATION_COUNT)) {
		0 -> {
			val a = random.nextInt(from = ADD_RANGE.first, until = ADD_RANGE.last + 1)
			val b = random.nextInt(from = ADD_RANGE.first, until = ADD_RANGE.last + 1)
			MathProblem("$a + $b", a + b)
		}
		1 -> {
			val a = random.nextInt(from = SUB_RANGE.first, until = SUB_RANGE.last + 1)
			val b = random.nextInt(from = ADD_RANGE.first, until = a)
			MathProblem("$a - $b", a - b)
		}
		else -> {
			val a = random.nextInt(from = MUL_RANGE.first, until = MUL_RANGE.last + 1)
			val b = random.nextInt(from = MUL_RANGE.first, until = MUL_RANGE.last + 1)
			MathProblem("$a × $b", a * b)
		}
	}
}
