plugins {
    id("com.android.application") version "9.5.3"
}

android {
    namespace = "dev.nonit0.orilla"
    compileSdk = 35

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
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    sourceSets.getByName("main") {
        manifest.srcFile("AndroidManifest.xml")
        java.directories.apply { clear(); add("src") }
        kotlin.directories.apply { clear(); add("src") }
        res.directories.apply { clear(); add("res") }
    }
}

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
drawingTool("sprites", "Draws all the small drawings.", "SpriteSheet", "build/sprites.png")
