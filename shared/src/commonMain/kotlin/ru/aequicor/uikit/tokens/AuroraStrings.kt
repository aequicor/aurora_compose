package ru.aequicor.uikit.tokens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

enum class GalleryLanguage(val code: String, val nativeName: String) {
    Russian("ru", "Русский"),
    English("en", "English");

    companion object {
        val Default = Russian

        fun fromCode(code: String?): GalleryLanguage? {
            val language = code?.substringBefore('-')?.substringBefore('_')
            return entries.firstOrNull { it.code.equals(language, ignoreCase = true) }
        }
    }
}

internal val LocalGalleryLanguage = staticCompositionLocalOf { GalleryLanguage.Default }

/** Both translations are required for each key. Resolve at composition time, including in popups. */
enum class AuroraStrings(private val en: String, private val ru: String) {
    AppName("Aurora UIKit", "Aurora UIKit"),
    CatalogTitle("Animated Compose components", "Компоненты Compose с анимацией"),
    CatalogDescription(
        "Tokens, components, templates, icons and illustrations for Compose Multiplatform. " +
            "Explore Aurora in light and dark modes.",
        "Токены, компоненты, шаблоны, иконки и иллюстрации для Compose Multiplatform. " +
            "Посмотрите, как они выглядят в светлой и тёмной темах Aurora.",
    ),
    AllComponents("All components", "Все компоненты"),
    Home("Home", "Главная"),
    InitialComponent("Initial component", "Стартовый пример"),
    PreviewTab("Preview", "Пример"),
    CodeTab("Code", "Код"),
    Replay("Replay", "Повторить"),
    NoTasks("No tasks yet", "Задач пока нет"),
    Previous("Previous", "Назад"),
    Next("Next", "Далее"),
    Copy("Copy", "Копировать"),
    ThemeLight("Light theme", "Светлая тема"),
    ThemeDark("Dark theme", "Тёмная тема"),
    OpenMenu("Open menu", "Открыть меню"),
    Expanded("Expanded", "Развёрнуто"),
    Collapsed("Collapsed", "Свёрнуто"),
    KotlinUsage("Kotlin usage", "Пример на Kotlin"),
    Setup("Setup", "Подключение"),
    SetupDescription("Add the shared module to your Compose source set.", "Добавьте модуль shared в зависимости Compose."),

    Intro("Intro", "Введение"),
    Agents("AI Agents", "ИИ-агенты"),
    Components("Components", "Компоненты"),
    Foundation("Foundation", "Основы"),
    Templates("Templates", "Шаблоны"),
    Illustrations("Illustrations", "Иллюстрации"),
    TodoList("Todo List", "Список задач"),
    TodoListDescription(
        "An agent's task plan with morphing status marks, animated strikethrough and a rolling done count.",
        "План работы агента. Значки плавно меняются, выполненные задачи зачёркиваются, а счётчик обновляется.",
    ),
    Button("Button", "Кнопка"),
    ButtonDescription(
        "Primary, secondary and ghost actions with a spring press and an animated hover.",
        "Основная, второстепенная и прозрачная кнопки с анимацией нажатия и наведения.",
    ),
    Card("Card", "Карточка"),
    CardDescription(
        "A bordered surface container with hover emphasis and a press scale.",
        "Карточка с рамкой подсвечивается при наведении и слегка сжимается при нажатии.",
    ),
    Badge("Badge", "Метка"),
    BadgeDescription("Compact pill labels for counts and statuses.", "Компактные метки для чисел и статусов."),
    DropdownMenu("Dropdown Menu", "Выпадающее меню"),
    DropdownMenuDescription(
        "Menus with a gliding highlight, submenus and full keyboard control.",
        "Меню с плавной подсветкой, вложенными пунктами и управлением с клавиатуры.",
    ),
    Colors("Colors", "Цвета"),
    ColorsDescription("Semantic colors for the light and dark Aurora themes.", "Назначение цветов в светлой и тёмной темах Aurora."),
    Typography("Typography", "Типографика"),
    TypographyDescription("The type scale from display to caption.", "Стили текста от крупного заголовка до подписи."),
    Spacing("Spacing", "Отступы"),
    SpacingDescription("The spacing scale and screen-level layout gaps.", "Шкала отступов и расстояния между элементами экрана."),
    Shapes("Shapes", "Формы"),
    ShapesDescription("Corner radius tokens from extra small to pill.", "Радиусы скругления углов от минимального до полного."),
    Motion("Motion", "Анимация"),
    MotionDescription("Durations, easings and springs used across the kit.", "Длительность, плавность и упругость анимации компонентов."),
    Icons("Icons", "Иконки"),
    IconsDescription("A hand-drawn ImageVector set tinted by the current theme.", "Векторные иконки в цветах текущей темы."),
    TemplatesDescription("Reusable screen scaffolds: a catalog grid and a detail page.", "Шаблоны сетки каталога и страницы компонента."),
    IllustrationsDescription("A decorative aurora glow and an empty-state scene.", "Северное сияние и иллюстрация для пустого списка."),

