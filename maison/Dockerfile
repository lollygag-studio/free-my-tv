# Outils de compilation de FreeMyTV pour ARM64 (Raspberry Pi).
# Google ne publie aapt2 et zipalign pour Linux qu'en x86-64 : ils viennent ici de Debian. Le reste est en Java
# (d8, apksigner, android.jar) et vient de Google, aux versions demandées par le README du projet.
# JDK 17 comme la CI du projet : le d8 des build-tools 34 plante sur les classes compilées par Java 21.
FROM eclipse-temurin:17-jdk@sha256:1d0ac6d98a063ae0e3971141faa815077dbf7a76aff7759fd1123d7256307ca9 AS jdk

FROM debian:trixie-slim

RUN apt-get update \
 && apt-get install -y --no-install-recommends aapt zipalign zip unzip python3 \
 && rm -rf /var/lib/apt/lists/*

ADD --checksum=sha256:e858c4b60069d0431051b225d384413b1643e1289b00a4825aed347f25bd510f \
    https://dl.google.com/android/repository/build-tools_r34-linux.zip /tmp/bt.zip
ADD --checksum=sha256:16fdb74c55e59ae3ef52def135aec713508467bd56d7dabcd8c9be31fa8b20f3 \
    https://dl.google.com/android/repository/platform-34-ext7_r03.zip /tmp/pf.zip

COPY --from=jdk /opt/java/openjdk /opt/java
ENV ANDROID_HOME=/opt/android JAVA_HOME=/opt/java PATH=/opt/java/bin:$PATH
RUN mkdir -p $ANDROID_HOME/build-tools $ANDROID_HOME/platforms \
 && unzip -q /tmp/bt.zip -d /tmp && mv /tmp/android-14 $ANDROID_HOME/build-tools/34.0.0 \
 && unzip -q /tmp/pf.zip -d $ANDROID_HOME/platforms \
 && ln -sf "$(command -v aapt2)" "$(command -v zipalign)" $ANDROID_HOME/build-tools/34.0.0/ \
 && chmod -R a+rX $ANDROID_HOME && rm /tmp/*.zip \
 && aapt2 version

WORKDIR /projet
