import org.jetbrains.compose.desktop.application.dsl.TargetFormat
plugins {
    kotlin("jvm") version "2.3.10"
    id("org.jetbrains.kotlin.plugin.compose") version "2.3.10"
    id("org.jetbrains.compose") version "1.10.0"
}
val os = System.getProperty("os.name").lowercase()
val fx = when {
    "win" in os -> "win"
    "mac" in os -> if (System.getProperty("os.arch") == "aarch64") "mac-aarch64" else "mac"
    else -> "linux"
}
dependencies {
    implementation(compose.desktop.currentOs)
    implementation(compose.material3)
    implementation("org.jetbrains.compose.material:material-icons-extended:1.7.3")
    listOf("base", "graphics", "media", "swing").forEach { implementation("org.openjfx:javafx-$it:21.0.5:$fx") }
    testImplementation(kotlin("test"))
}
tasks.test { useJUnitPlatform() }
compose.desktop.application {
    mainClass = "vantra.MainKt"
    nativeDistributions {
        targetFormats(TargetFormat.Msi, TargetFormat.Deb, TargetFormat.Dmg)
        packageName = "Vantra"
        packageVersion = "1.0.0"
        includeAllModules = true
    }
}
