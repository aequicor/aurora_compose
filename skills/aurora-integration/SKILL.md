---
name: aurora-integration
description: Подключает Aurora к KMP-приложению, мигрирует старый UI, выбирает модули и проверяет дальнейшие изменения интерфейса.
metadata:
  aurora-ui: "true"
  aurora-order: "15"
  title-ru: "Подключение к KMP"
  title-en: "KMP integration"
  title-es: "Integración con KMP"
  title-fr: "Intégration KMP"
  title-de: "KMP-Integration"
  title-pt: "Integração com KMP"
  description-ru: "Подключите модули Aurora, выберите режим миграции и проверьте интерфейс приложения."
  description-en: "Connect Aurora modules, choose a migration mode and verify the application UI."
  description-es: "Conecta los módulos de Aurora, elige un modo de migración y verifica la interfaz."
  description-fr: "Intégrez les modules Aurora, choisissez le mode de migration et vérifiez l’interface."
  description-de: "Aurora-Module einbinden, Migration auswählen und die Oberfläche der App prüfen."
  description-pt: "Conecte os módulos Aurora, escolha o modo de migração e verifique a interface do aplicativo."
  keywords-ru: "встраивание подключение миграция приложение подмодуль зависимости промпт Gradle"
  keywords-en: "embed integration migrate application submodule dependencies prompt Gradle"
  keywords-es: "integrar migrar aplicación submódulo dependencias instrucción Gradle"
  keywords-fr: "intégrer migrer application sous-module dépendances consigne Gradle"
  keywords-de: "Einbinden Migration Anwendung Submodul Abhängigkeiten Anleitung Gradle"
  keywords-pt: "integrar migrar aplicativo submódulo dependências instrução Gradle"
---

# Подключение Aurora к приложению

Чтобы начать без установленного скилла, скопируйте целиком файл `integration/START.md` из репозитория Aurora. В подключённом приложении его путь начинается с `vendor/aurora_compose/`. Раздел агентских скиллов галереи также позволяет скопировать эту инструкцию.

## Сначала зафиксируй режим

Для нового подключения до первой правки UI задай ровно один вопрос «Нужно ли полностью заменить существующий интерфейс на Aurora?» и предложи ровно два варианта.

1. **Полная миграция** (`full`). Пересмотри композицию, навигацию и сценарии по правилам Aurora. Сохрани функции, доступность, данные и бизнес-логику. Старые исключения недопустимы.
2. **Подключение без замены** (`coexist`). Сохрани внешний вид и поведение прежних экранов. Ограничь `AuroraTheme` новыми областями. Зафиксируй существующие вызовы до первой правки.

Уже полученный явный выбор используй сразу. При дальнейшей работе прочитай `.aurora/mode`. Не меняй режим и зафиксированные исключения в ходе повторной установки. В обоих режимах весь новый интерфейс строится на Aurora.

## Подготовка

- Из корня приложения прочитай его `AGENTS.md`, затем `vendor/aurora_compose/AGENTS.md`, этот скилл, `skills/catalog-component/SKILL.md` и профильные скиллы закреплённой копии. Соблюдай локальные правила тестов, дизайна и архитектуры. Проверь состояние обеих рабочих копий. Сохрани чужие изменения отдельно.
- Составь список точек входа, экранов, форм, модальных окон и всех веток чата. Запиши контракт каждого действия и состояния, платформы и контрольные кадры. Проверь границы Android, JVM, JS и Wasm. Версия Git фиксирует исходники, а зависимости Gradle определяют состав приложения.
- Используй существующий подмодуль либо выполни `git submodule add https://github.com/aequicor/aurora_compose.git vendor/aurora_compose`. В клоне с записью в `.gitmodules` выполни `git submodule update --init -- vendor/aurora_compose`. Сохрани другие записи и проверь фактический HEAD.
- В каталоге Aurora запусти `python3 scripts/catalog.py list`. Из корня приложения запусти `python3 vendor/aurora_compose/integration/aurora.py modules`. Найди ID по назначению и проверь его страницу и API. Выбирай только нужные группы. Пополняй зависимости при добавлении функций.

## Настройка и разработка

Пример для формы входа в модуле `ui` после выбора полной миграции

```sh
python3 vendor/aurora_compose/integration/aurora.py connect --mode full --use ui:commonMain:outlined-text-field,password-text-field,button
```

Для режима без замены укажи `--mode coexist` и только ID новых элементов. При первом подключении скрипт сохраняет исходные нарушения в `.aurora/existing-ui.tsv`. Повторный запуск не пополняет этот файл. При необходимости укажи `--version agp=9.5.1` и `--version android-minSdk=23` для согласования с приложением. Проверь Kotlin, Compose, Android Gradle Plugin, SDK и платформенные библиотеки по фактическому графу. Детали и ограничения в `integration/README.md`.

- Оболочка приложения передаёт языковые, системные и пользовательские настройки в Aurora. Оформление, состояния, переходы и повторно используемые шаблоны хранятся в Aurora. В приложении остаются данные, конкретная компоновка, навигация и обработка событий.
- Сравни аналоги до изменения кода. Для интеграции самостоятельно переиспользуй или совместимо расширь элемент в Aurora. Сохрани прежние вызовы, умолчания, вид и поведение. Если нужна несовместимая правка, опиши затронутые вызовы и дождись явного согласия.
- Недостающий элемент создай через каталог в песочнице Aurora. Добавь единственную реализацию, спецификацию с примерами, переводы, проверки и связь с `uikit/<модуль>/module.properties`. Переходы находятся в `shared/uikit/motion/`. Сверь карту через `modules`. Повторно выполни `connect` с новым ID. Не подключай галерею и демонстрации к приложению.
- Для чата со своим хранилищем используй `rememberHostedAgentChatState` и `AuroraAgentChat`. Стабильный ID разделяет черновики. Передавай сообщения в хронологическом порядке. Оставь проверку версии цитаты, подтверждение файла и отправку приложению. Для журнала используй `ChatSlots(readOnly = true)`.

## Проверка и передача

1. Запусти `./gradlew checkAuroraUi` и `./gradlew check` приложения. Исправляй нарушения по месту вызова. Не добавляй исключения для целых файлов, экранов и пакетов. Убедись в отказе на новой Material-кнопке, импорте с псевдонимом и локальном стиле. Проверь минимальный граф и повторное подключение.
2. Собери все целевые платформы. Проверь поведение на настоящих экранах и контрольных кадрах, включая ввод, ошибки и возврат. При режиме без замены сравни старый UI до и после подключения. Для изменений Aurora выполни её проверки каталога, API, языков, Motion и физическую проверку без захвата фокуса пользователя.
3. В подмодуле работай в именованной локальной ветке. После успешной проверки зафиксируй только свои доработки Aurora локальным коммитом. Обнови gitlink приложения на проверенный хеш и проверь `git diff --submodule`. Коммиты приложения подчиняются его собственным правилам.
4. Укажи ветку, хеш, результаты и непроверенные сценарии. До публикации приложения убедись, что коммит есть в указанном удалённом репозитории Aurora. Если он есть только локально, предупреди, что другая машина не воспроизведёт сборку с сервера. Публикация Aurora и создание PR требуют отдельной команды.
