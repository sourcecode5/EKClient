package kr.erkuia.client.handler

import kr.erkuia.client.ErkuiaClient
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Join
import net.fabricmc.fabric.api.networking.v1.PacketSender
import net.minecraft.client.MinecraftClient
import net.minecraft.client.network.ClientPlayNetworkHandler
import net.minecraft.network.DisconnectionInfo
import net.minecraft.text.Text

class ServerJoinHandler: Join {
    private val erkuiaServerIp = arrayOf("erkuia.kr", "kgcuenscraft.kro.kr", "182.221.162.236:25565", "182.221.162.236")

    override fun onPlayReady(handler: ClientPlayNetworkHandler, sender: PacketSender, client: MinecraftClient) {
        val address = handler.serverInfo?.address
        if (address == null || !erkuiaServerIp.contains(address.lowercase())) {
            ErkuiaClient.LOG.info("Player is not in ErkuiaServer! Disconnecting, it may crash or bricked in SinglePlayer...")
            val disconnectReason = Text.literal("ErkuiaClient is only available in ErkuiaServer.")
            handler.onDisconnected(DisconnectionInfo(disconnectReason))
        }
    }
}
