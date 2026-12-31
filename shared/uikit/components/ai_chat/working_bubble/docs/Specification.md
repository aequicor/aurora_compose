# Кнопка возврата в конец

Пока читатель листает ранние сообщения, [AuroraWorkingBubble](../commonMain/AuroraWorkingBubble.kt) даёт вернуться к последней реплике. Поместите кнопку поверх списка с `reverseLayout = true`, где индекс 0 соответствует последнему сообщению.

```kotlin
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import ru.aequicor.uikit.components.ai_chat.AuroraWorkingBubble

@Composable
fun ReturnToLatest(history: LazyListState) {
    val scope = rememberCoroutineScope()
    if (history.canScrollBackward) {
        AuroraWorkingBubble(onClick = { scope.launch { history.animateScrollToItem(0) } })
    }
}
```

## BUB-01. Чтение истории

Прокрутите [агентский чат](../../../../composer/agent-chat/docs/Specification.md) вверх. В [Transcript](../../../../composer/agent-chat/commonMain/AgentChat.kt) кнопка появляется у края рядом с редактором или над ним по центру, когда места сбоку мало. При наведении или фокусе плашка с точками сужается с 40 до 32 dp. Нажать можно и на её исходные края. При уходе указателя плашка раскрывается обратно. На сенсорных экранах цель занимает 48 × 48 dp.

[workingBubbleMotion](../../../../motion/motion/commonMain/chat/WorkingBubbleMotion.kt) поднимает точки по очереди. При нулевой длительности движения точки неподвижны. В чате точки видны только во время работы открытого агента или субагента. Когда работа заканчивается, стрелка появляется сразу, даже если указатель находится вне кнопки. Чтобы повторить это в примере, передайте `showArrow = !working`, где `working` отражает выполнение запроса.

## BUB-02. Возврат

Нажмите на точки или стрелку. Чат освобождает привязку к раскрытому блоку и [плавно прокручивает ленту](../../../../motion/motion/commonMain/chat/WorkingBubbleMotion.kt) к последней реплике. В чате переход длится примерно на 30% дольше стандартного вызова из примера и плавно замедляется в конце. Ручная прокрутка прерывает движение. Слежение за ответом возобновляется по достижении конца. При отключённом движении чат переходит в конец сразу.

[ChatTailVisualTest.returnFromHistory](../../../../composer/agent-chat/desktopTest/ChatTailVisualTest.kt) проверяет размещение и появление последнего сообщения на Desktop. В примере выше видимость определяет сам список. Tab и Shift+Tab перемещают фокус, Enter и пробел активируют кнопку. При `enabled = false` кнопка недоступна. Кнопка самостоятельно не запрашивает фокус редактора.

## API

[AuroraWorkingBubble](../commonMain/AuroraWorkingBubble.kt)

| Параметр | Тип | По умолчанию | Назначение |
|---|---|---|---|
| onClick | `() -> Unit` | Обязателен | Вызывается при активации без ожидания конца анимации. Прокруткой распоряжается вызывающий код. |
| modifier | `Modifier` | `Modifier` | Размещение области нажатия. |
| label | `String` | `S.ChatToTail.text` | Доступное имя кнопки. |
| showArrow | `Boolean` | `false` | Сохранять стрелку после ухода указателя. |
| enabled | `Boolean` | `true` | Разрешить взаимодействие. |
