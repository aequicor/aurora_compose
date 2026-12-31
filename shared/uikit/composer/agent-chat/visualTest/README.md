# Проверка отрисовки чата

Запускайте команды из корня Aurora. Скриншоты и CSV попадают в `desktopApp/build/visual-gate/agent-chat/`. Для проверок Python нужны NumPy и Pillow. Для Web установите зависимости проекта и Chromium для Playwright. Проверки работают в отдельных процессах без взаимодействия с пользовательскими окнами.

## Быстрая проверка однотонности в Windows

В PowerShell из каталога проекта с настроенными JDK и Android SDK выполните следующие команды.

```powershell
$env:AURORA_CHAT_CAPTURE = 'win'
.\gradlew.bat :desktopApp:test --tests '*FloatingIslandsTest' --tests '*FractionalIslandTest' --rerun
python shared/uikit/composer/agent-chat/visualTest/islands.py --pass-id win
python shared/uikit/composer/agent-chat/visualTest/island_edges.py --pass-id win
Remove-Item Env:AURORA_CHAT_CAPTURE
```

`FloatingIslandsTest` снимает реальную сцену Compose при 100% и 200%. Проверяются обе палитры, обе яркости, наведение, раскрытое меню, заполнение и фокус. `FractionalIslandTest` дополнительно проверяет 125%, 150% и 175%, мышь, Tab, Shift+Tab, изменённые интервалы, скругления и сокращение движения. Проверка заливки в Kotlin сравнивает пиксели с цветом из темы без допуска. Она не зависит от рендеринга шрифтов на конкретной ОС.

`islands.py` сверяет текст, иконки, разделители, расстояния и меню с измерениями до исправления из `island-geometry.json`. Сплошная заливка задаётся соответствующим цветом Aurora. `island_edges.py` по пикселям проверяет внутреннюю границу, форму углов, толщину постоянного края и убывание внешней тени. Отсутствие метрики или превышение допуска даёт код 1. На другой платформе возможно отличие сглаживания шрифта, которое отдельно отражается в CSV.

## Эталон сообщений Heartbeat-v2

`capture_reference.py` извлекает зафиксированную ревизию из локального репозитория во временную папку и запускает там [нативную проверку](ChatReferenceCaptureTest.kt.in). Исходники Heartbeat остаются без изменений. Нужны Git, tar, доступные Gradle-зависимости и `ANDROID_HOME`. При несовпадении SHA-256 проверка прерывается. В `heartbeat.json` указан основной эталон с Golos Text. Флаг `--legacy` относится к архивным снимкам с системным шрифтом.

```sh
testdir=shared/uikit/composer/agent-chat/visualTest
python3 "$testdir/capture_reference.py" ../Heartbeat-v2
AURORA_CHAT_CAPTURE=local ./gradlew :desktopApp:test --tests '*HeartbeatMessageCaptureTest' --tests '*FloatingIslandsTest' --tests '*FractionalIslandTest' --rerun
python3 "$testdir/check.py" --pass-id local
python3 "$testdir/islands.py" --pass-id local
python3 "$testdir/island_edges.py" --pass-id local
```

В проверке сообщений фон заменён на однотонный маркер для измерения внешнего контура. Снимки не растягиваются. Вся группа реплик совмещается одним переносом. Измеряются строки, часы, интервалы, края, фон и кнопка меню. Толщина прямых штрихов вычисляется по поперечным сечениям с учётом сглаживания.

## Веб и Android

```sh
./gradlew :webApp:jsBrowserDistribution :webApp:wasmJsBrowserDistribution :androidApp:assembleDebug
node scripts/web-tests/smoke.mjs webApp/build/dist/wasmJs/productionExecutable
node scripts/web-tests/agent-chat.mjs
for target in js wasmJs; do
  node scripts/web-tests/chat-islands.mjs "$target" local
  python3 "$testdir/islands.py" --pass-id local --web "$target"
  python3 "$testdir/island_edges.py" --pass-id local --web "$target"
done
```

