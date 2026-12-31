package ru.aequicor.uikit.pages.ai_chat.work_history

import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.tokens.AuroraStrings as S
import ru.aequicor.uikit.tokens.GalleryLanguage

/**
 * One deterministic, offline recording of the supplied "AI mock" conversation.
 * Commands, patches and browser reports are display data. This source has no
 * process, network, clipboard or file-system access.
 */
internal data class NotesFrame(
    val steps: List<WorkStep>,
    val agents: List<ChatSubagent>,
    val reply: String,
    val finished: Boolean,
    val commentary: String? = null,
) {
    fun message(id: String) = AgentMessage(
        id, reply, if (finished) "10:25" else "",
        steps = steps,
        status = if (finished) ReplyStatus.Completed else ReplyStatus.Running,
        interim = commentary,
    )
}

private data class RecordedCall(val event: ToolEvent, val note: String?)
private data class RecordedStage(val id: String, val title: String, val calls: List<RecordedCall>)

private fun paragraphs(vararg parts: String) = parts.joinToString("\n\n")
private fun String.plainHeading() = replace("**", "").replace("`", "")
private fun String.fenceBody() = substringAfter('\n').substringBeforeLast("\n```")

internal class NotesRun(private val language: GalleryLanguage) {
    private fun t(key: S) = key.resolve(language)
    private fun stage(id: String, title: S, vararg calls: RecordedCall) =
        RecordedStage(id, t(title), calls.toList())

    private fun action(
        id: String, heading: String, output: String, kind: ToolKind,
        note: String? = null, command: String? = null, agent: String? = null, failed: Boolean = false,
    ): RecordedCall {
        val patch = output.startsWith("```diff\n")
        val source = command?.fenceBody()
        val caption = heading.plainHeading()
        val label = if (source != null) {
            val summary = if (id == "index") t(S.NotesFind) else source.replace("\n", " · ")
            summary + " · " + caption.substringAfterLast('·').trim()
        } else caption
        // Keep patches selectable as diffs. In every other case keep the
        // arguments, commentary and response together as structured Markdown.
        val details = if (patch) output.fenceBody() else listOfNotNull(note, output).joinToString("\n\n")
        return RecordedCall(
            ToolEvent(
                id = id, title = label, status = if (failed) WorkStatus.Failed else WorkStatus.Completed,
                details = details, kind = if (patch) OutputKind.Diff else OutputKind.Markdown,
                command = source, subagentId = agent, tool = kind,
            ), note,
        )
    }

    private fun thought(id: String, block: String): RecordedStage {
        val title = block.substringBefore('\n').removePrefix("> ").plainHeading()
        val details = block.lineSequence().drop(1).map { it.removePrefix(">").trimStart() }.joinToString("\n").trim()
        val event = ToolEvent(id, title, WorkStatus.Completed, details, OutputKind.Markdown, tool = ToolKind.Reasoning)
        return RecordedStage(id, title, listOf(RecordedCall(event, null)))
    }

