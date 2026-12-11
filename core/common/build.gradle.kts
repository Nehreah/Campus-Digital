plugins {
    id("campodigital.kmp.biblioteca")
}

kotlin {
    androidLibrary {
        namespace = "com.campusdigital.core.common"
        compileSdk = 37
        minSdk = 26
    }

    sourceSets {
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
