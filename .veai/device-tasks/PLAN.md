# ShellClock: локализация + умный ИИ + устройство + фиксы

Общие договорённости для всех исполнителей:

- Проект: Kotlin + Jetpack Compose, `app/src/main/java/com/sova/shellclock/`.
- Сборка проверяется командой (JDK Android Studio обязателен):
  `export JAVA_HOME="/c/Program Files/Android/Android Studio/jbr" && ./gradlew --offline :app:compileDebugKotlin`
  Тесты: `./gradlew --offline :app:testDebugUnitTest`
  Всё уже качалось — только `--offline`, сеть НЕ нужна и НЕ доступна.
- Никаких новых gradle-зависимостей.
- Файлы принадлежат конкретным задачам: НЕ редактируйте чужие файлы (кроме перечисленных в своей задаче).
- Пишите минимальный, аккуратный код в стиле проекта (русские комментарии только там, где нужен смысл).
- НЕ делайте `git commit`.
