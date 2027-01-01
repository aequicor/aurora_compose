# Подключение Aurora UI Kit к приложению

[Стартовый промпт](START.md) можно целиком скопировать в новый сеанс из корня приложения. После подключения агент читает [скилл интеграции](../skills/aurora-integration/SKILL.md) из закреплённой версии библиотеки. Пример до подключения находится в [fixture](fixture). Рядом лежат [полная форма](variants/full/Login.kt) и [добавление одного поля](variants/coexist/DeviceNote.kt).

## Сначала выберите режим

До изменения UI подтвердите с владельцем ровно один вариант. Если выбор уже сделан, используйте его.

| Выбор | Поведение | Проверка |
| --- | --- | --- |
| Полная миграция `full` | Пересоберите интерфейс и навигацию на Aurora, сохраните функции, данные и бизнес-правила | Все проверяемые исходники, без списка исключений |
| Подключение без замены `coexist` | Сохраните прежний вид и поведение. Оборачивайте темой только новые элементы Aurora | Снимок прежних вызовов до первого изменения UI. Новые вызовы проверяются и в старых файлах |

## Установка из корня приложения

Команды рассчитаны на KMP с Gradle Kotlin DSL, Git, Python 3.9+ и JDK, совместимый с Gradle приложения. Компилятору проверки нужен JDK 17 или новее. Проверочные сборки использовали JDK 25. Для Android требуются SDK и `ANDROID_HOME` или локальный `sdk.dir`. В Windows используйте `gradlew.bat`.

1. Проверьте `git status --short`, внешние зависимости, навигацию и текущие экраны. Сохраните контрольные кадры и результаты сценариев до изменений.
2. Для первого подключения добавьте подмодуль. Если он уже зарегистрирован, выполните только `git submodule update --init -- vendor/aurora_compose` после проверки локальных правок.

```sh
git submodule add https://github.com/aequicor/aurora_compose.git vendor/aurora_compose
git submodule status -- vendor/aurora_compose
git -C vendor/aurora_compose rev-parse HEAD
```

3. Прочитайте `vendor/aurora_compose/AGENTS.md`, скилл интеграции и профильные скиллы. Проверьте каталог и выберите минимальные зависимости.

```sh
(cd vendor/aurora_compose && python3 scripts/catalog.py list)
python3 vendor/aurora_compose/integration/aurora.py modules
```

4. Выполните одну команду, соответствующую выбору владельца. В примере модуль приложения находится в каталоге `ui`.

```sh
# Полная форма
python3 vendor/aurora_compose/integration/aurora.py connect --mode full \
  --use ui:commonMain:outlined-text-field,password-text-field,button,text

# Альтернатива для сохранения существующей формы и добавления поля Aurora
python3 vendor/aurora_compose/integration/aurora.py connect --mode coexist \
  --use ui:commonMain:outlined-text-field
```

Параметр `--use` принимает каталог модуля относительно приложения, имя исходного набора и список ID или модулей через запятую. Для нескольких каталогов повторяйте параметр. Для вложенного каталога подходит `--use features/chat/ui:commonMain:agent-chat`. При добавлении поля `plain-text-field` повторите `connect` с тем же режимом и новым ID. Скрипт объединяет зависимости внутри обслуживаемого блока и убирает дублирующие транзитивные зависимости. Без `--use` можно сохранить ручную конфигурацию Gradle.

`connect` добавляет в корневые файлы `includeBuild("vendor/aurora_compose/uikit")` и `apply(from = "vendor/aurora_compose/integration/check.gradle.kts")`. В модуле приложения появляются зависимости вида `implementation("ru.aequicor.aurora:ai-chat")`. Координаты разрешает составная сборка. Git хранит точную версию исходников. Каталог, примеры, скиллы и тесты не входят в поставляемые модули.

Скрипт обновляет только свои ограниченные маркерами блоки, записывает `.aurora/mode` и добавляет ссылки на скиллы в `.agents/skills`. Если имя занято локальным скиллом, создаётся имя с префиксом `vendor-`. Повторное подключение не расширяет список исключений. При изменении режима согласуйте миграцию и отдельно проверьте удаление прежних исключений. Скрипт откажется молча сменить режим. Для первой фиксации `coexist` можно передать `--gradle-arg=--offline` и `--gradle-arg=--max-workers=1`.