    Plan("Implementation plan", "План работы"),
    Inspect("Inspect the current data flow", "Изучить поток данных"),
    Design("Design the token set", "Подобрать токены"),
    Build("Build the component library", "Собрать библиотеку"),
    Verify("Verify on device", "Проверить на устройстве"),
    Deploy("Roll out to production", "Опубликовать версию"),
    Building("Building", "Сборка"),
    Primary("Primary", "Основная"),
    Secondary("Secondary", "Вторичная"),
    Ghost("Ghost", "Без фона"),
    PlayDemo("Play demo", "Запустить"),
    CardSubtitle("Bordered surface container", "Контейнер с рамкой"),
    CardBody(
        "Cards group related content on a raised surface with a subtle border and a spring press.",
        "Карточка с тонкой рамкой объединяет связанные данные и пружинит при нажатии.",
    ),
    Stable("Stable", "Стабильно"),
    New("New", "Новое"),
    Beta("Beta", "Бета"),
    Done("Done", "Готово"),
    Review("In review", "На проверке"),
    Blocked("Blocked", "Заблокировано"),

    Options("Options", "Параметры"),
    Account("My account", "Мой аккаунт"),
    Profile("Profile", "Профиль"),
    Billing("Billing", "Оплата"),
    Settings("Settings", "Настройки"),
    Share("Share", "Поделиться"),
    Email("Email", "Почта"),
    Message("Message", "Сообщение"),
    CopyLink("Copy link", "Копировать ссылку"),
    View("View", "Вид"),
    StatusBar("Status bar", "Строка состояния"),
    CompactRows("Compact rows", "Компактные строки"),
    Panel("Panel", "Панель"),
    Bottom("Bottom", "Снизу"),
    Right("Right", "Справа"),
    Hidden("Hidden", "Скрыта"),
    Logout("Log out", "Выйти"),

    Background("Background", "Фон"),
    Surface("Surface", "Поверхность"),
    Container("Container", "Контейнер"),
    Inset("Inset", "Подложка"),
    Border("Border", "Граница"),
    PrimaryColor("Primary", "Акцент"),
    PrimaryContainer("Primary container", "Фон акцента"),
    Success("Success", "Успех"),
    Warning("Warning", "Внимание"),
    Danger("Danger", "Ошибка"),
    Info("Info", "Сведения"),
    Display("Display", "Крупный заголовок"),
    TitleLarge("Title large", "Заголовок раздела"),
    TitleMedium("Title medium", "Заголовок панели"),
    BodySample("Body — labels, descriptions and default text", "Основной текст для описаний и пояснений"),
    CaptionSample("Caption and metadata", "Подпись и метаданные"),
    Speeds("fast · normal · slow", "быстро · обычно · медленно"),
    Catalog("Catalog", "Каталог"),
    Detail("Detail", "Описание"),

    CardTitle("Card title", "Заголовок карточки"),
    CardExample("Card body goes here.", "Содержимое карточки."),
    Title("Title", "Заголовок"),
    Body("Body", "Основной текст"),
    Caption("Caption", "Подпись"),
    First("First", "Первый"),
    Second("Second", "Второй"),
    PickCard("Pick a card to preview it live.", "Выберите карточку для просмотра.");

    val text: String
        @Composable @ReadOnlyComposable get() = when (LocalGalleryLanguage.current) {
            GalleryLanguage.English -> en
            GalleryLanguage.Russian -> ru
        }
}
