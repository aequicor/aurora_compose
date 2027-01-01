# Проверка отрисовки чата

Запускайте команды из корня Aurora. Скриншоты и CSV попадают в `desktopApp/build/visual-gate/agent-chat/`. Для проверок Python нужны NumPy и Pillow. Для Web установите зависимости проекта и Chromium для Playwright. Проверки работают в отдельных процессах без взаимодействия с пользовательскими окнами.

## Быстрая проверка однотонности в Windows

В PowerShell из каталога проекта с настроенными JDK и Android SDK выполните следующие команды.

```powershell
$env:AURORA_CHAT_CAPTURE = 'win'
.\gradlew.bat :desktopApp:test --tests '*FloatingIslandsTest' --tests '*FractionalIslandTest' --rerun
Remove-Item Env:AURORA_CHAT_CAPTURE
```

`FloatingIslandsTest` снимает реальную сцену Compose при 100% и 200%. Проверяются обе палитры, обе яркости, наведение, раскрытое меню, заполнение и фокус. `FractionalIslandTest` дополнительно проверяет 125%, 150% и 175%, мышь, Tab, Shift+Tab, изменённые интервалы, скругления и сокращение движения. Проверка в Kotlin ищет резкие перепады соседних пикселей на свободных участках поверхности. Сквозь размытие в Classic может плавно меняться цвет. В Monochrome у фона чата один цвет. Выбор текста показывает кнопку форматирования, снятие выделения скрывает её.

## Сравнение двух сборок чата

Проверяйте перенос библиотеки на одной машине с одинаковыми шрифтами, версией Chromium и масштабом 100%. Создайте отдельную рабочую копию исходников из локальной истории или поставляемой ветки Aurora. Для обеих копий нужны Android SDK, JDK, Node, Playwright и Chromium. Для сравнения установите Pillow и NumPy в окружение Python.

```sh
before="$(mktemp -d)/aurora_compose"
git clone --local . "$before"
git -C "$before" switch --detach f8f5d37822785287c48446c1477d13863f4c73fa
capture_chat() (
  set -eu
  cd "$1"
  npm ci --prefix scripts/web-tests
  npm exec --prefix scripts/web-tests -- playwright install chromium
  AURORA_CHAT_CAPTURE="$2" ./gradlew :desktopApp:test --tests '*FloatingIslandsTest' --tests '*FractionalIslandTest' --rerun
  ./gradlew :webApp:jsBrowserDistribution :webApp:wasmJsBrowserDistribution
  node scripts/web-tests/chat-islands.mjs js "$3"
  node scripts/web-tests/chat-islands.mjs wasmJs "$3"
)
capture_chat "$before" beforeKmp beforeKmp
capture_chat . afterKmp packaged
out=desktopApp/build/visual-gate/agent-chat/islands
python3 integration/compare_chat.py --before "$before" --platform desktop --out "$out/desktop.csv"
for platform in js wasmJs
do
  python3 integration/compare_chat.py --before "$before" --platform "$platform" --after-id packaged --out "$out/$platform.csv"
done
```

Сценарий сравнивает 32 пары кадров Desktop и по 12 пар JS и Wasm. Каждую границу и весь растр проверяйте без допуска. Код 0 означает совпадение всех записанных состояний двух сборок. Повторите программу с отдельным путём `--out` и флагом `--control shift`, затем с `--control band`. Первый контроль сдвигает границы редактора на 1 px, второй меняет цвет узкой полосы. Оба обязаны возвращать 1. Изменения происходят в памяти, исходные кадры остаются целыми.

### Перенос интерактивных состояний

После создания `before` выполните в той же оболочке следующие команды. Запускайте из корня новой версии. Обе сборки получают одинаковую последовательность событий. Перед сравнением используйте новые имена для прогонов или отдельные рабочие копии.

```sh
capture_transcript() (
  set -eu
  cd "$1"
  export AURORA_PAIR_CAPTURE="$2" AURORA_HOVER_CAPTURE="$2" AURORA_HISTORY_CAPTURE="$2"
  export AURORA_SENT_CAPTURE="$2" AURORA_REPLY_CAPTURE="$2" AURORA_QUOTE_CAPTURE="$2"
  ./gradlew :desktopApp:test --rerun \
    --tests '*PairedMotionCaptureTest' --tests '*AutomaticMotionTest' --tests '*ConversationMotionTest' \
    --tests '*MessageHoverCaptureTest' --tests '*WorkHistoryFramesTest' --tests '*SentReplyCaptureTest' \
    --tests '*SentReplyJumpTest' --tests '*ReplyCaptureTest' --tests '*InlineQuoteCaptureTest'
)
capture_transcript "$before" kmpBaseline
capture_transcript . kmpVerified
python3 integration/compare_transcript.py --before "$before" --out "$out/transcript.csv"
```

