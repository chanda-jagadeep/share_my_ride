// In your TOP-LEVEL build.gradle.kts file

plugins {
    id("com.android.application") version "8.1.1" apply false
    id("com.google.gms.google-services") version "4.4.2" apply false
    // FIX: Add this line to define the Kotlin plugin for the project
    id("org.jetbrains.kotlin.android") version "1.9.22" apply false
}