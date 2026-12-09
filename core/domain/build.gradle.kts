plugins {
    id("org.jetbrains.kotlin.jvm")
}

// Pure Kotlin: no Android imports, so the rules can move to Kotlin Multiplatform for iOS later.
kotlin { jvmToolchain(17) }

dependencies {
    testImplementation(libs.junit)
}
