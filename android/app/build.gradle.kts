import java.io.FileInputStream
import java.util.Properties

plugins {
    id("com.android.application")
}

// Release signing: env vars (CI) or android/keystore.properties (local, gitignored)
val keystoreProps = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) load(FileInputStream(f))
}
fun signingValue(envKey: String, propKey: String, fallback: String = "") =
    System.getenv(envKey) ?: keystoreProps.getProperty(propKey) ?: fallback

android {
    namespace = "com.dravix.ai"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.dravix.ai"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
        // SHA-256 of the release signing certificate — verified at runtime.
        buildConfigField(
            "String", "SIGNATURE_HASH",
            "\"09B228749AA601C7D9317DA214AA2E40DC6F0AB346863CE621660DCDCA0D2238\""
        )
    }

    signingConfigs {
        create("release") {
            storeFile = file(
                signingValue("DRAVIX_KEYSTORE_PATH", "storeFile", "dravix-release.keystore")
            )
            storePassword = signingValue("DRAVIX_STORE_PASSWORD", "storePassword")
            keyAlias = signingValue("DRAVIX_KEY_ALIAS", "keyAlias", "dravix")
            keyPassword = signingValue("DRAVIX_KEY_PASSWORD", "keyPassword")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.getByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            // debug builds stay unsigned-by-release-key; protection checks are release-only
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        buildConfig = true
    }
}