[Сравнение интерактивных состояний](../../../../../integration/compare_transcript.py) проверяет 1 546 кадров и 61 запись. Сценарии включают пару реплик, разметку хода работы, наведение и выход курсора, обратное раскрытие во время движения, каретку рядом с цитатой, ответ в редакторе и переход к источнику. Для дампа доступности игнорируются только порядок свойств и изменчивые JVM-адреса. Размеры, активность, подписи, действия и роли остаются в сравнении. Для отрицательной проверки повторите последнюю команду с `--control` и отдельным именем CSV. Программа должна указать один пиксель в `wide-rest.png` и вернуть код 1.

Сравнение двух сборок отвечает на вопрос, изменил ли перенос виджет. Для проверки сходства с ранее снятыми сценами Heartbeat-v2 используйте отдельные сценарии ниже. В них сохранены исторические размеры и цвета.

### Историческая проверка непрозрачных панелей

Этот раздел относится к прежней геометрии с постоянной кнопкой форматирования и непрозрачной заливкой. При сравнении текущей компоновки с этими замерами `islands.py` сообщает о расхождениях, а `island_edges.py` требует кнопку форматирования в исходном состоянии. Для перепроверки этих замеров используйте сборку соответствующего периода.

`islands.py` сверяет поле, кнопки отправки и вложения, внешние отступы и зазоры с исходными замерами `island-geometry.json`. Заголовок теперь открывает пошаговое меню. В нём изменились отступы, разделители и индикаторы. У каждой ячейки отдельно проверяются верхняя и нижняя полосы и вертикальная полоса без глифов, в том числе при наведении. Разброс внутри каждой заливки должен равняться нулю. Положение текста и стрелки измеряется по пикселям.

Для панели настроек и меню форматирования используется `island-wizard-geometry.json`. Данные получены из независимой сборки Aurora ревизии `d301269` с теми же 19 подписями и значками. В измерительном проекте заменены только данные команд. У прежнего меню высота 340 dp. Внизу видна часть одиннадцатой команды. Для стандартного масштаба на компьютере ожидаются 10 полных строк по 32 dp и два отступа по 4 dp. Высота 328 dp задаётся расчётом. Целиком измеряется фактическое меню. Для старой версии с восемью командами доступен флаг `--legacy`, который использует исходную таблицу без поправок.

`island_edges.py` проверяет по пикселям внутреннюю границу, форму углов, толщину постоянного края и убывание внешней тени. Для тени берётся вся прямая часть нижнего края, чтобы отдельная линия узора в Classic не определяла результат. Отсутствие метрики или превышение допуска даёт код 1. Различия сглаживания отражаются в CSV. При добавлении `--control band` к `islands.py` в заливку вносится полоса высотой 1 dp. Такой контроль должен завершиться с кодом 1.

### Повторный замер панели

Запускайте из корня репозитория. Понадобятся локальная ревизия `d301269`, установленный Playwright из `scripts/web-tests`, Pillow и NumPy. Архив создаётся в новом временном каталоге. Программа сохраняет отдельный JSON для проверки.

```sh
testdir="$PWD/shared/uikit/composer/agent-chat/visualTest"
probe="$(mktemp -d)/aurora_compose"
python3 "$testdir/capture_island_reference.py" "$probe"
(
  cd "$probe"
  AURORA_CHAT_CAPTURE=wizardReference ./gradlew :desktopApp:test --tests '*FloatingIslandsTest' --rerun :webApp:jsBrowserDistribution
  node "$testdir/../../../../../scripts/web-tests/chat-islands.mjs" js wizardReference --reference
)
python3 "$testdir/capture_island_reference.py" "$probe" --measure "$probe/wizard-sample.json"
```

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

### Проверка текущей компоновки