## Границы модулей

[Карта компонентов](modules.tsv) сопоставляет ID и исходники. Актуальную карту строит `python3 integration/aurora.py modules` в корне Aurora. В ней только страницы, у которых есть библиотечная реализация.

| Модуль | Назначение | Что подключается напрямую |
| --- | --- | --- |
| `core` | Тема, типографика, шрифты, строки, фокус, `AuroraText` | Базовые зависимости Compose |
| `motion` | Движение, время, раскрытие, подсветка | `core` |
| `effects` | Эффекты наведения | `motion` |
| `controls` | Кнопки, флажки, переключатели, подсказки, карточки и бейджи | `effects` |
| `menu` | Меню и выбор | `motion` |
| `fields-base` | Общий ввод, выделение, оформление полей | `effects` |
| `fields-outlined`, `fields-plain`, `fields-underlined`, `fields-material-classic` | Независимые семейства полей | `fields-base` |
| `fields-filled` | Поля с заливкой и выпадающим меню | `fields-base`, `menu` |
| `ai-chat` | Виджет, части чата, редактор, потоковый Markdown, модели и переходы чата | `controls`, `fields-base` |
| `templates`, `reader` | Адаптивная навигация, экраны каталога, деталей и чтения | `controls` |
| `address` | Поле адреса | `controls`, `fields-outlined` |
| `illustration` | Иллюстрации | `motion` |
| `workspace` | Роли палитры, формы, размеры и тема рабочего пространства | `core` |

[Сборка библиотеки](../uikit/settings.gradle.kts) находит файлы `uikit/<модуль>/module.properties`. Ключ `requires` перечисляет прямые зависимости. `groups` указывает на папки внутри `shared/uikit`, из которых подключаются исходные наборы. `motion` присоединяет часть `motion/motion/commonMain`, а `exclude` исключает её из общего модуля. Эти списки разделяются пробелами. Общие модели чата, разметка, редактор и компоненты чата собраны вместе, чтобы избежать циклов. Повторно используемые примитивы живут в `uikit/<модуль>/src`. Переходы по-прежнему находятся в `shared/uikit/motion`.

При подключении нового элемента укажите его группу в одном манифесте, добавьте пример, переводы и проверки по [правилам каталога](../skills/catalog-component/SKILL.md). Совместимые расширения в рамках интеграции выполняйте в Aurora. Несовместимые изменения сначала согласуйте с владельцем. Затем обновите карту и запустите проверку JAR.

```sh
python3 integration/aurora.py modules > integration/modules.tsv
./gradlew :shared:checkAuroraLibraries :shared:checkAuroraPages
```

## Настройки приложения

Сборка читает собственный каталог [версий](../gradle/libs.versions.toml). По умолчанию это Kotlin 2.5.0, Compose Multiplatform и Material 3 1.13.0, AGP 9.3.1, Android SDK 37.1 и minSdk 24. Для согласования с приложением используйте `--version ключ=значение`. Явные значения сохраняются в `vendor/aurora.versions.properties` рядом с подмодулем. Если в каталоге приложения указан AGP и отдельное значение ещё не задано, инструмент предложит эту версию в файле свойств.

Допустимые ключи — `agp`, `kotlin`, `android-minSdk`, `android-compileSdk`, `android-compileSdkMinor`, `composeMultiplatform` и `material3`. Для Compose 1.12 и 1.13 есть отдельные адаптеры шрифтов Desktop. Перед изменением версии проверьте разрешённые зависимости и конечные Android и JVM сборки. Для Heartbeat с minSdk 23 использовался следующий профиль подмодуля.

```properties
agp=9.5.1
android-minSdk=23
android-compileSdkMinor=0
composeMultiplatform=1.12.2
material3=1.12.0-alpha03
```

### Тема и состояние

В режиме `full` поместите корневой экран и диалоги в один тематический контекст. В `coexist` ограничьте область новым элементом, как в [DeviceNote](variants/coexist/DeviceNote.kt). Язык, масштаб, системное сокращение движения и контраст передаёт приложение. Для вложенной темы масштаб применяется один раз.

