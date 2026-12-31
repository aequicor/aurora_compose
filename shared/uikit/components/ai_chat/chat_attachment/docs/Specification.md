# Вложение чата

`AuroraChatAttachment` показывает один файл в черновике, сообщении или результате инструмента. Используйте карточку, когда приложение уже располагает [ChatFile](../../../../composer/agent-chat/commonMain/ChatFiles.kt) и решает, где показать содержимое. Для импорта с проверкой и редактором изображений используйте [редактор запроса](../../prompt_composer/docs/Specification.md).

```kotlin
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.dp
import ru.aequicor.uikit.components.ai_chat.*
import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.AuroraButton
import ru.aequicor.uikit.motion.smoothContentSize

@Composable
fun TextAttachmentExample() {
    val file = remember { ChatFile("log", "build.log", "text/plain", "OK".encodeToByteArray()) }
    var open by remember { mutableStateOf(false) }
    Column(Modifier.smoothContentSize()) {
        AuroraChatAttachment(file, onOpen = { open = !open })
        if (open) BasicText(file.bytes?.decodeToString().orEmpty())
    }
}
```

Нажмите имя. Под карточкой появится `OK`, при следующем нажатии текст скроется. Это поведение примера. [AuroraChatAttachment](../commonMain/AuroraChatAttachment.kt) передаёт тот же объект владельцу, не открывает системное приложение самостоятельно и не меняет список. [FileTile](../../../../composer/agent-chat/commonMain/files/Attachments.kt) полного чата подключает к этому же вызову диалог просмотра или правки.

## Состав

[Меню действий](../../message_actions/docs/Specification.md) собирает доступные команды для файла. Например, если передать `onSave`, в меню появится команда сохранения.

## ATT-01. Проверка и удаление из черновика

```kotlin
@Composable
fun DraftAttachmentExample() {
    var file by remember { mutableStateOf(ChatFile("image", "scan.jpg", "image/png", size = 8192)) }
    var present by remember { mutableStateOf(true) }
    Column(Modifier.width(320.dp).smoothContentSize()) {
        if (present) {
            AuroraChatAttachment(
                file = file,
                onOpen = { file = it.copy(name = "scan.png") },
                capabilities = ChatCapabilities(maxFileBytes = 16384),
                onRemove = { present = false },
            )
        } else {
            AuroraButton("Вернуть скан", { present = true })
        }
    }
}
```

1. `onRemove` включает режим черновика. Видны заливка и крестик. В примере расширение не соответствует MIME, поэтому появляется причина ошибки. Нажмите имя или выберите правку в меню. Обработчик исправит имя и ошибка исчезнет. Уменьшите `maxFileBytes` до `4096` для проверки ограничения размера.
2. Нажмите крестик. Карточка исчезнет после изменения `present`. Если вместо этого записать событие в журнал, она останется на экране. Так владелец может дождаться подтверждения пользователя. После удаления прикладной код решает, куда перевести фокус.
3. Уберите `onRemove`. Карточка отображает сообщение, поля черновика не проверяются. Ошибка передачи `file.error` видна в обоих режимах и имеет приоритет над локальной проверкой.

[ChatFile.issue](../../../../composer/agent-chat/commonMain/ChatFiles.kt) возвращает первое нарушение в порядке `Name`, `Extension`, `Type`, `Size`, `MissingLink`. Проверяются имя без разделителей пути и управляющих символов, расширение для известного изображения, разрешённые MIME, предельный размер и возможность передать ссылку при отложенном чтении. Кнопка удаления не удаляет файл с диска. Desktop-тест [draftCallbacksDoNotMutateTheFile](../desktopTest/ChatAttachmentTest.kt) сверяет переданные идентификаторы и наличие карточки после запроса удаления.

При проверке размера учитывается большее из двух значений, указанный размер и фактическая длина массива. Это важно после `copy(bytes = …)`, когда в `size` остаётся прежнее значение. Если уменьшили файл, обновите и `size`. Для проверки MIME попробуйте `Image/PNG; charset=binary` и `allowedMimeTypes = setOf("image/*")`. Тип и подтип сравниваются без учёта регистра. Параметры после точки с запятой не мешают совпадению с базовым типом. Пустой или пробельный `originalUri` не подходит для отложенного чтения. Если приложение разрешает ссылку по идентификатору, передайте `originalUri = null` и `canLink = true`. [payloadAndMimeParametersCannotBypassFileRules](../desktopTest/ChatAttachmentTest.kt) проверяет расширение, предел размера и обязательную ссылку.

