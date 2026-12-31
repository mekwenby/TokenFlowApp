package xyz.mek030399.tokenflow.data

import org.junit.Assert.assertEquals
import org.junit.Test

class EffectiveNicknameTest {
    @Test
    fun inheritUsesTrimmedGlobalNickname() {
        assertEquals("Global user", effectiveNickname(SettingMode.INHERIT, "Conversation user", "  Global user  "))
    }

    @Test
    fun overrideUsesTrimmedConversationNickname() {
        assertEquals("Conversation user", effectiveNickname(SettingMode.OVERRIDE, "  Conversation user  ", "Global user"))
    }

    @Test
    fun blankNicknamesResolveToEmpty() {
        assertEquals("", effectiveNickname(SettingMode.INHERIT, "Conversation user", "   "))
        assertEquals("", effectiveNickname(SettingMode.OVERRIDE, "   ", "Global user"))
    }
}