В Chromium выставляются 100%, `deviceScaleFactor = 1`, светлый режим и выбранная палитра. Проверка сохраняет PNG, границы DOM, вычисленные стили и доступные семейства шрифтов. Compose отрисовывает текст на Canvas. Стили невидимых узлов доступности не описывают видимые глифы, поэтому фактические габариты и толщины проверяются по PNG.

Для Android используйте отдельный эмулятор с установленной отладочной сборкой и русской галереей в портретной ориентации. Задайте `ANDROID_SERIAL` равным его идентификатору и выполните `python3 scripts/android-tests/agent_chat.py`. Скрипт отклоняет физические устройства.

## Контроль измерителя

Сравнение с самим собой должно вернуть 0. Проверка со сдвигом строки на 5 px должна вернуть 1.

```sh
python3 "$testdir/check.py" --pass-id self --self
python3 "$testdir/check.py" --pass-id distort --distort
python3 "$testdir/islands.py" --pass-id local --control self
python3 "$testdir/islands.py" --pass-id local --control shift
```

Четыре исходных снимка полос на Windows задают композицию и характер дефекта. Размеры и SHA-256 записаны в `islands.json`. Для повторной проверки оригиналов поместите их по ключам этого файла в `desktopApp/build/visual-gate/agent-chat/islands/` и добавьте `--sources`. Например, файл с ключом `mono-settings` сохраняется как `mono-settings.png`. Геометрические и цветовые проверки используют сохранённые замеры даже без исходных PNG. Сравнительные карты панелей также требуют полных исходных кадров прохода 0, которые были сняты до правки.

## Покадровая проверка «Хода работы»

`WorkHistoryFramesTest` сравнивает траекторию и пиксели предыдущего сообщения во время нажатия, открытия, закрытия и ухода мыши. Проверяются пять расположений в ленте. Обычный запуск проверяет пиксели без сохранения больших изображений. Для записи полных кадров установите `AURORA_HISTORY_CAPTURE`. Значение переменной служит именем папки в `desktopApp/build/visual-gate/chat-flicker`.

```sh
AURORA_HISTORY_CAPTURE=local ./gradlew :desktopApp:test --tests '*WorkHistoryFramesTest' --tests '*MessageActionsTest' --tests '*DisclosureAnchorTest' --rerun
python3 shared/uikit/composer/agent-chat/visualTest/history_frames.py --pass-id local
node scripts/web-tests/message-actions.mjs
python3 scripts/android-tests/message_actions.py
```

Тест `history_frames.py` сравнивает фактическую заливку и штрихи, перекрытие сообщения заголовком и непрерывность затухания. Допуск геометрии 1 px, неподвижного цвета — 3 уровня RGB. В «Ходе работы» допускается естественное изменение цвета до 36 уровней за кадр при затухании. В файле `measurements.csv` записываются 60 метрик. Добавьте `--control` к вызову Python со снимками, чтобы имитировать вспышку в одном кадре. Координаты при этом сохраняются. Ожидаемый код выхода такого запуска равен 1.

Для браузера нужны собранные JS и Wasm и установленный Playwright. Сценарий подменяет запись в буфер только в отдельной тестовой вкладке. Для Android нужен выделенный эмулятор с `ANDROID_SERIAL`, установленной отладочной сборкой и русской локалью.

## Проверка наведения

Для сравнения нужен локальный Heartbeat-v2 с ревизией `ab60c260bb0aa22a4f57c030a5e0c6f4d03cce47`, а также Python с Pillow и NumPy. Каталог сравнения — `desktopApp/build/visual-gate/chat-hover`. Снимки создаются в отдельных тестовых окнах Compose размером 976 × 680 с плотностью 1 и светлой темой. Для повторного запуска задайте новое значение `pass_id`. Для работы без сети после заполнения кеша Gradle добавьте `--offline` к команде съёмки эталона и к Gradle.

