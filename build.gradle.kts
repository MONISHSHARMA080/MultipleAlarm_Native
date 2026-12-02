plugins {
    alias(libs.plugins.android.application) apply false

	alias(libs.plugins.kotlin.compose) apply false
	alias(libs.plugins.android.test) apply false
	alias(libs.plugins.baselineprofile) apply false
	alias(libs.plugins.metro) apply false
	alias(libs.plugins.detekt) apply false
	id("com.google.devtools.ksp") version "2.3.12" apply false
	id("androidx.room3") version "3.0.3" apply false
	id("com.google.gms.google-services") version "4.6.0" apply false
}

tasks.register("lintCheck") {
	group = "verification"
	description = "Runs Detekt (with type resolution + Compose rules) and Android Lint."
	dependsOn(":app:detektDebug", ":app:lintDebug")
}