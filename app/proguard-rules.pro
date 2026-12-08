# Reglas R8 mínimas y comentadas (fase 0.5).
# Cada regla debe tener una prueba de humo sobre el build de release.

# --- kotlinx.serialization (se usa desde la fase 9) ---
-keepattributes *Annotation*, InnerClasses, Signature
-dontnote kotlinx.serialization.**
-keepclassmembers class **$$serializer {
    *** descriptor;
}
-keepclasseswithmembers class * {
    kotlinx.serialization.KSerializer serializer(...);
}

# --- Compose ---
# Compose publica sus propias reglas de consumidor; no se duplican aquí.

# --- MapLibre y PdfBox (se añaden en sus fases) ---
# -keep class org.maplibre.android.** { *; }
# -keep class com.tom_roush.pdfbox.** { *; }