```sh
testdir=shared/uikit/composer/agent-chat/visualTest
pass_id=local
python3 "$testdir/capture_reference.py" ../Heartbeat-v2 --hover
AURORA_HOVER_CAPTURE="$pass_id" ./gradlew :desktopApp:test --rerun \
  --tests '*MessageHoverCaptureTest' --tests '*MessageHoverTest'
python3 "$testdir/hover.py" --pass-id "$pass_id"
python3 "$testdir/hover.py" --pass-id "$pass_id" --control self
python3 "$testdir/hover.py" --pass-id "$pass_id" --control shift
```

Проверка сверяет SHA-256 всех 178 эталонных PNG и шести файлов времени. Для короткого и длинного ответов, исходящего сообщения, инструментов, контекстного меню и ссылки сравниваются временные метки, области кнопки и панели, заливки и контраст, размеры и штрихи текста, направление стрелки и положение маркеров. Угол определяется по главной оси пикселей стрелки. Момент появления проверяется отдельно от размеров кнопки. Одиночная точка сглаживания не считается двумерной областью кнопки. Её цвет входит в проверку затухания.

`measurements.csv` содержит каждое измерение, отклонение, допуск и результат. Время и наличие элемента должны совпадать. Допуски составляют 1 px для прямоугольников, 0,25 px для штрихов, 1° для угла и 3 уровня на канал RGB для точек цвета. Отсутствие ожидаемого измерения или выход за допуск возвращает код 1. Вариант `self` должен вернуть 0. Вариант `shift` сдвигает заголовок на 5 px в одном кадре и должен вернуть 1. На картах `*-diff.png` красным показана тройная максимальная разница каналов в области ленты, включая различия сглаживания.

Следующие команды проверяют мышь, фокус, переход в меню, возврат изображения после закрытия, подсказки и действия на сенсорном экране. Для Android используйте отдельный работающий эмулятор с установленным APK и переменной `ANDROID_SERIAL`. Тесты в браузере запускаются при 100% после сборки JS и Wasm.

```sh
node scripts/web-tests/chat-hover.mjs
node scripts/web-tests/chat-pointer.mjs js
node scripts/web-tests/chat-pointer.mjs wasmJs
node scripts/web-tests/message-actions.mjs
python3 scripts/android-tests/message_actions.py
```

Для обновления четырёх раскадровок в обеих палитрах запустите `AURORA_RECORD=1 ./gradlew :desktopApp:test --tests '*AgentChatRecordingTest'`. Затем пересоберите песочницу, чтобы она включила обновлённые кадры.

## Пара реплик и сворачивание

У одиночного ответа нет предыдущей строки. Поэтому статичная проверка и траектория одного меню дополняются [проверкой пары](paired.py). В одной системе координат видны вопрос, ответ, заголовок, маркеры, бейдж и соседние строки. Эталон содержит 363 PNG и три файла времени для основных траекторий. Ещё 38 PNG и один файл времени фиксируют раскрытие размышлений с Markdown. Плотность и масштаб шрифта равны 1, окно 976 × 720 px, отступы у ленты 56 и 82 dp.

```sh
testdir=shared/uikit/composer/agent-chat/visualTest
python3 "$testdir/capture_reference.py" ../Heartbeat-v2 --paired --offline
AURORA_PAIR_CAPTURE=local ./gradlew --offline :desktopApp:test --rerun \
  --tests '*PairedMotionCaptureTest' --tests '*AutomaticMotionTest' --tests '*ConversationMotionTest'
python3 "$testdir/paired.py" --pass-id local
python3 "$testdir/paired.py" --pass-id local --control self
python3 "$testdir/paired.py" --pass-id local --control shift
```

Первые два сравнения должны завершиться с кодом 0, последнее — с кодом 1. В отрицательном контроле свёрнутый ответ сдвинут вниз на 5 px. Пропущенный кадр и неизвестная область считаются ошибкой. В каждом проходе сохраняются собственные снимки, таблица отклонений и карты различий в `desktopApp/build/visual-gate/chat-motion`.

