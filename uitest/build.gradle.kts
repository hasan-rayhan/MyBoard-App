// a minimal chat screen, only used to check the keyboard on an emulator
plugins { id("com.android.application") }
android {
    namespace = "com.example.testchat"
    compileSdk = 37
    defaultConfig { minSdk = 23; versionCode = 1; versionName = "1" }
    flavorDimensions += "sdk"
    productFlavors {
        create("edge") { dimension = "sdk"; targetSdk = 36; applicationIdSuffix = ".edge" }
        create("classic") { dimension = "sdk"; targetSdk = 33; applicationIdSuffix = ".classic" }
    }
}