    val question = t(S.NotesQuestion)
    private val stages = listOf(
        stage("inspect", S.NotesPrepare,
            action(
                "index", t(S.NotesIndexTitle), NotesPayload.indexData, ToolKind.Command,
                note = paragraphs(t(S.NotesIndexNote1), t(S.NotesIndexNote2)),
                command = NotesPayload.indexCommand,
            ),
            action(
                "read-files", t(S.NotesReadFilesTitle), paragraphs(NotesPayload.readFilesData1, NotesPayload.readFilesData2), ToolKind.Read,
            ),
        ),
        stage("delegate", S.NotesDelegate,
            action(
                "start-tests", t(S.NotesStartTestsTitle), paragraphs(NotesPayload.startTestsData1, NotesPayload.startTestsData2), ToolKind.Call,
                note = paragraphs(t(S.NotesStartTestsNote1), t(S.NotesStartTestsNote2), t(S.NotesStartTestsNote3)),
                agent = "agent-tests",
            ),
            action(
                "start-mobile", t(S.NotesStartMobileTitle), paragraphs(NotesPayload.startMobileData1, NotesPayload.startMobileData2), ToolKind.Call,
                agent = "agent-mobile",
            ),
            action("progress", t(S.NotesProgress), t(S.NotesProgressData), ToolKind.Call),
        ),
        thought("plan-thought", t(S.NotesPlanThought)),
        stage("filter", S.NotesFilters,
            action(
                "read-styles", t(S.NotesReadStylesTitle), paragraphs(NotesPayload.readStylesData1, NotesPayload.readStylesData2), ToolKind.Read,
            ),
            action(
                "search-wai", t(S.NotesSearchWaiTitle), paragraphs(NotesPayload.searchWaiData1, NotesPayload.searchWaiData2), ToolKind.Search,
                note = paragraphs(t(S.NotesSearchWaiNote1), t(S.NotesSearchWaiNote2)),
            ),
            action("write-search", t(S.NotesWriteSearchTitle), NotesPayload.writeSearchData, ToolKind.Edit),
            action(
                "write-toolbar", t(S.NotesWriteToolbarTitle), NotesPayload.writeToolbarData, ToolKind.Edit,
                note = paragraphs(t(S.NotesWriteToolbarNote1), t(S.NotesWriteToolbarNote2)),
            ),
            action("write-list", t(S.NotesWriteListTitle), NotesPayload.writeListData, ToolKind.Edit),
            action(
                "notify-tests", t(S.NotesNotifyTestsTitle), paragraphs(NotesPayload.notifyTestsData1, NotesPayload.notifyTestsData2), ToolKind.Call,
            ),
        ),
        stage("layout", S.NotesEmpty,
            action(
                "mobile-review", t(S.NotesMobileReviewTitle), paragraphs(t(S.NotesMobileReviewData1), t(S.NotesMobileReviewData2), t(S.NotesMobileReviewData3), t(S.NotesMobileReviewData4), t(S.NotesMobileReviewData5), t(S.NotesMobileReviewData6), t(S.NotesMobileReviewData7)), ToolKind.Call,
                agent = "agent-mobile",
            ),
            action(
                "write-styles", t(S.NotesWriteStylesTitle), NotesPayload.writeStylesData, ToolKind.Edit,
                note = t(S.NotesWriteStylesNote),
            ),
        ),
        thought("empty-thought", t(S.NotesEmptyThought)),
        stage("regression", S.NotesReproduce,
            action("write-fallback", t(S.NotesWriteFallbackTitle), NotesPayload.writeFallbackData, ToolKind.Edit),
            action(
                "first-tests", t(S.NotesFirstTestsTitle), NotesPayload.firstTestsData, ToolKind.Command,
                note = t(S.NotesFirstTestsNote),
                command = NotesPayload.firstTestsCommand,
            ),
            action(
                "test-report", t(S.NotesTestReportTitle), paragraphs(t(S.NotesTestReportData1), t(S.NotesTestReportData2)), ToolKind.Call,
                agent = "agent-tests",
            ),
            action(
                "new-test", t(S.NotesNewTestTitle), NotesPayload.newTestData, ToolKind.Edit,
                note = t(S.NotesNewTestNote),
            ),
            action(
                "failed-test", t(S.NotesFailedTestTitle), NotesPayload.failedTestData, ToolKind.Command,
                command = NotesPayload.failedTestCommand,
                failed = true,
            ),
            action(
                "fix-folder", t(S.NotesFixFolderTitle), NotesPayload.fixFolderData, ToolKind.Edit,
                note = t(S.NotesFixFolderNote),
            ),
        ),
        stage("types", S.NotesRetest,
            action("notify-mobile", t(S.NotesNotifyMobileTitle), NotesPayload.notifyMobileData, ToolKind.Call),
            action(
                "check-types", t(S.NotesCheckTypesTitle), NotesPayload.checkTypesData, ToolKind.Command,
                command = NotesPayload.checkTypesCommand,
                failed = true,
            ),
            action(
                "fix-types", t(S.NotesFixTypesTitle), NotesPayload.fixTypesData, ToolKind.Edit,
                note = t(S.NotesFixTypesNote),
            ),
            action(
                "retest-types", t(S.NotesRetestTypesTitle), NotesPayload.retestTypesData, ToolKind.Command,
                command = NotesPayload.retestTypesCommand,
            ),
        ),
        stage("browser", S.NotesBrowser,
            action(
                "open-app", t(S.NotesOpenAppTitle), NotesPayload.openAppData, ToolKind.Call,
                note = t(S.NotesOpenAppNote),
            ),
            action("check-search", t(S.NotesCheckSearchTitle), NotesPayload.checkSearchData, ToolKind.Call),
            action(
                "mobile-report", t(S.NotesMobileReportTitle), paragraphs(t(S.NotesMobileReportData1), t(S.NotesMobileReportData2)), ToolKind.Call,
                agent = "agent-mobile",
            ),
            action(
                "viewports", t(S.NotesViewportsTitle), paragraphs(NotesPayload.viewportsData1, t(S.NotesViewportsData2)), ToolKind.Call,
            ),
            action(
                "clear-search", t(S.NotesClearSearchTitle), NotesPayload.clearSearchData, ToolKind.Call,
                note = paragraphs(t(S.NotesClearSearchNote1), t(S.NotesClearSearchNote2)),
            ),
        ),
        thought("check-thought", t(S.NotesCheckThought)),
        stage("release", S.NotesDelivery,
            action(
                "build-app", t(S.NotesBuildAppTitle), NotesPayload.buildAppData, ToolKind.Command,
                command = NotesPayload.buildAppCommand,
            ),
            action(
                "inspect-diff", t(S.NotesInspectDiffTitle), NotesPayload.inspectDiffData, ToolKind.Command,
                command = NotesPayload.inspectDiffCommand,
            ),
            action("review-changes", t(S.NotesReviewChangesTitle), NotesPayload.reviewChangesData, ToolKind.Read),
            action("final-table", t(S.NotesSummary), t(S.NotesFinalTableData), ToolKind.Call),
        ),
    )
    private val calls = stages.flatMap { it.calls }
    val plan = calls.first { it.event.tool == ToolKind.Reasoning }.event
    val finalAnswer = paragraphs(
        t(S.NotesFinal1), t(S.NotesFinal2), t(S.NotesFinal3), t(S.NotesFinal4),
        t(S.NotesFinal5), t(S.NotesFinal6), t(S.NotesFinal7), t(S.NotesFinal8),
    )
    val total get() = calls.size
    private fun indexOf(id: String) = calls.indexOfFirst { it.event.id == id }

