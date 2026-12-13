# BB — индивидуальный проект (МДК.01.03)

Android-приложение для учёта бюджета и накоплений с ИИ-финансистом (чат с ChatGPT).
Kotlin, XML-вёрстка (ConstraintLayout + LinearLayout), ViewBinding с backing property, SQLite.

## Как запустить
1. Android Studio -> File -> Open -> папка `BB`. Дождитесь Gradle Sync (нужен интернет).
2. В файле `local.properties` укажите ключ: `OPENAI_API_KEY=sk-...`
   При необходимости измените `OPENAI_BASE_URL` (прокси/совместимый сервис, адрес оканчивается на /v1) и `OPENAI_MODEL`.
3. Нажмите Sync Project with Gradle Files и запустите приложение (Android 7.0+).
4. На экране входа нажмите «Создать аккаунт» и оставьте включённым «Добавить демо-данные».

## Данные автора
`app/src/main/res/values/strings.xml`: `author_student_name`, `author_group`, `author_project_topic`, `author_supervisor`.
Фото: удалите `res/drawable/author_photo.xml` и положите свой `author_photo.jpg` в `res/drawable`.
