plugins {
	alias(libs.plugins.android.application) apply false
	alias(libs.plugins.kotlin.compose) apply false
	alias(libs.plugins.kotlin.parcelize) apply false
	alias(libs.plugins.jetbrains.kotlin.serialization) apply false
	alias(libs.plugins.android.test) apply false
	alias(libs.plugins.baselineprofile) apply false
	alias(libs.plugins.metro) apply false
	alias(libs.plugins.detekt) apply false
	alias(libs.plugins.ksp) apply false
	alias(libs.plugins.room3) apply false
	alias(libs.plugins.google.services) apply false
	alias(libs.plugins.protobuf) apply false
	alias(libs.plugins.posthog) apply false
}

tasks.register("lintCheck") {
	group = "verification"
	description = "Runs Detekt (with type resolution + Compose rules) and Android Lint."
	dependsOn(":app:detektDebug", ":app:lintDebug")
}