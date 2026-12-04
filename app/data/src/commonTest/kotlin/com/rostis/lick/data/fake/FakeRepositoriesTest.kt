package com.rostis.lick.data.fake

import com.rostis.lick.data.AuthError
import com.rostis.lick.data.AuthResult
import com.rostis.lick.data.model.Session
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class FakeRepositoriesTest {
    @Test
    fun loginWithWrongPasswordFails() = runTest {
        val repo = FakeAuthRepository()
        assertEquals(AuthResult.Failure(AuthError.InvalidCredentials), repo.login("demo", "nope"))
        assertEquals(Session.LoggedOut, repo.session.value)
    }

    @Test
    fun loginWithDemoUserStartsSession() = runTest {
        val repo = FakeAuthRepository()
        assertEquals(AuthResult.Success, repo.login("demo", "password"))
        assertIs<Session.LoggedIn>(repo.session.value)
    }

    @Test
    fun sentMessageAppearsInChatAndMovesChatUp() = runTest {
        val repo = FakeChatRepository()
        repo.sendText(chatId = 1, text = "hi")
        val messages = repo.observeMessages(1).first()
        assertTrue(messages.last().isMine)
        assertEquals("hi", messages.last().text)
        assertEquals(1L, repo.observeChats().first().first().id)
    }
}