```kotlin
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import ru.aequicor.uikit.theme.*
import ru.aequicor.uikit.tokens.GalleryLanguage
import ru.aequicor.uikit.tokens.LocalGalleryLanguage

@Composable
fun AppTheme(
    dark: Boolean,
    language: String,
    preferences: AuroraPreferences,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalGalleryLanguage provides (GalleryLanguage.fromCode(language) ?: GalleryLanguage.Default),
        LocalAuroraPreferences provides preferences,
    ) {
        AuroraTheme(if (dark) ThemeMode.AuroraDark else ThemeMode.AuroraLight, content = content)
    }
}
```

Для рабочих областей доступен `ru.aequicor.uikit.workspace.AuroraWorkspaceTheme`. Он создаёт те же роли темы и обновляет производные цвета в `WorkspaceColors.current`, `AuthoringLayout.current` и других панелях. Значения `WorkspaceColors` без `current` служат для автономной подготовки светлых документов. В расчёт на фоне передавайте захваченную в композиции палитру и включайте её в ключ кеша.

### Встраивание чата

[Полный контракт и компилируемые примеры](../shared/uikit/composer/agent-chat/docs/Specification.md) покрывают обычную сессию, ввод, вопросы, разрешения, вложения, переходы по источникам и журнал. Приложение поставляет хронологический список сообщений, сохраняет изменения и проверяет права на открытие файлов.

```kotlin
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ru.aequicor.uikit.chat.*

@Composable
fun SessionChat(
    snapshot: ChatSnapshot,
    editDraft: (ChatDraft) -> Unit,
    dispatch: (ChatAction) -> Unit,
    services: ChatServices,
    journal: Boolean,
    modifier: Modifier = Modifier,
) {
    val chat = rememberHostedAgentChatState(snapshot, editDraft)
    AuroraAgentChat(
        state = chat,
        onAction = dispatch,
        modifier = modifier,
        services = services,
        slots = ChatSlots(readOnly = journal),
    )
}
```

