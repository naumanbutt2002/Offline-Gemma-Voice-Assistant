package io.github.naumanbutt2002.offlineassistant.chat

import io.github.naumanbutt2002.offlineassistant.llm.ChatMessage
import io.github.naumanbutt2002.offlineassistant.llm.Role
import org.junit.Assert.assertEquals
import org.junit.Test

class ConversationTest {

    private fun user(id: Long, text: String) = UiMessage(id, Author.USER, text)
    private fun reply(id: Long, text: String, error: String? = null) = UiMessage(id, Author.ASSISTANT, text, error = error)

    @Test
    fun `first turn is system prompt plus the question`() {
        assertEquals(
            listOf(ChatMessage(Role.SYSTEM, SYSTEM_PROMPT), ChatMessage(Role.USER, "Hi")),
            buildConversation(emptyList(), "Hi"),
        )
    }

    @Test
    fun `earlier turns are kept in order`() {
        val history = listOf(user(0, "Hi"), reply(1, "Hello!"), user(2, "2+2?"), reply(3, "4"))
        assertEquals(
            listOf(
                ChatMessage(Role.SYSTEM, SYSTEM_PROMPT),
                ChatMessage(Role.USER, "Hi"),
                ChatMessage(Role.ASSISTANT, "Hello!"),
                ChatMessage(Role.USER, "2+2?"),
                ChatMessage(Role.ASSISTANT, "4"),
                ChatMessage(Role.USER, "Thanks"),
            ),
            buildConversation(history, "Thanks"),
        )
    }

    @Test
    fun `turns with a failed or empty reply are dropped`() {
        val history = listOf(
            user(0, "Hi"), reply(1, "Hello!"),
            user(2, "broken"), reply(3, "partial", error = "decode failed"),
            user(4, "stopped at once"), reply(5, ""),
        )
        assertEquals(
            listOf(
                ChatMessage(Role.SYSTEM, SYSTEM_PROMPT),
                ChatMessage(Role.USER, "Hi"),
                ChatMessage(Role.ASSISTANT, "Hello!"),
                ChatMessage(Role.USER, "Next"),
            ),
            buildConversation(history, "Next"),
        )
    }
}
