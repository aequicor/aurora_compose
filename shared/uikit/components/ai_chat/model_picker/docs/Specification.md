# Выбор модели

`AuroraModelPicker` нужен, когда у агента можно сменить движок, модель или уровень рассуждения. Нажмите нужное значение в шапке, чтобы открыть соответствующий шаг выпадающего меню. Шапка остаётся на месте и показывает последнюю подтверждённую конфигурацию. Для полного диалога с историей и полем ввода используйте [AuroraAgentChat](../../../../composer/agent-chat/docs/Specification.md). Он использует тот же [ModelWizard](../commonMain/ModelPicker.kt).

```kotlin
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import ru.aequicor.uikit.components.ai_chat.AuroraModelPicker
import ru.aequicor.uikit.chat.*

@Composable
fun ModelSettings() {
    val levels = listOf("Стандартное", "Расширенное")
    val models = listOf(
        ChatModel("fast", "Быстрая", levels),
        ChatModel("deep", "Подробная", levels),
    )
    val engines = listOf(
        ChatEngine("local", "Локальный", models),
        ChatEngine("remote", "Удалённый", models),
    )
    var applied by remember { mutableStateOf(ChatConfiguration("local", "fast", levels.first())) }
    AuroraModelPicker(ChatSettings(applied, engines), onApply = { applied = it })
}
```

Выберите «Локальный», затем «Удалённый», «Подробная» и «Расширенное». После последнего нажатия пример обновит `applied` и закроет меню. Чтобы сменить только уровень, нажмите «Расширенное» в шапке и выберите «Стандартное». Никаких сетевых действий пример не выполняет.

## Состав

[Строка выбора](../../items/model_option/docs/Specification.md) представляет один вариант на текущем шаге. Галочка отмечает значение, выбранное в черновике.

## MDL-01. Зависимые шаги и закреплённые параметры

[WizardHeader](../commonMain/WizardHeader.kt) строит кнопки по значениям `ChatSettings.applied`. [ModelWizard.choose](../commonMain/ModelPicker.kt) при выборе обновляет отдельный черновик. Варианты и их доступность проверяются по [ChatSettings.allows](../../../../composer/agent-chat/commonMain/ChatModel.kt). Передавайте устойчивые идентификаторы движков и моделей. Для уровней используются сами строки.

| Шаг | Выбор | Кнопка «Назад» |
| --- | --- | --- |
| 1. Движок | Заголовок показывает текущий движок. Выбор открывает список моделей и подбирает совместимое значение. Пустой список сообщает об отсутствии данных. | Закрывает меню. |
| 2. Модель | Под заголовком виден выбранный движок. При смене модели подбирается первый доступный уровень. Если та же модель поддерживает прежний уровень, он сохраняется. | Возвращает к движкам или закрывает меню при закреплённом движке. |
| 3. Уровень рассуждения | В заголовке видны движок и модель. Выбор нового уровня сразу отправляет конфигурацию. Повторный выбор уже применённого значения закрывает меню без повторной отправки. | Возвращает к моделям. При закреплённой модели возвращает к движкам либо закрывает меню. |

Шаги нумеруются по назначению, поэтому прямое открытие модели показывает «2 из 3». Отсутствие модели у выбранного движка даёт возможность вернуться к другому движку. Если степеней рассуждения нет или их определяет движок, на последнем шаге доступна явная кнопка «Применить». Она работает для изменённой допустимой конфигурации.

```kotlin
@Composable
fun FixedEngineWizardExample() {
    val models = listOf(
        ChatModel("small", "Базовая", provider = "Studio"),
        ChatModel("full", "Полная", provider = "Studio"),
    )
    val engines = listOf(ChatEngine("local", "Локальный", models))
    var applied by remember { mutableStateOf(ChatConfiguration("local", "small")) }
    AuroraModelPicker(
        settings = ChatSettings(applied, engines, fixedEngine = true),
        onApply = { applied = it },
        modifier = Modifier.width(320.dp),
    )
}
```

Нажмите «Studio · Базовая». Обе модели стоят под одним заголовком поставщика. Выберите «Полная». Пока не нажата кнопка «Применить», шапка показывает прежнюю модель. Поставщики группируют только соседние варианты с одним `provider`, порядок задаёт приложение.

В первом примере попробуйте по отдельности добавить к `ChatSettings` следующие параметры.

