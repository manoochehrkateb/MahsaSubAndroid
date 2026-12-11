plugins {
    id("com.android.application")
}

android {
    namespace = "com.mahsanet.subscriptions"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.mahsanet.subscriptions"
        minSdk = 23
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
    }

    signingConfigs {
        create("release") {
            val storePath = System.getenv("RELEASE_STORE_FILE")
            if (!storePath.isNullOrBlank()) {
                storeFile = file(storePath)
                storePassword = System.getenv("RELEASE_STORE_PASSWORD")
                keyAlias = System.getenv("RELEASE_KEY_ALIAS")
                keyPassword = System.getenv("RELEASE_KEY_PASSWORD")
            }
        }
    }

    flavorDimensions += "market"
    productFlavors {
        create("bazaar") {
            dimension = "market"
        }
        create("myket") {
            dimension = "market"
        }
    }

    buildTypes {
        getByName("release") {
            signingConfig = signingConfigs.getByName("release")
        }
    }
}
