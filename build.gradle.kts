plugins {
    id("com.android.application") version "9.5.3"
}

android {
    namespace = "dev.nonit0.orilla"
    compileSdk = 35

    // versionCode and versionName come from AndroidManifest.xml, which construir.sh also reads.
    defaultConfig {
        applicationId = "dev.nonit0.orilla"
        minSdk = 26
        targetSdk = 35
    }

    buildTypes {
        // Own ID, so the development build can sit next to a released Orilla.
        debug { applicationIdSuffix = ".debug" }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    // Sources stay where construir.sh expects them.
    sourceSets.getByName("main") {
        manifest.srcFile("AndroidManifest.xml")
        java.directories.apply { clear(); add("src") }
        res.directories.apply { clear(); add("res") }
    }
}