- `fixedEngine = true` скрывает кнопку движка. Выбор начинается с модели или уровня.
- `fixedModel = true` сохраняет идентификатор модели при смене движка и пропускает второй шаг. Движок без такой модели недоступен.
- `fixedReasoning = true` сохраняет уровень и исключает несовместимые модели. Вместо списка уровней появляется подтверждение.
- Если доступных параметров нет, [ChatSettings.parameters](../commonMain/ModelPicker.kt) возвращает пустой набор и шапка скрыта. При отсутствии текущего уровня шаг 3 после выбора модели привязывается к последней доступной кнопке.

Desktop-тесты [fixedFieldsSkipStepsAndProviderNamesStayVisible и noLevelsNeedExplicitApplyAndDiscardRestoresConfirmedValues](../desktopTest/ModelPickerTest.kt) проверяют пропуск шага, заголовок поставщика, отмену, явное применение касанием и переход от модели без уровней к модели с уровнями.

## MDL-02. Подтверждение и возврат фокуса

```kotlin
@Composable
fun ControlledModelSettings() {
    val engine = ChatEngine("local", "Локальный", listOf(
        ChatModel("quick", "Быстрая", listOf("Обычный", "Высокий")),
        ChatModel("full", "Подробная", listOf("Обычный", "Высокий")),
    ))
    var applied by remember { mutableStateOf(ChatConfiguration("local", "quick", "Обычный")) }
    var draft by remember { mutableStateOf(applied) }
    AuroraModelPicker(
        settings = ChatSettings(applied, listOf(engine)),
        onApply = { applied = it },
        draft = draft,
        onDraftChange = { draft = it },
        onDismiss = { draft = applied },
    )
}
```

Выберите «Подробная», затем нажмите Esc вместо выбора уровня. Пример возвращает черновик к подтверждённой конфигурации. При следующем открытии модели отмечена «Быстрая». Если убрать `draft` и `onDraftChange`, внутренний черновик при открытии инициализируется из `applied`. Передавая `draft`, обновляйте его через `onDraftChange`. Обработчик получает полную конфигурацию до перехода к следующему шагу или вызова `onApply`.

[WizardPopup](../commonMain/WizardPopup.kt) на каждом шаге запрашивает фокус на кнопке «Назад». Стрелки ↑ и ↓ переходят к предыдущему и следующему доступному действию. Tab и Shift+Tab используют обычный обход Compose, Enter и пробел активируют кнопку. Выбор обозначен заливкой, галочкой и состоянием `selected`. У фокуса клавиатуры действует индикация Aurora. Нажатие мышью, пером или касание не усиливают границу.

Нажатие снаружи и Esc закрывают всю последовательность без применения. Кнопка «Назад» и системный возврат Android через [WizardBackHandler](../androidMain/WizardBackHandler.android.kt) отступают на один доступный шаг. При закрытии [WizardHeader](../commonMain/WizardHeader.kt) запрашивает фокус исходной кнопки, если она сохранилась и доступна. Desktop-тест [directEntryBackAndEscapeRestoreOpener](../desktopTest/ModelPickerTest.kt) проверяет фактический фокус на «Назад», навигацию и возврат к кнопке уровня. [Проверка на Android](../../../../../../scripts/android-tests/agent_chat.py) открывает второй шаг, проверяет системный возврат к первому, закрытие по Escape и подтверждение уровня рассуждения.

### Системный возврат в окне приложения на Android

Если приложение хранит шаги в своём контроллере и показывает собственное окно выбора, подключите [`AuroraWizardBackHandler`](../androidMain/WizardBackHandler.android.kt) из Android-кода внутри фокусируемого `Popup`. Укажите `dismissOnBackPress = false`. Начиная с API 33 обработчик подписывается на диспетчер окна, использует актуальный обработчик шага и отписывается при закрытии. На более ранних версиях сохраняется обработка `Key.Back` на содержимом окна. Встроенный `AuroraModelPicker` регистрирует обработчик сам.

Кнопка «Назад» и жест возврата на первом шаге закрывают меню даже при отсутствии настроенных движков. На следующем шаге они возвращают к предыдущему доступному шагу. Клик вне окна и Esc закрывают всю последовательность. Черновик остаётся в чате. При повторном открытии один жест даёт ровно один переход.

## MDL-03. Загрузка, отказ и повтор

