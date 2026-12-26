package com.itachi.assistant

import com.itachi.assistant.core.commands.LocalCommand
import com.itachi.assistant.core.commands.LocalCommandParser
import com.itachi.assistant.core.model.MemoryCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalCommandParserTest {
    @Test
    fun parsesEnglishAndHinglishRemember() {
        val en = LocalCommandParser.parse("remember my preferred language is Hinglish")
        assertTrue(en is LocalCommand.Remember)
        assertEquals(MemoryCategory.PREFERENCE, (en as LocalCommand.Remember).category)

        val hi = LocalCommandParser.parse("yaad rakho kal meeting 10 baje hai")
        assertTrue(hi is LocalCommand.Remember)
        assertEquals("kal meeting 10 baje hai", (hi as LocalCommand.Remember).text)
    }

    @Test
    fun parsesTasksAndEmergencyStop() {
        val task = LocalCommandParser.parse("add task Buy groceries")
        assertTrue(task is LocalCommand.AddTask)
        assertEquals("Buy groceries", (task as LocalCommand.AddTask).title)

        assertEquals(LocalCommand.EmergencyStop, LocalCommandParser.parse("ruk jao"))
        assertEquals(LocalCommand.Resume, LocalCommandParser.parse("resume"))
        assertEquals(LocalCommand.ListMemories, LocalCommandParser.parse("kya yaad hai"))
    }
}
