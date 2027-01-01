plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "dev.nonit0.orilla"
    compileSdk { version = release(37) { minorApiLevel = 2 } }

    // versionCode and versionName come from AndroidManifest.xml, so there is a single place to change them.
    defaultConfig {
        applicationId = "dev.nonit0.orilla"
        minSdk = 26
        targetSdk = 35
    }

    buildTypes {
        // Own ID, so the development build can sit next to a released Orilla.
        debug { applicationIdSuffix = ".debug" }
        // Leaves out the parts of the Kotlin library that are not used.
        release {
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
        // The same app with the name and the icon of the original project.
        create("original") { initWith(getByName("release")) }
    }

    buildFeatures { compose = true }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    sourceSets.getByName("main") {
        manifest.srcFile("AndroidManifest.xml")
        kotlin.directories.apply { clear(); add("src") }
        res.directories.apply { clear(); add("res") }
    }
    sourceSets.getByName("original") { res.directories.apply { clear(); add("original/res") } }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.remote)
}

/** Catalan, Galician, Basque and Asturian speakers are better served by Spanish than by English. */
abstract class CopySpanish : DefaultTask() {
    @get:InputFile @get:PathSensitive(PathSensitivity.NONE) abstract val spanish: RegularFileProperty
    /** Texts that replace the ones with the same name. */
    @get:Optional @get:InputFile @get:PathSensitive(PathSensitivity.NONE) abstract val changes: RegularFileProperty
    @get:OutputDirectory abstract val output: DirectoryProperty
    @TaskAction fun copy() {
        val name = Regex("<string name=\"(\\w+)\"")
        val changed = changes.orNull?.asFile?.readLines().orEmpty().mapNotNull { line -> name.find(line)?.let { it.groupValues[1] to line } }.toMap()
        val text = spanish.get().asFile.readLines().joinToString("\n", postfix = "\n") { line -> changed[name.find(line)?.groupValues?.get(1)] ?: line }
        for (language in listOf("ca", "gl", "eu", "ast")) output.file("values-$language/strings.xml").get().asFile.apply { parentFile.mkdirs() }.writeText(text)
    }
}
val copySpanish = tasks.register<CopySpanish>("copySpanish") { spanish = file("res/values-es/strings.xml") }
val copySpanishOriginal = tasks.register<CopySpanish>("copySpanishOriginal") { spanish = file("res/values-es/strings.xml"); changes = file("original/res/values-es/strings.xml") }
androidComponents.onVariants { it.sources.res?.addGeneratedSourceDirectory(if (it.buildType == "original") copySpanishOriginal else copySpanish, CopySpanish::output) }

// The scenes do not depend on Android, so these tools draw them on the computer. They compile as tests, to stay out of the app.
android.sourceSets.getByName("test") { kotlin.directories.apply { clear(); add("previews") } }

fun drawingTool(name: String, what: String, main: String, output: String) = tasks.register<JavaExec>(name) {
    group = "previews"
    description = what
    mainClass = main
    classpath = files(provider { tasks.named<Test>("testDebugUnitTest").get().classpath })
    systemProperty("java.awt.headless", "true")
    args(file(output).also { it.parentFile.mkdirs() }.path)
}
drawingTool("assets", "Redraws the icon and the previews of the widget picker.", "Assets", "res/drawable")
drawingTool("skies", "Draws the lake under every sky.", "Skies", "build/skies.png")
drawingTool("landscapes", "Draws all the landscapes.", "Landscapes", "build/landscapes.png")
drawingTool("cities", "Checks and draws the cities with a scene of their own.", "Cities", "build/cities.png")
drawingTool("rainMap", "Draws a made-up rain map, in millimeters and in percent.", "RainMaps", "build/rain-map.png")
drawingTool("sprites", "Draws all the small drawings.", "SpriteSheet", "build/sprites.png")