В настольном чате один завершённый вызов занимает строку этапа. Подпись вида операции, значок и начало названия остаются на одной линии при наведении. У встроенной цитаты область выделения начинается у края поля, а полоса начинается за зоной каретки. Эти границы проверяются отдельно.

```sh
testdir=shared/uikit/composer/agent-chat/visualTest
pass_id=interaction
AURORA_LINE_CAPTURE="$pass_id" AURORA_SYMMETRY_CAPTURE="$pass_id" \
  ./gradlew --offline :desktopApp:test --rerun \
  --tests '*TimelineCaptureTest' --tests '*QuoteWordSymmetryTest' \
  --tests '*QuotePointerSelectionTest' --tests '*WorkHistoryTest' --tests '*ToolTranscriptTest'
python3 "$testdir/chat_interactions.py" --pass-id "$pass_id"
```

Для проверки Web соберите обе версии, затем выполните следующие команды из корня проекта.

```sh
./gradlew :webApp:jsBrowserDistribution :webApp:wasmJsBrowserDistribution
node scripts/web-tests/quote-symmetry.mjs "$pass_id"
python3 "$testdir/chat_interactions.py" --pass-id "$pass_id" --web js --web wasmJs
```

После запуска `scripts/android-tests/quote_shortcuts.py` на выделенном эмуляторе добавьте `--android`. [Проверка](chat_interactions.py) сопоставляет исходное и восстановленное выделение в обоих направлениях, включая оформление Markdown. При возврате совпадают все пиксели проверяемого фрагмента. Для линии измеряются конец последнего результата, непрерывность оси и смещение заголовка на 200 кадрах в двух палитрах и обеих темах.

