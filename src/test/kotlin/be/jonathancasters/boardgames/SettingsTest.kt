package be.jonathancasters.boardgames

import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse

class SettingsTest {
    private val complete = mapOf(
        "spring.datasource.password" to "database secret",
        "app.owner.username" to "jonathan",
        "app.owner.password" to "a long password",
        "app.owner.name" to "Jonathan",
    )

    @Test
    fun `starts when everything is set`() = checkSettings(complete::get)

    @Test
    fun `names a missing setting`() {
        val problem = assertFailsWith<IllegalStateException> { checkSettings((complete + ("spring.datasource.password" to ""))::get) }
        assertContains(problem.message!!, "DB_PASSWORD")
        assertFalse("OWNER_NAME" in problem.message!!)
    }

    @Test
    fun `refuses a short owner password without repeating it`() {
        val problem = assertFailsWith<IllegalStateException> { checkSettings((complete + ("app.owner.password" to "short"))::get) }
        assertContains(problem.message!!, "OWNER_PASSWORD")
        assertFalse("short" in problem.message!!)
    }
}
