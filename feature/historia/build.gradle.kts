plugins {
    id("campodigital.android.biblioteca")
    id("campodigital.android.compose")
}

android {
    namespace = "com.campusdigital.feature.historia"
}

dependencies {
    implementation(project(":core:designsystem"))
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
}
