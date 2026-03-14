package kr.erkuia.client.handler

import kr.erkuia.client.data.CoolDownType
import kr.erkuia.client.service.WeaponCoolService
import net.fabricmc.fabric.api.event.player.UseItemCallback
import net.minecraft.entity.player.PlayerEntity
import net.minecraft.item.ItemStack
import net.minecraft.util.Hand
import net.minecraft.util.ActionResult
import net.minecraft.world.World

class RightClickHandler (
    private val weaponCoolService: WeaponCoolService
): UseItemCallback {

    private val passResult = ActionResult.PASS

    //This is fine because ErkuiaServer plays in Adventure Mode so...
    override fun interact(player: PlayerEntity, world: World, hand: Hand): ActionResult {
        if (player.isSpectator) return passResult
        if (hand != Hand.MAIN_HAND) return passResult
        if (!world.isClient) return passResult

        weaponCoolService.tryUpdate(player, player.inventory.mainHandStack, CoolDownType.RIGHT)
        return passResult
    }
}