    private fun agentHistory(id: String, name: S, start: String, last: String, done: Int): ChatSubagent? {
        if (done <= indexOf(start)) return null
        val history = calls.take(done).mapNotNull { record ->
            val event = record.event
            if (event.subagentId != id || event.id == start) null
            else AgentMessage(event.id, event.details)
        }
        return ChatSubagent(
            id, t(name), if (done <= indexOf(last)) WorkStatus.Running else WorkStatus.Completed,
            history = history.takeIf { it.isNotEmpty() } ?: listOf(AgentMessage(start, calls[indexOf(start)].event.details)),
        )
    }

    /** Only publish events and child messages that have actually arrived. */
    fun frame(completed: Int, progress: Float): NotesFrame {
        val done = completed.coerceIn(0, total)
        val amount = progress.coerceIn(0f, 1f)
        var offset = 0
        val rows = buildList {
            for (stage in stages) {
                if (offset > done) break
                val count = stage.calls.size
                val remaining = done - offset
                val active = remaining < count
                val events = stage.calls.take(remaining + 1).mapIndexed { index, record ->
                    val event = record.event
                    if (index < remaining) event else event.copy(
                        status = WorkStatus.Running,
                        details = if (event.tool == ToolKind.Reasoning) prefix(event.details, amount) else "",
                    )
                }
                val explanation = stage.calls.firstOrNull { it.event.kind == OutputKind.Diff }?.note
                add(WorkStep(
                    stage.id, stage.title,
                    if (active) WorkStatus.Running else WorkStatus.Completed, events,
                    // Preserve the explanation that preceded a patch without embedding it in the diff.
                    summary = explanation?.plainHeading()?.takeUnless { active },
                ))
                offset += count
            }
        }
        val final = done == total
        val commentary = calls.getOrNull(done)?.note?.let { prefix(it, amount) }?.takeUnless { it.isEmpty() }
        val agents = listOfNotNull(
            agentHistory("agent-tests", S.NotesTests, "start-tests", "test-report", done),
            agentHistory("agent-mobile", S.NotesMobile, "start-mobile", "mobile-report", done),
        )
        return NotesFrame(rows, agents, if (final) prefix(finalAnswer, amount) else "", final && amount == 1f, commentary)
    }

