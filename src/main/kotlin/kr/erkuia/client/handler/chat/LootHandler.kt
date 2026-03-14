package kr.erkuia.client.handler.chat

import kr.erkuia.client.config.Config
import kr.erkuia.client.service.LootPerMinuteService
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents
import net.minecraft.text.Text

class LootHandler (
    private val lootPerMinuteService: LootPerMinuteService
): ClientReceiveMessageEvents.AllowGame {
    override fun allowReceiveGameMessage(message: Text, overlay: Boolean): Boolean {
        if (!message.string.startsWith(" ") || !message.string.endsWith("(전리품)를 드랍했습니다!")) return true
        // val isRare = message.string.startsWith("   [ RD ]   [RARE] ")
        lootPerMinuteService.addCount()
        return !Config.lootPerMinuteCancelLootChat // || isRare
    }
}