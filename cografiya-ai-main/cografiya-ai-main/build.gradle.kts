// ROOT build.gradle.kts: yalnız plugin versiyaları (apply false). android {} bloku bura YAZILMIR - o, app/build.gradle.kts-dədir.
plugins {
    id("com.android.application") version "8.10.1" apply false
    id("org.jetbrains.kotlin.android") version "2.0.20" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.20" apply false
    id("org.jetbrains.kotlin.plugin.serialization") version "2.0.20" apply false
    id("com.google.gms.google-services") version "4.6.0" apply false
}