    fun heading(index: Int): String {
        var position = index
        for (stage in stages) {
            if (position < stage.calls.size) return stage.title
            position -= stage.calls.size
        }
        return t(S.NotesResult)
    }

    fun streams(index: Int) = index >= total || calls[index].note != null ||
        calls[index].event.tool == ToolKind.Reasoning

    fun duration(index: Int): Int = when {
        index >= total -> 2050
        calls[index].event.tool == ToolKind.Reasoning -> 2600
        calls[index].event.status == WorkStatus.Failed -> 1900
        calls[index].note != null -> 1500
        else -> 730
    }

    private fun prefix(text: String, progress: Float): String {
        if (progress >= 1f) return text
        val end = (text.length * progress).toInt()
        return text.take(if (end > 0 && text[end - 1].isHighSurrogate()) end - 1 else end)
    }
}

// Responses and source snippets are a static transcript. Nothing here is executed.
private object NotesPayload {
    const val indexData = """```text
src/App.tsx
src/components/NotesList.tsx
src/components/NotesToolbar.tsx
src/components/NoteCard.tsx
src/hooks/useNotes.ts
src/types/note.ts
src/styles/notes.css
tests/notes.test.tsx
package.json
```"""

    const val indexCommand = """```sh
rg --files -g '!node_modules' -g '!dist' -g '!pnpm-lock.yaml'
```"""

    const val readFilesData1 = """```json
{
  "paths": [
    "package.json",
    "src/components/NotesList.tsx",
    "src/components/NotesToolbar.tsx",
    "src/hooks/useNotes.ts",
    "src/types/note.ts"
  ]
}
```"""

    const val readFilesData2 = """```text
React + TypeScript
Сборка: Vite
Тесты: Vitest + Testing Library

NotesList:
  1. Получает заметки из useNotes().
  2. Отбирает заметки выбранной папки.
  3. Применяет сортировку.
  4. Показывает список или EmptyState.

Note:
  id: string
  folderId: string
  title: string
  body?: string
  updatedAt: number
```"""

    const val startTestsData1 = """```json
{
  "name": "search-tests",
  "task": "Добавь тесты функции searchNotes(notes, query): заголовок, текст, регистр, пробелы по краям, пустой запрос, отсутствующий body. Ожидаемый модуль: src/lib/searchNotes.ts.",
  "write_scope": [
    "tests/searchNotes.test.ts"
  ]
}
```"""

    const val startTestsData2 = """```text
agent-tests · запущен
```"""

    const val startMobileData1 = """```json
{
  "name": "mobile-review",
  "task": "Проверь NotesToolbar.tsx и notes.css для ширины 360 и 768 px. Обрати внимание на перенос элементов, доступное название поиска и управление с клавиатуры. Пришли рекомендации, файлы не изменяй.",
  "write_scope": []
}
```"""

    const val startMobileData2 = """```text
agent-mobile · запущен
```"""

    const val readStylesData1 = """```json
{
  "paths": [
    "src/components/NoteCard.tsx",
    "src/styles/notes.css",
    "tests/notes.test.tsx"
  ]
}
```"""

    const val readStylesData2 = """```text
NoteCard отображает body как обычный текст.
Панель использует display: flex и gap: 12px.
У элементов панели задан min-width: 240px.
Существующие тесты проверяют папки, сортировку и пустой список.
```"""

    const val searchWaiData1 = """```json
{
  "query": "site.w3.org WAI forms labels placeholder accessible name"
}
```"""

    const val searchWaiData2 = """```text
Найдены рекомендации WAI по названиям полей формы.

Для поля поиска:
• задать доступное название;
• использовать placeholder как подсказку;
• сохранить видимый индикатор фокуса.
```"""

    const val writeSearchData = """```ts
import type { Note } from "../types/note";

export function searchNotes(
  notes: readonly Note[],
  query: string,
): Note[] {
  const normalizedQuery = query.trim().toLowerCase();

  if (!normalizedQuery) {
    return [...notes];
  }

  return notes.filter((note) => {
    const title = note.title.toLowerCase();
    const body = (note.body ?? "").toLowerCase();

    return (
      title.includes(normalizedQuery) ||
      body.includes(normalizedQuery)
    );
  });
}
```"""