При выборе файла в [редакторе запроса](../../prompt_composer/docs/Specification.md) нажмите «Прикрепить» и выберите источник. Пока открыт выбор, повторный импорт недоступен. Если размер уже известен и превышает `maxFileBytes`, [AttachmentDialogs](../../../../composer/agent-chat/commonMain/files/Attachments.kt) показывает ошибку без чтения содержимого. Для документа с доступной ссылкой включите отложенное чтение во время загрузки, затем выключите. Подтверждение дождётся нового чтения. Запоздалые данные первого запроса отбрасываются. Изображение по ссылке может читаться для миниатюры и редактирования. Desktop-тесты [importMenuDisablesWhileBusyAndOversizedFilesSkipReading](../desktopTest/ChatAttachmentTest.kt) и [cancelledReaderCannotOverwriteASecondReadOfTheSameFile](../desktopTest/ChatAttachmentTest.kt) проверяют эти сценарии с подменным источником.

## ATT-02. Действия сообщения

```kotlin
@Composable
fun ResultAttachmentExample() {
    val file = ChatFile("report", "report.pdf", "application/pdf", size = 4096)
    var action by remember { mutableStateOf("") }
    Column(Modifier.smoothContentSize()) {
        AuroraChatAttachment(
            file = file,
            onOpen = { action = "Просмотр " + it.name },
            result = true,
            onAttachAgain = { action = "Прикрепить " + it.name },
            onSave = { action = "Сохранить " + it.name },
            onOpenExternal = { action = "Открыть " + it.name },
        )
        BasicText(action)
    }
}
```

Нажмите глаз, затем сохранение. Под карточкой меняется подпись последнего действия. В этом примере операции только регистрируются. Для сохранения владелец запускает доступный обработчик [ChatFileAccess.save](../../../../composer/agent-chat/commonMain/ChatFiles.kt) в области приложения. Кнопки быстрого доступа отображаются только при `result = true` в сообщении без сенсорной раскладки. На сенсорном экране просмотр доступен по имени, сохранение в меню. Черновик имеет приоритет над `result`.

| Условие в [AuroraChatAttachment](../commonMain/AuroraChatAttachment.kt) | Действие |
| --- | --- |
| Задан `onRemove` | Правка вызывает тот же `onOpen`, что и имя. |
| Сообщение, разрешены вложения и задан `onAttachAgain` | Повторное прикрепление передаёт исходный файл. В чате дочернего агента [FileTile](../../../../composer/agent-chat/commonMain/files/Attachments.kt) не передаёт этот обработчик. |
| Есть байты текста | Копирование декодирует текст в системный буфер. `onCopy` не вызывается. Для остальных файлов пункт зависит от `onCopy`. |
| Задан `onSave` | Сохранение доступно в меню, а у результата также на отдельной кнопке в настольной раскладке. |
| Заданы непустой `originalUri` и `onReveal` | Доступно расположение оригинала. |
| Задан `onOpenExternal` | Меню предлагает открыть файл во внешнем приложении. |

Если нет ни одного действия, меню скрыто. Проверьте это на PDF из примера, убрав три необязательных обработчика. При исчезновении последнего пункта открытая панель завершает выход без повторной активации.

[ActionMenu](../../message_actions/commonMain/AuroraMessageActions.kt) открывается по нажатию кнопки меню. Tab и Shift+Tab перемещают фокус. В меню ↑ и ↓ обходят пункты циклически, Home и End выбирают первый и последний. Enter, Enter цифрового блока или пробел закрывают меню и вызывают выбранную операцию, не ожидая окончания анимации. Esc запрашивает фокус кнопки. Нажатие снаружи закрывает панель без принудительного возврата. [ChatPopupPosition](../../../../composer/agent-chat/commonMain/ChatControls.kt) размещает меню под кнопкой с зазором 4 dp, при нехватке места над кнопкой и с ограничением по окну. Desktop-тест [menuAndShortcutsFollowAvailableOperations](../desktopTest/ChatAttachmentTest.kt) проверяет быстрые действия, Esc, фокус и исчезновение недоступного меню.

## ATT-03. Размер и движение

Повторите пример черновика с длинным именем. [Карточка](../commonMain/AuroraChatAttachment.kt) заполняет доступную ширину. После выделения места кнопкам имя переносится в оставшейся части. Внешние отступы контролирует владелец. Область открытия начинается у края карточки. До значка и между значком и текстом по 8 dp. Перед группой кнопок и после неё по 4 dp, над именем и под размером по 6 dp. Меню и удаление занимают по 32 dp или 48 dp на сенсорном устройстве. Высоту определяет самая высокая часть строки плюс ошибка и повтор при наличии.

В черновике наведите указатель на имя. Заливка доходит до скруглённого края, а кнопки меню и удаления реагируют отдельно. Переведите указатель на меню, затем за пределы карточки. [Тесты draftActions и draftInComposer](../desktopTest/ChatAttachmentInteractionTest.kt) проверяют цвет у края, переход фокуса и удаление в обеих темах на Desktop. В редакторе запроса нажмите на файл или выберите его клавишей Enter. Удаление доступно в открывшемся диалоге.

