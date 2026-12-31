package ru.aequicor.uikit.pages.ai_chat.work_history

import ru.aequicor.uikit.chat.*
import ru.aequicor.uikit.components.ai_chat.WorkEntry
import ru.aequicor.uikit.components.ai_chat.workMessage
import ru.aequicor.uikit.tokens.AuroraStrings as S
import ru.aequicor.uikit.tokens.GalleryLanguage

/**
 * One deterministic, offline recording of the supplied "AI mock" conversation.
 * Commands, patches and browser reports are display data. This source has no
 * process, network, clipboard or file-system access.
 */
internal data class NotesFrame(
    val entries: List<WorkEntry>,
    val agents: List<ChatSubagent>,
    val finished: Boolean,
) {
    val history = workMessage("history", entries,
        if (finished) ReplyStatus.Completed else ReplyStatus.Running, if (finished) "10:25" else "")
    val steps get() = history.steps
    val reply get() = history.text
    fun message(id: String) = history.copy(id = id)
}

private data class RecordedCall(val event: ToolEvent, val note: String?, val heading: String)

private fun paragraphs(vararg parts: String) = parts.joinToString("\n\n")
private fun String.plainHeading() = replace("**", "").replace("`", "")
private fun String.fenceBody() = substringAfter('\n').substringBeforeLast("\n```")

internal class NotesRun(private val language: GalleryLanguage) {
    private fun t(key: S) = key.resolve(language)
    private fun action(
        stage: S, id: String, heading: String, output: String, kind: ToolKind,
        note: String? = null, command: String? = null, agent: String? = null, failed: Boolean = false,
    ): RecordedCall {
        val patch = output.startsWith("```diff\n")
        val source = command?.fenceBody()
        val caption = heading.plainHeading()
        val label = if (source != null) {
            val summary = if (id == "index") t(S.NotesFind) else source.replace("\n", " · ")
            summary + " · " + caption.substringAfterLast('·').trim()
        } else caption
        val block = when {
            patch -> ToolContent.Diff(output.fenceBody())
            source != null -> ToolContent.Console(source, output.fenceBody(), exitCode = if (failed) 1 else 0)
            else -> ToolContent.Markdown(output)
        }
        return RecordedCall(
            ToolEvent(
                id = id, title = label, status = if (failed) WorkStatus.Failed else WorkStatus.Completed,
                kind = kind, content = listOf(block), subagentId = agent,
            ), note, t(stage),
        )
    }

    private fun thought(stage: S, id: String, block: String): RecordedCall {
        val title = block.substringBefore('\n').removePrefix("> ").plainHeading()
        val details = block.lineSequence().drop(1).map { it.removePrefix(">").trimStart() }.joinToString("\n").trim()
        val event = ToolEvent(id, title, WorkStatus.Completed, ToolKind.Think,
            content = listOf(ToolContent.Markdown(details)))
        return RecordedCall(event, null, t(stage))
    }