- Выделите ленте ограниченную высоту. Один `chatId` обозначает один смонтированный редактор. Идентификаторы сообщений должны быть устойчивыми и уникальными в пределах чата. Возврат к несмонтированной сессии восстанавливает переданные приложением данные.
- Передавайте `ChatAction.Send` вместе с полным черновиком в одну операцию приложения. Для асинхронного подтверждения используйте `retainDraftOnSend`. Смена снимка сама по себе не отправляет сообщения.
- При проверке цитат и файлов возвращайте канонический черновик после подтверждения. При вставке проверенной цитаты используйте вариант `recordQuoteInsertion = true`. Горячие клавиши, каретка и локальная история ввода принадлежат виджету.
- Для повторного перехода к источнику обновите `navigateTo` и `navigationSequence`. Позицию чтения в `ChatReadingAnchor` храните отдельно для каждой сессии. Открытые этапы адресуются через `ChatWorkKey`.
- Если приложение само показывает шаги выбора движка внутри фокусируемого `Popup`, в Android-коде подключите [`AuroraWizardBackHandler`](../shared/uikit/components/ai_chat/model_picker/docs/Specification.md#системный-возврат-в-окне-приложения-на-android) внутри этого окна. Сохраните доступную для фокуса кнопку возврата и в пустом списке. Готовый `AuroraModelPicker` обрабатывает возврат самостоятельно.
- Выключите неподдерживаемые команды через `ChatCapabilities`. Для чтения журнала используйте `ChatSlots(readOnly = true)`. Для собственного просмотрщика верните `true` из `tryOpenFile` только после принятия действия. Если вернули `false`, файл покажет виджет.
- Включите `ChatSlots(showDraftFileActions = true)`, чтобы показать меню файла и удаление прямо в черновике. Пока идёт импорт, обе кнопки занимают прежнее место и не принимают ввод. Для компактной формы оставьте значение по умолчанию. Удаление сохранится в диалоге файла.
- Для диаграмм передайте `DiagramRenderer`. Для HTML передайте проверенный файл, `displayInline`, путь `htmlSourceUri` для сопоставления с абзацем и `ChatServices.htmlPreview`. Приложение отвечает за изоляцию просмотрщика и разрешения. При отсутствии обработчика остаётся карточка файла.

## Проверка кода приложения

При изменении общего UI агент запускает эти проверки после [согласования Desktop-версии](../AGENTS.md#согласование-desktop-версии). Если изменился общий код, агент повторяет показ и получает новое одобрение. Для задачи одной платформы достаточно проверок этой платформы.

```sh
./gradlew checkAuroraUi
./gradlew check
```

[Проверка](checker/AuroraUiCheck.java) использует синтаксическое дерево Kotlin из дистрибутива Gradle. Она запускается в отдельном процессе, обходит Kotlin-файлы в `src/main`, `src/debug`, `src/release` и `src/*Main` всех зарегистрированных в Gradle модулей. Набор корней берётся из модели проекта до запуска проверки. Новые пакеты внутри этих корней входят в проверку сразу. Посторонние копии проекта, готовые сборки, служебные каталоги, тесты и сам `vendor/aurora_compose` исключены. Диагностика содержит путь, строку, столбец, код, выражение и способ исправления.

| Правило | Что вызывает отказ | Как исправить |
| --- | --- | --- |
| UI01 | Прямые импорты или обращения к проверяемым сторонним UI, включая Material, Material 3, Jewel и Android Widgets | Выберите соответствующий компонент Aurora. Оставьте в приложении компоновку и обработчик события |
| UI02 | Прямое создание `BasicText`, `BasicTextField`, `BasicSecureTextField` или `ClickableText` | Используйте `AuroraText`, подходящее поле или примитив редактора Aurora |
| UI03 | Конструкторы цвета, стиля текста, размера или скругления, именованные цвета | Возьмите семантическую роль, примитив или форму из темы. Преобразование уже имеющихся ARGB-данных допускается |
| UI04 | Числовые литералы `dp` и `sp`, включая отрицательные и псевдонимы импорта | Используйте размеры, интервалы и типографику Aurora |
| UI05 | Явное `indication = null` и подмена `LocalIndication` | Сохраните правила `AuroraTheme`. Для своей формы используйте `auroraClickable` или `auroraSelectable` |
| UI06 | Прямые переходы и вызовы анимации Compose из приложения | Передайте состояние в профиль из `motion` |
| UI07 | Подключение `AuroraInternalApi` из приложения | Используйте публичную точку входа или расширьте API Aurora совместимо |

Проверка различает импорт с псевдонимом, квалифицированный вызов, известные имена при групповом импорте, комментарии и строки. Она не разрешает все типы и вызовы через произвольные обёртки, не анализирует Java или XML и не проверяет визуальную иерархию. Сохранение функций, корректность навигации, читабельность и соответствие макетам проверяйте отдельно.

В `coexist` первый запуск до правок записывает `.aurora/existing-ui.tsv`. Для каждого исключения сохраняются путь, правило, отпечаток содержащего объявления и конкретного выражения, а также порядковый номер одинакового вызова. Перенос строк и комментарии не меняют отпечаток. Второй вызов с тем же текстом получает собственный номер. Вложенные компоненты в лямбде проверяются отдельно. Проверка не меняет список автоматически. Перемещение старого кода в другой файл или изменение объявления требует повторной оценки. Верните исходный файл исключений из Git при его потере.


## Повторяемая проверка на отдельном проекте

Из корня Aurora с чистой закреплённой версией создайте новый пустой каталог для каждого прогона. Скрипт берёт Gradle wrapper и каталог версий из этого репозитория. Временные коммиты создаются только в проверочных проектах. Команда `--browser` требует Playwright и его Chromium.

```sh
npm ci --prefix scripts/web-tests
(cd scripts/web-tests && npx playwright install chromium)
python3 -B integration/verify.py build/aurora-verification --browser
```

После заполнения кеша добавьте `--offline`. Для другой локальной версии передайте `--kit /путь/к/чистой/aurora_compose`. Флаг `--skip-policy` полезен при отладке, для приёмки оставьте отрицательные сценарии включёнными.

- `material` сохраняет исходную форму. Проверяются обязательные поля, вход, возврат и очистка пароля. Форма работает локально с вымышленными данными.
- `subgroups` проверяет пять зависимостей `outlined`, затем добавляет ровно `fields-plain`. Примеры из этого руководства компилируются в том же приложении после подключения чата.
- `full` и `coexist` проверяют граф, сборку Android, тесты Desktop, JS и Wasm, правила Gradle и повторное подключение. У `full` прямое использование Material 3 из приложения удалено. В `coexist` остаётся прежняя форма и добавляется «Имя устройства».
- `full-clone` и `coexist-clone` собираются после чистого клонирования с подмодулем. Два локальных источника Git проверяют, что доступная и отсутствующая ревизии различаются.
- Итог каждого шага находится в `results.json`, журналы в `logs/`. Для отрицательного шага ожидается ненулевой код. Подробная диагностика нарушений находится в `<режим>/build/aurora/policy/`. Снимки Desktop находятся в `<проект>/ui/build/login/`. При `--browser` отдельно проверяются обычный ввод и маска во вспомогательном редакторе Chromium. После обновления Compose повторите этот сценарий на JS и Wasm.

Для запуска APK укажите **отдельный одноразовый эмулятор**, его реальное имя AVD и серийный номер из `adb devices`. Скрипт проверяет имя и устанавливает три варианта одного приложения `example.login`.

```sh
python3 integration/test_android.py --emulator emulator-5554 --avd AuroraTest \
  build/aurora-verification/material build/aurora-verification/coexist build/aurora-verification/full
```

Снимки появятся в `<проект>/ui/build/android-login/`. Сборка APK без этого шага проверяет только компиляцию и упаковку. Проверки самой библиотеки приведены в [README](../README.md#verification).

### Визуальная проверка чата до и после переноса

[Сценарий парного сравнения](../shared/uikit/composer/agent-chat/visualTest/README.md#сравнение-двух-сборок-чата) воспроизводит одни и те же состояния в двух независимых сборках галереи. [Программа сравнения](compare_chat.py) проверяет границы элементов и каждый пиксель сцены на Desktop, JS и Wasm. Для определения регрессии переноса используйте исходную сборку `f8f5d37822785287c48446c1477d13863f4c73fa`. Для траекторий мыши, выделения текста и перехода к источнику запустите [сравнение интерактивных состояний](../shared/uikit/composer/agent-chat/visualTest/README.md#перенос-интерактивных-состояний). Отдельная проверка формы входа выше покрывает подключение приложения в режиме `coexist`.

## Обновление и доступность Git

1. Сохраните работу в именованной ветке Aurora. Перед переключением проверьте статус подмодуля. После успешных проверок создавайте локальный коммит только своих изменений библиотеки.
2. В приложении повторите `connect` с исходным режимом, проверьте `AGENTS.md`, ссылки на скиллы, версии и граф зависимостей. Для закрепления обновите Git-ссылку командой `git add vendor/aurora_compose`, затем проверьте `git diff --cached --submodule=log`. Правила коммитов приложения остаются у приложения.
3. Перед публикацией приложения проверьте, что другая машина сможет получить именно этот коммит. Из приложения выполните `python3 vendor/aurora_compose/integration/aurora.py availability`. Команда читает URL из `.gitmodules`. Для отдельного источника используйте `--remote URL`. Ошибка доступа означает, что доступность не подтверждена. Проверка локального источника подтверждает только локальное восстановление.

Локальная ветка сама по себе не делает коммит доступным на сервере. Если вместо публикации передан Git bundle, импортируйте его в локальный клон Aurora. Затем используйте временную настройку адреса для единственного подмодуля. В примере `aurora` — имя секции в `.gitmodules` приложения. Подставьте имя и путь своего клона. Остальные подмодули и отслеживаемый URL сохраняются.

```sh
git -C /path/to/aurora_compose bundle verify /path/to/aurora.bundle
git -C /path/to/aurora_compose fetch /path/to/aurora.bundle refs/heads/codex/uikit-integration:refs/heads/aurora-verified
git submodule init -- vendor/aurora_compose
git -c protocol.file.allow=always -c submodule.aurora.url=file:///path/to/aurora_compose \
  submodule update --init -- vendor/aurora_compose
git submodule status -- vendor/aurora_compose
```

Сверяйте `git -C vendor/aurora_compose rev-parse HEAD` с хешем из отчёта. Для отправки библиотеки на сервер, публикации приложения и создания PR требуется отдельное поручение.