[rememberImage](../../../../composer/agent-chat/commonMain/files/Attachments.kt) предпочитает `preview`. Для изображения с байтами миниатюра декодируется в фоне. До готовности или при сбое виден значок 24 dp. Миниатюра занимает 40 dp, обрезана по центру и наследует малую форму Aurora. В диалоге просмотра имя длиннее 48 символов или с управляющими символами переносится из заголовка в прокручиваемую область, чтобы оставить место для кнопок.

[promptResize и promptTint](../../../../motion/motion/commonMain/chat/PromptMotion.kt) перенаправляют изменение размера и заливки при смене состояния, в том числе на промежуточном кадре. Для уменьшения движения передайте родительской теме `motion = AuroraMotion(normal = Duration.ZERO, fast = Duration.ZERO)` с импортами `ru.aequicor.uikit.tokens.AuroraMotion` и `kotlin.time.Duration`. При повторе из следующего примера размер самой карточки меняется сразу. Внешняя колонка первого примера имеет собственный переход. Темы меняют фон, цвета текста и ошибки. Клик или касание не усиливают границу.

## ATT-04. Повтор после ошибки

```kotlin
@Composable
fun RetryAttachmentExample() {
    var file by remember {
        mutableStateOf(ChatFile("data", "data.csv", "text/csv", size = 3072,
            error = "Нет связи", retryAllowed = true))
    }
    AuroraChatAttachment(
        file = file,
        onOpen = { file = it.copy(progress = null) },
        onRetry = { file = it.copy(error = null, progress = .75f) },
    )
}
```

Нажмите «Повторить». Сообщение исчезает, появляется 75 %. Нажмите имя, чтобы имитировать завершение и увидеть 3.0 KiB. При `progress = -1f`, `NaN` или бесконечности видна загрузка без процента. Положительная доля ограничивается единицей и переводится в целый процент без округления вверх. Если прогресса нет, приоритет получает `deferred`, затем известный размер или подпись об отсутствии данных. [fileSize](../../../../composer/agent-chat/commonMain/files/Attachments.kt) использует B, KiB и MiB.

Отрицательный размер при отсутствии байтов считается неизвестным. Во время загрузки основная кнопка сообщает долю через `ProgressBarRangeInfo`. Если она неизвестна, используется `Indeterminate`. После загрузки диапазон исчезает. [progressAndFileActionsIdentifyTheCurrentFile](../desktopTest/ChatAttachmentTest.kt) проверяет семантику, длинное имя и размер вплоть до `Long.MAX_VALUE` при ширине 320 dp на Desktop.

Ошибка имеет семантику ошибки и `LiveRegionMode.Polite`. Вместо пустой строки ошибки появляется локализованное сообщение. Имя доступно на основной кнопке, удаление, меню, повтор и быстрые действия дополнены именем файла. Установите `retryAllowed = false` или удалите `onRetry`. В обоих случаях остаётся только ошибка. [draftCallbacksDoNotMutateTheFile](../desktopTest/ChatAttachmentTest.kt) проверяет смену подписи, уменьшение высоты и вызов повтора касанием. Поведение нативного буфера и чтения изображений описано по исходникам. Примеры не обращаются к файловой системе.

## Публичный API

[AuroraChatAttachment(file, onOpen, modifier, capabilities, result, onRemove, onRetry, onAttachAgain, onCopy, onSave, onReveal, onOpenExternal)](../commonMain/AuroraChatAttachment.kt)

| Параметр | Назначение | Тип Kotlin | Обязателен | По умолчанию |
| --- | --- | --- | --- | --- |
| `file` | Текущие данные, идентификатор, прогресс, ошибка и содержимое | `ChatFile` | Да | — |
| `onOpen` | Нажатие на имя, быстрый просмотр или правка | `(ChatFile) -> Unit` | Да | — |
| `modifier` | Ограничения и внешнее оформление | `Modifier` | Нет | `Modifier` |
| `capabilities` | Ограничения черновика и повторного прикрепления | `ChatCapabilities` | Нет | `ChatCapabilities()` |
| `result` | Быстрые действия результата на компьютере | `Boolean` | Нет | `false` |
| `onRemove` | Включение черновика и запрос удаления | `((ChatFile) -> Unit)?` | Нет | `null` |
| `onRetry` | Повтор при ошибке и разрешении | `((ChatFile) -> Unit)?` | Нет | `null` |
| `onAttachAgain` | Повторное вложение из сообщения | `((ChatFile) -> Unit)?` | Нет | `null` |
| `onCopy` | Копирование при отсутствии доступных текстовых байтов | `((ChatFile) -> Unit)?` | Нет | `null` |
| `onSave` | Сохранение копии | `((ChatFile) -> Unit)?` | Нет | `null` |
| `onReveal` | Показ исходного расположения | `((ChatFile) -> Unit)?` | Нет | `null` |
| `onOpenExternal` | Внешнее открытие через меню | `((ChatFile) -> Unit)?` | Нет | `null` |