    val question = t(S.NotesQuestion)
    private val calls = listOf(
        action(
            S.NotesPrepare, "index", t(S.NotesIndexTitle), NotesPayload.indexData, ToolKind.Execute,
            note = paragraphs(t(S.NotesIndexNote1), t(S.NotesIndexNote2)),
            command = NotesPayload.indexCommand,
        ),
        action(
            S.NotesPrepare, "read-files", t(S.NotesReadFilesTitle), paragraphs(NotesPayload.readFilesData1, NotesPayload.readFilesData2), ToolKind.Read,
        ),
        action(
            S.NotesDelegate, "start-tests", t(S.NotesStartTestsTitle), paragraphs(NotesPayload.startTestsData1, NotesPayload.startTestsData2), ToolKind.Other,
            note = paragraphs(t(S.NotesStartTestsNote1), t(S.NotesStartTestsNote2), t(S.NotesStartTestsNote3)),
            agent = "agent-tests",
        ),
        action(
            S.NotesDelegate, "start-mobile", t(S.NotesStartMobileTitle), paragraphs(NotesPayload.startMobileData1, NotesPayload.startMobileData2), ToolKind.Other,
            agent = "agent-mobile",
        ),
        action(S.NotesDelegate, "progress", t(S.NotesProgress), t(S.NotesProgressData), ToolKind.Other),
        thought(S.NotesDelegate, "plan-thought", t(S.NotesPlanThought)),
        action(
            S.NotesDelegate, "read-styles", t(S.NotesReadStylesTitle), paragraphs(NotesPayload.readStylesData1, NotesPayload.readStylesData2), ToolKind.Read,
        ),
        action(
            S.NotesFilters, "search-wai", t(S.NotesSearchWaiTitle), paragraphs(NotesPayload.searchWaiData1, NotesPayload.searchWaiData2), ToolKind.Search,
            note = paragraphs(t(S.NotesSearchWaiNote1), t(S.NotesSearchWaiNote2)),
        ),
        action(S.NotesFilters, "write-search", t(S.NotesWriteSearchTitle), NotesPayload.writeSearchData, ToolKind.Edit),
        action(
            S.NotesFilters, "write-toolbar", t(S.NotesWriteToolbarTitle), NotesPayload.writeToolbarData, ToolKind.Edit,
            note = paragraphs(t(S.NotesWriteToolbarNote1), t(S.NotesWriteToolbarNote2)),
        ),
        action(S.NotesFilters, "write-list", t(S.NotesWriteListTitle), NotesPayload.writeListData, ToolKind.Edit),
        action(
            S.NotesFilters, "notify-tests", t(S.NotesNotifyTestsTitle), paragraphs(NotesPayload.notifyTestsData1, NotesPayload.notifyTestsData2), ToolKind.Other,
        ),
        action(
            S.NotesFilters, "mobile-review", t(S.NotesMobileReviewTitle), paragraphs(t(S.NotesMobileReviewData1), t(S.NotesMobileReviewData2), t(S.NotesMobileReviewData3), t(S.NotesMobileReviewData4), t(S.NotesMobileReviewData5), t(S.NotesMobileReviewData6), t(S.NotesMobileReviewData7)), ToolKind.Other,
            agent = "agent-mobile",
        ),
        action(
            S.NotesEmpty, "write-styles", t(S.NotesWriteStylesTitle), NotesPayload.writeStylesData, ToolKind.Edit,
            note = t(S.NotesWriteStylesNote),
        ),
        thought(S.NotesEmpty, "empty-thought", t(S.NotesEmptyThought)),
        action(S.NotesEmpty, "write-fallback", t(S.NotesWriteFallbackTitle), NotesPayload.writeFallbackData, ToolKind.Edit),
        action(
            S.NotesReproduce, "first-tests", t(S.NotesFirstTestsTitle), NotesPayload.firstTestsData, ToolKind.Execute,
            note = t(S.NotesFirstTestsNote),
            command = NotesPayload.firstTestsCommand,
        ),
        action(
            S.NotesReproduce, "test-report", t(S.NotesTestReportTitle), paragraphs(t(S.NotesTestReportData1), t(S.NotesTestReportData2)), ToolKind.Other,
            agent = "agent-tests",
        ),
        action(
            S.NotesReproduce, "new-test", t(S.NotesNewTestTitle), NotesPayload.newTestData, ToolKind.Edit,
            note = t(S.NotesNewTestNote),
        ),
        action(
            S.NotesReproduce, "failed-test", t(S.NotesFailedTestTitle), NotesPayload.failedTestData, ToolKind.Execute,
            command = NotesPayload.failedTestCommand,
            failed = true,
        ),
        action(
            S.NotesReproduce, "fix-folder", t(S.NotesFixFolderTitle), NotesPayload.fixFolderData, ToolKind.Edit,
            note = t(S.NotesFixFolderNote),
        ),
        action(S.NotesReproduce, "notify-mobile", t(S.NotesNotifyMobileTitle), NotesPayload.notifyMobileData, ToolKind.Other),
        action(
            S.NotesReproduce, "check-types", t(S.NotesCheckTypesTitle), NotesPayload.checkTypesData, ToolKind.Execute,
            command = NotesPayload.checkTypesCommand,
            failed = true,
        ),
        action(
            S.NotesRetest, "fix-types", t(S.NotesFixTypesTitle), NotesPayload.fixTypesData, ToolKind.Edit,
            note = t(S.NotesFixTypesNote),
        ),
        action(
            S.NotesRetest, "retest-types", t(S.NotesRetestTypesTitle), NotesPayload.retestTypesData, ToolKind.Execute,
            command = NotesPayload.retestTypesCommand,
        ),
        action(
            S.NotesBrowser, "open-app", t(S.NotesOpenAppTitle), NotesPayload.openAppData, ToolKind.Other,
            note = t(S.NotesOpenAppNote),
        ),
        action(S.NotesBrowser, "check-search", t(S.NotesCheckSearchTitle), NotesPayload.checkSearchData, ToolKind.Other),
        action(
            S.NotesBrowser, "mobile-report", t(S.NotesMobileReportTitle), paragraphs(t(S.NotesMobileReportData1), t(S.NotesMobileReportData2)), ToolKind.Other,
            agent = "agent-mobile",
        ),
        action(
            S.NotesBrowser, "viewports", t(S.NotesViewportsTitle), paragraphs(NotesPayload.viewportsData1, t(S.NotesViewportsData2)), ToolKind.Other,
        ),
        action(
            S.NotesDelivery, "clear-search", t(S.NotesClearSearchTitle), NotesPayload.clearSearchData, ToolKind.Other,
            note = paragraphs(t(S.NotesClearSearchNote1), t(S.NotesClearSearchNote2)),
        ),
        thought(S.NotesDelivery, "check-thought", t(S.NotesCheckThought)),
        action(
            S.NotesDelivery, "build-app", t(S.NotesBuildAppTitle), NotesPayload.buildAppData, ToolKind.Execute,
            command = NotesPayload.buildAppCommand,
        ),
        action(
            S.NotesDelivery, "inspect-diff", t(S.NotesInspectDiffTitle), NotesPayload.inspectDiffData, ToolKind.Execute,
            command = NotesPayload.inspectDiffCommand,
        ),
        action(S.NotesDelivery, "review-changes", t(S.NotesReviewChangesTitle), NotesPayload.reviewChangesData, ToolKind.Read),
        action(S.NotesDelivery, "final-table", t(S.NotesSummary), t(S.NotesFinalTableData), ToolKind.Other),
    )
    val plan = calls.first { it.event.kind == ToolKind.Think }.event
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
            if (event.subagentId != id) null
            else AgentMessage(event.id, event.thoughtText)
        }
        return ChatSubagent(
            id, t(name), if (done <= indexOf(last)) WorkStatus.Running else WorkStatus.Completed,
            history = history,
        )
    }

    /** Only publish events and child messages that have actually arrived. */
    fun frame(completed: Int, progress: Float): NotesFrame {
        val done = completed.coerceIn(0, total)
        val amount = progress.coerceIn(0f, 1f)
        val final = done == total
        val entries = buildList {
            for (index in 0..minOf(done, calls.lastIndex)) {
                val record = calls[index]
                val event = record.event
                record.note?.plainHeading()?.let { note ->
                    // The note precedes the call, even at the first tick of its animation.
                    val text = if (index == done) prefix(note, amount / .32f).ifBlank { note.take(1) } else note
                    add(WorkEntry.Text("before-${event.id}", text))
                }
                val current = if (index < done) event else record.running(amount)
                add(WorkEntry.Item(current, record.heading))
            }
            if (final) add(WorkEntry.Text("answer", prefix(finalAnswer, amount)))
        }
        val agents = listOfNotNull(
            agentHistory("agent-tests", S.NotesTests, "start-tests", "test-report", done),
            agentHistory("agent-mobile", S.NotesMobile, "start-mobile", "mobile-report", done),
        )
        return NotesFrame(entries, agents, final && amount == 1f)
    }

    fun heading(index: Int): String = calls.getOrNull(index)?.heading ?: t(S.NotesResult)

    /** A call first shows its command, then a growing output. Completion owns the exit code. */
    private fun RecordedCall.running(amount: Float): ToolEvent {
        val start = when {
            event.kind == ToolKind.Think -> 0f
            note != null -> .4f
            else -> .18f
        }
        val fraction = ((amount - start) / (1f - start)).coerceIn(0f, 1f)
        return event.streaming(fraction)
    }

    fun duration(index: Int): Int {
        val call = calls.getOrNull(index) ?: return 4800
        val latency = when (call.event.kind) {
            ToolKind.Execute -> 2000
            ToolKind.Think -> 2400
            ToolKind.Edit -> 1450
            else -> 1050
        }
        val reading = call.note?.let { (it.length * 6).coerceIn(650, 1800) } ?: 0
        return latency + reading + (call.event.content.single().body.length * 3).coerceAtMost(3000)
    }

}

private fun prefix(text: String, progress: Float): String {
    if (progress >= 1f) return text
    val end = (text.length * progress).toInt()
    return text.take(if (end > 0 && text[end - 1].isHighSurrogate()) end - 1 else end)
}

internal fun ToolEvent.streaming(progress: Float): ToolEvent {
    var remaining = (content.sumOf { it.body.length } * progress.coerceIn(0f, 1f)).toInt()
    val blocks = buildList {
        for (block in content) {
            val text = block.body
            val part = if (remaining >= text.length) text else prefix(text, remaining.toFloat() / text.length)
            if (part.isEmpty() && block !is ToolContent.Console) break
            add(when (block) {
                is ToolContent.Console -> block.copy(output = part, exitCode = null)
                is ToolContent.Diff -> block.copy(text = part)
                is ToolContent.Markdown -> block.copy(text = part)
                is ToolContent.Text -> block.copy(text = part)
                is ToolContent.Code -> block.copy(text = part)
                is ToolContent.Image, is ToolContent.File -> break
            })
            remaining -= text.length
            if (remaining <= 0) break
        }
    }
    return copy(status = WorkStatus.Running, content = blocks,
        title = if (kind == ToolKind.Think) title else title.substringBefore(" · "))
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