    const val writeToolbarData = """```tsx
type NotesToolbarProps = {
  query: string;
  onQueryChange: (query: string) => void;
  sort: NoteSort;
  onSortChange: (sort: NoteSort) => void;
};

export function NotesToolbar({
  query,
  onQueryChange,
  sort,
  onSortChange,
}: NotesToolbarProps) {
  return (
    <div className="notes-toolbar">
      <div className="notes-search">
        <label className="sr-only" htmlFor="notes-search">
          Поиск по заметкам
        </label>

        <input
          id="notes-search"
          className="notes-search__input"
          type="search"
          placeholder="Поиск по заголовку и тексту"
          value={query}
          onChange={(event) => {
            onQueryChange(event.target.value);
          }}
        />
      </div>

      <SortSelect
        value={sort}
        onChange={onSortChange}
      />
    </div>
  );
}
```"""

    const val writeListData = """```tsx
const [query, setQuery] = useState("");

const folderNotes = notes.filter((note) => {
  return note.folderId === activeFolderId;
});

const matchingNotes = searchNotes(folderNotes, query);

const visibleNotes = [...matchingNotes].sort(
  getNoteComparator(sort),
);
```"""

    const val notifyTestsData1 = """```json
{
  "message": "searchNotes готова в src/lib/searchNotes.ts. Функция возвращает новый массив, сохраняет порядок и обрабатывает отсутствующий body. Добавь также проверку, что исходный массив не изменяется."
}
```"""

    const val notifyTestsData2 = """```text
Сообщение доставлено.
Субагент продолжает работу.
```"""

    const val writeStylesData = """```css
.notes-toolbar {
  display: flex;
  align-items: center;
  gap: 12px;
}

.notes-search {
  flex: 1 1 18rem;
  min-width: 0;
}

.notes-search__input {
  box-sizing: border-box;
  width: 100%;
  min-height: 44px;
  padding: 10px 12px;
}

.notes-search__input:focus-visible {
  outline: 2px solid var(--color-accent);
  outline-offset: 2px;
}

@media (max-width: 600px) {
  .notes-toolbar {
    flex-direction: column;
    align-items: stretch;
  }

  .notes-search {
    flex: none;
  }

  .notes-toolbar select {
    width: 100%;
    min-width: 0;
  }
}
```"""

    const val writeFallbackData = """```tsx
const hasQuery = query.trim().length > 0;

return (
  <section className="notes">
    <NotesToolbar
      query={query}
      onQueryChange={setQuery}
      sort={sort}
      onSortChange={setSort}
    />

    {visibleNotes.length > 0 ? (
      <div className="notes-grid">
        {visibleNotes.map((note) => (
          <NoteCard key={note.id} note={note} />
        ))}
      </div>
    ) : hasQuery ? (
      <div className="notes-empty">
        <p role="status">
          Ничего не найдено. Попробуйте изменить запрос.
        </p>

        <button
          type="button"
          onClick={() => setQuery("")}
        >
          Очистить поиск
        </button>
      </div>
    ) : (
      <EmptyState onCreate={onCreateNote} />
    )}
  </section>
);
```"""

    const val firstTestsData = """```text
✓ tests/searchNotes.test.ts (8 tests)
✓ tests/notes.test.tsx (12 tests)

Test Files  2 passed
Tests       20 passed
```"""

    const val firstTestsCommand = """```sh
pnpm test --run
```"""

    const val newTestData = """```tsx
it("shows the create action in an empty folder with an active query", async () => {
  const user = userEvent.setup();

  renderNotesApp({
    notes: [
      {
        id: "note-1",
        folderId: "work",
        title: "План проекта",
        body: "Обсудить поиск",
        updatedAt: 100,
      },
    ],
  });

  await user.type(
    screen.getByRole("searchbox", {
      name: "Поиск по заметкам",
    }),
    "проект",
  );

  await user.click(
    screen.getByRole("button", {
      name: "Личное",
    }),
  );

  expect(
    screen.getByRole("button", {
      name: "Создать заметку",
    }),
  ).toBeInTheDocument();
});
```"""