Для форматированного текста повторите три вызова `paired.py` с `--markdown`. Сравниваются видимые штрихи, положение строк и состояние стрелки в ходе анимации. Эталон извлекается вместе с `--paired`. Регрессия видна в файле `measurements-markdown.csv`.

После быстрого повторного клика тест сравнивает заливку под первым словом заголовка. Неподвижное нажатие переключает блок, протягивание выделяет подпись.

При проверке мигания учитывается движение предыдущей реплики на высоту заголовка. Проверяются оба положения, промежуток, максимальный шаг и неизменность текста, времени и видимой части поверхности. Из сравнения заливки исключены только закруглённые углы, открывающие движущийся фон, и область доступа к истории. Текст и положение времени проверяются отдельно. Контроль `history_frames.py --pass-id local --control` вносит вспышку в один кадр и должен завершиться с кодом 1.

## Пошаговый выбор настроек

Положите присланный снимок прежней формы 990 × 712 в `desktopApp/build/visual-gate/ai-chat/wizard/original.png`. Он фиксирует исходное состояние. Размеры, типографика, порядок шагов и поведение выбора берутся из работающего [меню Heartbeat-v2](WizardReferenceTest.kt.in) при масштабе 100%. Скрипт сверяет контрольные суммы оригинала, кода, снимков и координат строк.

```sh
testdir=shared/uikit/composer/agent-chat/visualTest
python3 "$testdir/capture_reference.py" ../Heartbeat-v2 --wizard --offline
AURORA_WIZARD_CAPTURE=local ./gradlew --offline :desktopApp:test --rerun \
  --tests '*WizardCaptureTest' --tests '*ModelPickerTest'
python3 "$testdir/wizard.py" --pass-id local
python3 "$testdir/wizard.py" --pass-id local --control self
python3 "$testdir/wizard.py" --pass-id local --control shift
```

[Сравнение](wizard.py) охватывает 17 кадров с исходным, наведённым и раскрытыми состояниями, возвратом к модели и подтверждением выбора. Первая пара запусков должна дать 0. Сдвиг стрелки на 4 px в контрольной сцене должен дать 1.

## Линия, переносы и сценарий AI mock

Поместите оба присланных снимка в `desktopApp/build/visual-gate/ai-chat/timeline/`. Файл `original.png` имеет размер 998 × 648, `wrapped.png` — 886 × 318. [Скрипт](timeline.py) проверяет их SHA-256 и использует заданные исправления как ожидаемые значения. Ось должна заканчиваться на нижней границе результата, вид операции следует выровнять по первой строке названия. Число и единица измерения переносятся вместе.

```sh
testdir=shared/uikit/composer/agent-chat/visualTest
AURORA_LINE_CAPTURE=local ./gradlew --offline :shared:jvmTest :desktopApp:test --rerun \
  --tests '*TimelineCaptureTest' --tests '*WorkHistoryTest' --tests '*NotesRunUiTest'
python3 "$testdir/timeline.py" --pass-id local
python3 "$testdir/timeline.py" --pass-id local --control self
python3 "$testdir/timeline.py" --pass-id local --control gap
python3 "$testdir/timeline.py" --pass-id local --control offset
node scripts/web-tests/ai-chat.mjs js timeline
node scripts/web-tests/ai-chat.mjs
```

Рабочее сравнение и самопроверка должны дать 0. Разрыв оси и смещение метки в двух отрицательных контролях должны дать 1. По четырём таблицам `motion-*.csv` можно проверить 200 кадров раскрытия, реверса и закрытия, включая неподвижность заголовка.

Сценарий из [AI mock](page://page_5a07e047a7908191ae4a4ccdb95122c6) доступен в примерах «Ход работы» и «Агентский чат». Проверьте шаг, паузу, скорость, переход к итогу и повтор при заполненном черновике. Команды и итоги в этом сценарии — демонстрационные данные. Браузерный прогон без аргументов проходит обе сборки, обе ширины и все зарегистрированные элементы AI Chat, включая подгруппу `items`. Отчёт сохраняется в `build/reports/ai-chat-web`.
