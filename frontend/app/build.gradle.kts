plugins {
    id("com.android.application")
    id("com.google.gms.google-services")
}

android {
    namespace = "com.starframe.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.starframe.app"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    implementation("androidx.cardview:cardview:1.0.0")
    implementation("androidx.core:core:1.13.1")
    implementation("androidx.fragment:fragment:1.8.3")
    implementation("androidx.viewpager2:viewpager2:1.1.0")

    // Media3 ExoPlayer (original user-uploaded reels)
    implementation("androidx.media3:media3-exoplayer:1.4.1")
    implementation("androidx.media3:media3-ui:1.4.1")

    // Retrofit + Gson (Django REST Framework backend)
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")

    // Firebase Cloud Messaging (live push notifications)
    // After placing google-services.json inside frontend/app/, apply the google-services plugin.
    implementation("com.google.firebase:firebase-messaging:24.0.3")

    // Razorpay Android Checkout (UPI, Cards, NetBanking, Wallets)
    implementation("com.razorpay:checkout:1.6.41")

    // Google Sign-In (verifies user's real Google / Gmail account securely)
    implementation("com.google.android.gms:play-services-auth:21.2.0")
}