```kotlin
@Composable
fun ModelSettingsTransport() {
    val engine = ChatEngine("local", "Локальный", listOf(
        ChatModel("fast", "Быстрая", listOf("Обычный", "Высокий")),
    ))
    var applied by remember { mutableStateOf(ChatConfiguration("local", "fast", "Обычный")) }
    var pending by remember { mutableStateOf<ChatConfiguration?>(null) }
    var error by remember { mutableStateOf<String?>("Не удалось загрузить параметры") }
    var failOnce by remember { mutableStateOf(true) }
    LaunchedEffect(pending) {
        val request = pending ?: return@LaunchedEffect
        delay(700)
        if (failOnce) {
            failOnce = false
            error = "Изменение отклонено"
        } else {
            applied = request
        }
        pending = null
    }
    AuroraModelPicker(
        settings = ChatSettings(applied, listOf(engine), pending = pending, error = error),
        onRetryLoad = { error = null },
        onApply = { error = null; pending = it },
    )
}
```

1. Откройте уровень. Первый отказ относится к загрузке. Нажмите «Повторить», чтобы вызвать `onRetryLoad` и получить варианты. Для проверки длительной загрузки добавьте `loading = true` в `ChatSettings`. Замените его на `false`, когда данные станут доступны.
2. Выберите «Высокий». Пример сохраняет запрос в `pending` и через 700 мс имитирует отказ. Во время применения шапка не меняется, повторная отправка, возврат и закрытие заблокированы. [wizardLoading](../../../../motion/motion/commonMain/chat/WizardMotion.kt) добавляет индикатор после 400 мс ожидания. При нулевой длительности `Aurora.motion.normal` перелив отключён.
3. При отказе остаются черновик, сообщение и повтор. Повтор применения снова вызывает `onApply` с отклонённым значением. Вторая попытка обновит `applied` и очистит `pending`. Меню закроется, когда подтверждённое значение совпадёт с отправленным и ошибка исчезнет.

Пока выполняется запрос агента, задайте `idle = false`. Кнопки становятся недоступными. В составе чата [ChatSettingsPanel](../../../../composer/agent-chat/commonMain/ChatSettingsPanel.kt) направляет действия в [AgentChatState.configure](../../../../composer/agent-chat/commonMain/AgentChatState.kt), а результат возвращается через `settingsApplied` с идентификатором той же попытки. Обновление списка возвращается через `settingsLoaded`. Запоздавшее подтверждение другой попытки не заменяет настройки.

Desktop-тесты [dependentOptionsApplyAndWaitForAcknowledgment и loadAndApplyFailuresDispatchSeparateRetriesAndFixedReasoningSurvivesEngineChange](../desktopTest/ModelPickerTest.kt) проверяют прежнее подтверждённое значение во время ожидания, блокировку повторной отправки, независимые обработчики повторов и сохранение закреплённого уровня.

В примере `ModelSettingsTransport` после первого отказа нажмите «Назад» и выберите модель заново. [ModelWizard.discardAttempt](../commonMain/ModelPicker.kt) убирает повтор отклонённой конфигурации. Если закрыть меню после отказа, при следующем открытии доступны варианты. Отдельный [desktop-тест backAfterRejectionCannotApplyTheAbandonedDraft](../desktopTest/ModelPickerTest.kt) проверяет две разные отправки, возврат управляемого черновика к `applied` и отсутствие ложной ошибки загрузки. Передавайте `loading = true` при начале новой загрузки и очищайте прежнюю ошибку.

Когда загрузка заменяет строку повтора, [WizardPopup](../commonMain/WizardPopup.kt) повторно запрашивает фокус на «Назад». Если во время выбора движка или модели приложение закрепит этот параметр, меню закроется. [Desktop-тест keyboardSurvivesLoadingAndRemovalOfTheActiveStep](../desktopTest/ModelPickerTest.kt) проверяет фокус при повторе загрузки с клавиатуры, переход к варианту стрелкой и закрытие при закреплении движка.

Чтобы переключать самостоятельный пример между диалогами, поместите вызов `ModelSettings()` в `key(chatId) { ModelSettings() }` и передавайте идентификатор открытого чата. Храните управляемый черновик отдельно для каждого диалога. В [AuroraAgentChat](../../../../composer/agent-chat/commonMain/AgentChat.kt) область состояния уже привязана к экземпляру `AgentChatState` через `key(state)`. [Desktop-тест switchingChatsDiscardsTheOpenDraftEvenWithIdenticalCatalogs](../desktopTest/ModelPickerTest.kt) переключает два диалога с одинаковыми настройками и проверяет, что меню закрыто, черновик сброшен и ни один диалог не отправил запрос на применение.