Обычный запуск возвращает 0. Контроли `--control shift`, `--control gap` и `--control offset` запускайте по отдельности. Каждый должен вернуть 1 и назвать ошибку в CSV внутри `desktopApp/build/visual-gate/ai-chat/interactions/<pass_id>/`. Первый смещает восстановленное выделение, второй разрывает ось, третий сдвигает подпись операции. Для парного сравнения с исходной Студией следуйте разделам [«Пара реплик и сворачивание»](#пара-реплик-и-сворачивание) и [«Каретка и выделение цитат»](#каретка-и-выделение-цитат).

### Исторические кадры с отдельным заголовком одиночного вызова

Следующие команды воспроизводят замеры старой компоновки. Скрипт ищет отдельный счётчик первого этапа и повтор заголовка внутри каждого результата. На текущей компоновке он останавливается с `Missing count` ещё до сравнения оси, включая запуск с `--control self`.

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

## Каретка и выделение цитат

В изолированной копии Heartbeat-v2 [фабрика тестовых данных](InlineQuoteFixture.kt.in) создаёт одну ссылку между словами «До» и «После». [Эталон](InlineQuoteReferenceTest.kt.in) и [проверяемое поле](../desktopTest/InlineQuoteCaptureTest.kt) получают одинаковую последовательность из 12 нажатий. Для каждой ширины сохраняются исходный кадр и 12 состояний. Отступы измеряются от начала редактируемого текста. Тест проверяет видимые координаты и логические позиции. В Aurora при экспорте в Markdown границы абзацев хранятся явно.

```sh
testdir=shared/uikit/composer/agent-chat/visualTest
python3 "$testdir/capture_reference.py" ../Heartbeat-v2 --quotes --offline
AURORA_QUOTE_CAPTURE=local ./gradlew --offline :desktopApp:test --rerun \
  --tests '*InlineQuote*Test' --tests '*QuoteDragRegressionTest' --tests '*QuoteSelectionPaintTest'
python3 "$testdir/inline_quote.py" --pass-id local --control self
python3 "$testdir/inline_quote.py" --pass-id local --control shift
python3 "$testdir/inline_quote.py" --pass-id local
node scripts/web-tests/interaction-quotes.mjs
```

Ожидаемые коды Python равны 0, 1 и 0 по порядку. Отрицательный контроль сдвигает одну каретку на 4 px. В каталоге `desktopApp/build/visual-gate/ai-chat/quote` находятся таблицы и карты расхождений. Красный показывает штрихи только у эталона, бирюзовый — только у Aurora, белый — совпадения. Вариант Aurora сохраняет отдельное удаление из черновика. Фон панели ввода и её кнопки не входят в сравнение траектории.

Проверка выделения сравнивает пиксели при каждом нажатии Shift со стрелками и при обратном проходе, а также быстрый и медленный жест через ссылку. Ctrl+A и ⌘A выделяют черновик вместе с цитатами. Системный буфер проверки не используют.

## Симметрия выделения по словам

Для текущего редактора используйте [проверку границ, выделения и пикселей](#проверка-текущей-компоновки). Кнопка удаления относится к закреплённому ответу. У встроенной цитаты удаление доступно в контекстном меню и с клавиатуры. Положение каретки в редакторе проверяется относительно видимой полосы.

### Исторический образец цитаты с крестиком в строке

Следующие замеры относятся к ранней версии с отдельным крестиком рядом со знаком цитаты. На текущей карточке знак находится в конце строки, поэтому `quote_symmetry.py` сообщает `Missing mark` в прежней области поиска. Исходные PNG, координаты, допуски и алгоритм этого сравнения сохранены.

Используйте пример «Цитата в чате» в состоянии «Черновик». Из конца поля выделите последнюю фразу по словам влево. Ещё раз нажмите ← и →, удерживая Option+Shift на Mac или Ctrl+Shift на Windows. Расширение включает ссылку. Сокращение должно в точности восстановить исходный диапазон. Проверяются оба края ссылки, оба знака направления, LF, CRLF, два смежных объекта и ввод с дополнительными пробелами.

Положите предоставленный кадр 912 × 322 px в `desktopApp/build/visual-gate/ai-chat/quote/symmetry/original.png`. Скрипт сверяет контрольную сумму, учитывает ICC-профиль и проверяет снимок при плотности 2. Кадры при плотности 1 и 2 в обеих темах получают из [настоящего редактора](../desktopTest/QuoteWordSymmetryTest.kt). [Браузерный сценарий](../../../../../scripts/web-tests/quote-symmetry.mjs) измеряет виджет в отдельной галерее при масштабе 100%.

```sh
testdir=shared/uikit/composer/agent-chat/visualTest
pass_id=local
AURORA_SYMMETRY_CAPTURE="$pass_id" ./gradlew --offline :desktopApp:test --rerun --tests '*QuoteWordSymmetryTest'
node scripts/web-tests/quote-symmetry.mjs "$pass_id"
python3 "$testdir/quote_symmetry.py" --pass-id "$pass_id" --web js --web wasmJs --control self
python3 "$testdir/quote_symmetry.py" --pass-id "$pass_id" --web js --web wasmJs --control shift
python3 "$testdir/quote_symmetry.py" --pass-id "$pass_id" --web js --web wasmJs
```

[Сравнение](quote_symmetry.py) требует одинаковых позиций, размеров и каждого пикселя после обратного движения. На исходном PNG сравниваются текст, границы объектов, стрелка отправки, толщина штрихов и заливки. Лимит 3 RGB применяется к однородным областям. Разность пикселей сглаживания на контурах доступна в `composition-diff.png` и `edge-residuals.json`. Самопроверка возвращает 0, намеренный сдвиг на 4 px — 1. Для рабочего прогона ожидается 0.

В браузере `quote-symmetry.mjs` сохраняет `clipboard.json` для каждого размера. Проверяются ⌘C и ⌘X на Mac, Ctrl+C и Ctrl+X на остальных платформах, обратное движение, повторное расширение, вырезание и отмена. На одно действие должна приходиться одна запись. Проверка перехватывает `ClipboardEvent` и `navigator.clipboard` в изолированной странице, не читая пользовательский буфер. В обычном тексте не должно быть лишнего переноса и U+FFFC. В HTML проверяются начертание Android и текст ссылки. На Desktop те же действия проверяет `InlineQuoteEditingTest` с локальным буфером.

Демонстрацию агента проверяют `node scripts/web-tests/agent-playback.mjs` и `python3 scripts/android-tests/agent_playback.py`. Для проверки аппаратной клавиатуры с открытой IME используйте `python3 scripts/android-tests/quote_shortcuts.py` в отдельном эмуляторе. Передайте `--android` в `quote_symmetry.py` после запуска на Android. Проверка считывает границы поля и кнопки из `roundtrip.json`, сравнивает исходный диапазон с обратным, повторное расширение после копирования и возврат после отмены. Используются исходные пиксели поля, включая перенос строк. Системная подсказка сразу после копирования может перекрыть левый край, поэтому для сравнения повторного расширения используется следующий жест, скрывающий подсказку.
