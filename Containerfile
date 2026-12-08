# Imagen de compilación de CampusDigital.
#
# Fija JDK, Android SDK y herramientas para que la compilación no dependa del
# equipo. Uso:
#   podman build -t campusdigital-build -f Containerfile .
#   podman run --rm -v "$PWD":/src:Z -w /src campusdigital-build \
#       ./gradlew :app:assembleDebug
#
# La firma del APK y del feed NO se hace aquí: las claves nunca entran al
# contenedor ni a la integración continua.

FROM eclipse-temurin:21-jdk-noble

ARG ANDROID_CMDLINE_TOOLS=13114758
ENV ANDROID_SDK_ROOT=/opt/android-sdk
ENV ANDROID_HOME=/opt/android-sdk
ENV PATH="${PATH}:/opt/android-sdk/cmdline-tools/latest/bin:/opt/android-sdk/platform-tools"

RUN apt-get update \
    && apt-get install -y --no-install-recommends \
        ca-certificates curl unzip git diffoscope \
    && rm -rf /var/lib/apt/lists/*

RUN mkdir -p "${ANDROID_SDK_ROOT}/cmdline-tools" \
    && curl -fsSL "https://dl.google.com/android/repository/commandlinetools-linux-${ANDROID_CMDLINE_TOOLS}_latest.zip" \
        -o /tmp/cmdline-tools.zip \
    && unzip -q /tmp/cmdline-tools.zip -d "${ANDROID_SDK_ROOT}/cmdline-tools" \
    && mv "${ANDROID_SDK_ROOT}/cmdline-tools/cmdline-tools" "${ANDROID_SDK_ROOT}/cmdline-tools/latest" \
    && rm /tmp/cmdline-tools.zip

RUN yes | sdkmanager --licenses >/dev/null \
    && sdkmanager --install \
        "platform-tools" \
        "platforms;android-37" \
        "build-tools;36.0.0"

ENV GRADLE_USER_HOME=/opt/gradle-home
WORKDIR /src