## Размеры и размещение

В первом примере добавьте `modifier = Modifier.width(320.dp)`. [ParameterLayout](../commonMain/WizardHeader.kt) сначала выделяет место коротким значениям. При доступной ширине панели меньше 280 dp используются шрифт `caption`, стрелки 10 dp и уменьшенные отступы. В коротком наборе «AI Studio · Aurora · Обычный» видны все три кнопки даже в узкой галерее. Длинные подписи ограничены 220 dp. При нехватке места ряд прокручивается горизонтально. Наведение на сокращённую подпись показывает полное значение. При открытии меню подсказка скрывается. На сенсорном устройстве ряд прокручивается без вертикальных разделителей, кнопки и строки имеют высоту от 48 dp.

| Часть | Размеры при стандартной теме |
| --- | --- |
| Шапка | Высота от 32 dp. По краям 16 dp, между подписью и стрелкой 6 dp, стрелка 14 dp. Разделители 1 × 16 dp. |
| Меню | Зазор 4 dp. Минимальная ширина равна видимой ширине шапки до 320 dp, ограничена окном. Длинный текст расширяет меню до 480 dp. Высота до 420 dp в доступной области. |
| Заголовок и варианты | Заголовок от 56 dp. Строка от 40 dp, внутри по 16 dp с боков и 6 dp по вертикали. Длинные названия переносятся. Прокручивается список вариантов. В низком окне длинный заголовок прокручивается отдельно, чтобы оставить место для выбора. |

[MenuPosition](../commonMain/WizardPopup.kt) выравнивает меню по текущему сегменту и удерживает его у шапки в пределах окна. При недостатке высоты снизу выбирается верхняя сторона, если там больше места. Фон самостоятельной шапки использует цвет панели с непрозрачностью 72 %. В [AgentBar](../../../../composer/agent-chat/commonMain/Composer.kt) заливка сплошная, чтобы история не просвечивала. Цвета, формы, интервалы и типографика наследуются из темы.

В первом примере замените название движка «Локальный» длинной строкой и откройте модель в окне 320 × 200 dp. [Desktop-тест longSubtitleLeavesRoomForOptionsInShortWindow](../desktopTest/ModelPickerTest.kt) проверяет видимость и выбор первой модели касанием, видимость первого уровня и возврат фокуса после Esc.

Сравнение с нативными параметрами AI Studio воспроизводит [WizardCaptureTest](../../../../composer/agent-chat/desktopTest/WizardCaptureTest.kt). Контрольные состояния включают наведение, три шага, возврат и применение. [Проверка геометрии](../../../../composer/agent-chat/visualTest/wizard.py) сопоставляет текст, заливки и элементы управления по кадрам. Независимость двух шапок и внешнего действия проверяет [closedAnchorsDoNotInterceptKeysOrClicksBetweenPickers](../desktopTest/ModelPickerTest.kt).

## Публичный API

[AuroraModelPicker(settings, onApply, onDismiss, onRetryLoad, modifier, idle, draft, onDraftChange)](../commonMain/ModelPicker.kt)

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `settings` | Подтверждённая конфигурация, доступные варианты, закрепления, загрузка, ошибка и ожидающий запрос | `ChatSettings` | Да | — |
| `onApply` | Получает новую допустимую конфигурацию или повтор отклонённого запроса | `(ChatConfiguration) -> Unit` | Да | — |
| `onDismiss` | Уведомляет о закрытии меню после отмены или подтверждения | `() -> Unit` | Нет | `{}` |
| `onRetryLoad` | Запрашивает повтор загрузки каталога | `() -> Unit` | Нет | `{}` |
| `modifier` | Внешнее размещение и ограничения шапки | `Modifier` | Нет | `Modifier` |
| `idle` | Разрешает изменение параметров, когда агент свободен | `Boolean` | Нет | `true` |
| `draft` | Контролируемый черновик. При `null` выбор хранится в компоненте | `ChatConfiguration?` | Нет | `null` |
| `onDraftChange` | Получает обновлённую конфигурацию после выбора отдельного параметра | `(ChatConfiguration) -> Unit` | Нет | `{}` |
