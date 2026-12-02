package io.github.naumanbutt2002.offlineassistant.chat

import io.github.naumanbutt2002.offlineassistant.llm.ChatMessage
import io.github.naumanbutt2002.offlineassistant.llm.Role

const val SYSTEM_PROMPT =
    "You are a helpful assistant running fully offline on this phone. " +
        "Answer briefly and clearly. Reply in the same language as the user."

/**
 * The prompt for the engine: system prompt, earlier turns, then [prompt] as the new user turn.
 * [history] alternates user / assistant messages. Turns whose reply failed or came back empty are
 * left out so the model never sees two user messages in a row.
 */
fun buildConversation(history: List<UiMessage>, prompt: String): List<ChatMessage> = buildList {
    add(ChatMessage(Role.SYSTEM, SYSTEM_PROMPT))
    history.chunked(2).forEach { turn ->
        val user = turn.first()
        val reply = turn.getOrNull(1) ?: return@forEach
        if (user.author == Author.USER && reply.error == null && reply.text.isNotBlank()) {
            add(ChatMessage(Role.USER, user.text))
            add(ChatMessage(Role.ASSISTANT, reply.text))
        }
    }
    add(ChatMessage(Role.USER, prompt))
}
