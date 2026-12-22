# KYNORA DESKTOP 1.0.0 — KYNORA STUDIOS

Aplicativo Android nativo em Kotlin + Jetpack Compose. Não é site nem PWA e não possui IA.

## Gerar APK pelo GitHub
1. Abra a aba **Actions** deste repositório.
2. Selecione **Build KYNORA DESKTOP APK**.
3. Clique em **Run workflow** (ou aguarde o build automático após um push).
4. Quando a execução terminar com sucesso, abra a execução e baixe o artefato **KYNORA-DESKTOP-apk**.
5. Extraia o arquivo `KYNORA-DESKTOP-v1.0.0-debug.apk` e instale no Android.

## Tecnologias
- Kotlin
- Jetpack Compose
- Android Gradle Plugin 8.7.3
- Kotlin 2.0.21
- JDK 17
- Android minSdk 26

## Estado da versão 1.0.0
Esta é a fundação executável: inicialização animada e desktop visual inicial com menu iniciar, atalhos e barra inferior. Os módulos Files, System, Boost e Connect ainda precisam ser implementados e testados. O aplicativo não faz overclock e não substitui o Android.

## Desenvolvimento local
Abra o projeto no Android Studio com suporte a Gradle 8.9 e JDK 17. Para compilar: `gradle assembleDebug`.