    const val failedTestData = """```text
FAIL tests/notes.test.tsx
  × shows the create action in an empty folder with an active query

TestingLibraryElementError:
Unable to find an accessible element with the role "button"
and name "Создать заметку"

Rendered:
  Ничего не найдено. Попробуйте изменить запрос.
  [Очистить поиск]

Tests: 1 failed, 12 passed
```"""

    const val failedTestCommand = """```sh
pnpm test --run tests/notes.test.tsx
```"""

    const val fixFolderData = """```diff
- {visibleNotes.length > 0 ? (
+ {folderNotes.length === 0 ? (
+   <EmptyState onCreate={onCreateNote} />
+ ) : visibleNotes.length > 0 ? (
    <div className="notes-grid">
      {visibleNotes.map((note) => (
        <NoteCard key={note.id} note={note} />
      ))}
    </div>
- ) : hasQuery ? (
+ ) : (
    <SearchEmptyState
      onClear={() => setQuery("")}
    />
- ) : (
-   <EmptyState onCreate={onCreateNote} />
  )}
```"""

    const val notifyMobileData = """```json
{
  "message": "Стили панели обновлены. Проверь итоговые изменения и отдельно кнопку очистки: она должна быть доступна с клавиатуры и не создавать переполнение."
}
```"""

    const val checkTypesData = """```text
✓ tests/searchNotes.test.ts (8 tests)
✓ tests/notes.test.tsx (13 tests)

Test Files  2 passed
Tests       21 passed

src/components/NotesList.tsx:38:9
error TS6133: 'hasQuery' is declared but its value is never read.
```"""

    const val checkTypesCommand = """```sh
pnpm test --run
pnpm typecheck
```"""

    const val fixTypesData = """```diff
- const hasQuery = query.trim().length > 0;
```"""

    const val retestTypesData = """```text
TypeScript: no errors
```"""

    const val retestTypesCommand = """```sh
pnpm typecheck
```"""

    const val openAppData = """```json
{
  "url": "http://localhost:5173",
  "viewport": {
    "width": 1280,
    "height": 800
  }
}
```"""

    const val checkSearchData = """```text
1. Открыта папка «Работа».
2. Введён фрагмент заголовка.
3. Проверено совпадение в тексте другой заметки.
4. Запрос введён в верхнем регистре.
5. Выбрана другая сортировка.
6. Поле очищено.

Результат:
Выдача обновляется при вводе.
Сортировка сохраняется.
После очистки показаны все заметки выбранной папки.
```"""

    const val viewportsData1 = """```json
{
  "viewport": {
    "width": 360,
    "height": 800
  },
  "checks": [
    "toolbar layout",
    "horizontal overflow",
    "long search query",
    "empty results",
    "keyboard focus"
  ]
}
```"""

    const val clearSearchData = """```text
Запрос без совпадений:
  Показано «Ничего не найдено».

Нажатие «Очистить поиск»:
  Поле очищено.
  Заметки текущей папки снова видны.

Переход в пустую папку с заполненным поиском:
  Показано предложение создать заметку.

Возврат в папку с заметками:
  Сохранённый запрос применяется к её содержимому.
```"""

    const val buildAppData = """```text
vite building for production...
✓ 147 modules transformed.

dist/index.html                  0.47 kB
dist/assets/index-D7k2p.css       8.12 kB
dist/assets/index-A4m9q.js      164.38 kB

✓ built in 1.84s
```"""

    const val buildAppCommand = """```sh
pnpm build
```"""

    const val inspectDiffData = """```text
git diff --check: ошибок нет

Изменены:
  src/components/NotesList.tsx
  src/components/NotesToolbar.tsx
  src/styles/notes.css
  tests/notes.test.tsx

Добавлены:
  src/lib/searchNotes.ts
  tests/searchNotes.test.ts
```"""

    const val inspectDiffCommand = """```sh
git diff --check
git diff --stat
git status --short
```"""

    const val reviewChangesData = """```text
✓ Поиск применяется после фильтра папки.
✓ Сортировка применяется после поиска.
✓ Отсутствующий body обрабатывается как пустая строка.
✓ Исходный массив заметок не изменяется.
✓ Поле имеет доступное название.
✓ Кнопки имеют type="button".
✓ Новые файлы присутствуют в рабочем дереве.
```"""
}
