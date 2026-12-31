package ru.aequicor.uikit.components.ai_chat

typealias TodoId = String

enum class TodoStatus {
    Pending,
    InProgress,
    Completed,
    Cancelled,
}

data class TodoItem(
    val id: TodoId,
    val title: String,
    val status: TodoStatus = TodoStatus.Pending,
    val progress: Float? = null,
    val detail: String? = null,
)
