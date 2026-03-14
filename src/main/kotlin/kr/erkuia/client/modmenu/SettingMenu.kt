package kr.erkuia.client.modmenu

import com.terraformersmc.modmenu.api.ConfigScreenFactory
import com.terraformersmc.modmenu.api.ModMenuApi
import eu.midnightdust.lib.config.MidnightConfig
import kr.erkuia.client.ErkuiaClient.Companion.MOD_ID
import net.minecraft.client.gui.screen.Screen

class SettingMenu: ModMenuApi {
    override fun getModConfigScreenFactory(): ConfigScreenFactory<*> =
        ConfigScreenFactory<Screen> { parent -> 
            MidnightConfig.getScreen(parent, MOD_ID) as Screen
        }
}