package kr.erkuia.client

import eu.midnightdust.lib.config.MidnightConfig
import kr.erkuia.client.config.Config
import kr.erkuia.client.handler.LeftClickHandler
import kr.erkuia.client.handler.RightClickHandler
import kr.erkuia.client.handler.ServerJoinHandler
import kr.erkuia.client.handler.TickHandler
import kr.erkuia.client.handler.chat.LeftChatHandler
import kr.erkuia.client.handler.chat.LootHandler
import kr.erkuia.client.handler.chat.RightChatHandler
import kr.erkuia.client.hud.CooldownHud
import kr.erkuia.client.hud.GodModeInfoHud
import kr.erkuia.client.hud.HealthHud
import kr.erkuia.client.hud.LootPerMinuteHud
import kr.erkuia.client.hud.PlayerModelHud
import kr.erkuia.client.registry.WeaponCoolRegistry
import kr.erkuia.client.service.LootPerMinuteService
import kr.erkuia.client.service.WeaponCoolService
import kr.erkuia.client.service.WeaponDataService
import net.fabricmc.api.ClientModInitializer
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback
import net.fabricmc.fabric.api.event.player.UseItemCallback
import org.slf4j.Logger
import org.slf4j.LoggerFactory


class ErkuiaClient : ClientModInitializer {

    companion object {
        const val MOD_ID = "erkuiaclient"
        const val VERSION = "H"
        val LOG: Logger = LoggerFactory.getLogger("ErkuiaClient")
        private var configInitialized = false
    }

    override fun onInitializeClient() {
        // Try to initialize MidnightConfig on first world tick when everything is ready
        ClientTickEvents.START_WORLD_TICK.register { _ ->
            if (!configInitialized) {
                try {
                    MidnightConfig.init(MOD_ID, Config::class.java)
                    configInitialized = true
                    LOG.info("MidnightConfig initialized successfully for ModMenu")
                } catch (e: AssertionError) {
                    LOG.error("MidnightConfig assertion failed, this is a platform compatibility issue", e)
                } catch (e: Exception) {
                    LOG.error("Failed to initialize MidnightConfig", e)
                }
            }
        }
        
        val weaponDataService = WeaponDataService()
        weaponDataService.loadCoolDownData()
        val weaponCoolRegistry = WeaponCoolRegistry()
        val weaponCoolService = WeaponCoolService(weaponCoolRegistry, weaponDataService)
        val lootPerMinuteService = LootPerMinuteService()

        HudRenderCallback.EVENT.register(CooldownHud(weaponCoolRegistry, weaponDataService))
        HudRenderCallback.EVENT.register(HealthHud())
        HudRenderCallback.EVENT.register(GodModeInfoHud())
        HudRenderCallback.EVENT.register(PlayerModelHud())
        HudRenderCallback.EVENT.register(LootPerMinuteHud(lootPerMinuteService))

        ClientPlayConnectionEvents.JOIN.register(ServerJoinHandler())

        UseItemCallback.EVENT.register(RightClickHandler(weaponCoolService))
        ClientPreAttackCallback.EVENT.register(LeftClickHandler(weaponCoolService))

        ClientTickEvents.START_WORLD_TICK.register(TickHandler(weaponCoolService))

        ClientReceiveMessageEvents.ALLOW_GAME.register(LootHandler(lootPerMinuteService))
        ClientReceiveMessageEvents.ALLOW_GAME.register(RightChatHandler(weaponCoolService))
        ClientReceiveMessageEvents.ALLOW_GAME.register(LeftChatHandler(weaponCoolService))
    }
}