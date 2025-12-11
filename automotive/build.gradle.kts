plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "com.grokchou.aaosweatherapp"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.grokchou.aaosweatherapp"
        minSdk = 30
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        // 升级 Java 编译目标至 Java 21
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    kotlinOptions {
        // 升级 Kotlin JVM 目标至与 Java 21 对齐
        jvmTarget = "21"
    }
}

// 确保 Kotlin 编译任务也使用 JVM 21 目标（对某些 Gradle/Kotlin 版本更稳健）
tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile> {
    kotlinOptions {
        jvmTarget = "21"
    }
}

dependencies {
    // 车载应用基础依赖：
    implementation("androidx.car.app:app-automotive:1.7.0")
    // 网络请求依赖：
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    // JSON 解析依赖：
    implementation("com.google.code.gson:gson:2.11.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    // LineChart依赖
    implementation("com.github.PhilJay:MPAndroidChart:3.1.0")
    implementation("androidx.constraintlayout:constraintlayout:2.2.0")
    // CardView依赖
    implementation("androidx.cardview:cardview:1.0.0")
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    implementation("com.airbnb.android:lottie:6.4.0")
}
