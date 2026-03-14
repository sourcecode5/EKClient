package kr.erkuia.client.service

import com.google.gson.GsonBuilder
import com.google.gson.annotations.SerializedName
import com.google.gson.reflect.TypeToken
import kr.erkuia.client.ErkuiaClient
import kr.erkuia.client.config.Config
import kr.erkuia.client.data.CoolDownType
import kr.erkuia.client.data.WeaponCDData
import kr.erkuia.client.utils.ConnectionUtils
import kr.erkuia.client.utils.MessageUtils
import kr.erkuia.client.utils.TextUtils.deColorize
import java.util.concurrent.ConcurrentHashMap

class WeaponDataService {
    private companion object {
        private const val URL = "https://raw.githubusercontent.com/sourcecode5/EKDatabase/main/H.json"
        private const val ERROR_MESSAGE_DELAY = 10000
    }

    private val gson = GsonBuilder().setPrettyPrinting().create()
    private var coolDown = ConcurrentHashMap<String, WeaponCDData>()
    private lateinit var coolDownData: WeaponDataList
    private var enabled = false
    private var lastErrorMessageSent = 0L

    fun inDatabase(item: String): Boolean {
        return if (enabled) {
            coolDown.containsKey(item.deColorize().trim())
        } else {
            sendLoadFailureMessage()
            false
        }
    }

    private fun getCD(item: String, cdType: CoolDownType): Double {
        return if (enabled) {
            when (cdType) {
                CoolDownType.RIGHT -> coolDown[item.deColorize()]?.rightCD ?: 0.0
                CoolDownType.LEFT -> coolDown[item.deColorize()]?.leftCD ?: 0.0
            }
        } else {
            sendLoadFailureMessage()
            0.0
        }
    }

    fun getFinalWeaponCooldown(weaponName: String, type: CoolDownType): Double {
        val cooldown = getCD(weaponName, type)
        val cdr = Config.cdr
        return if (cdr == 0.0) cooldown
        else cooldown * (1 - cdr / 100.0)
    }

    fun getGroup(item: String): String {
        return if (enabled) {
            coolDown[item.deColorize()]?.cooldownGroup ?: item.deColorize()
        } else {
            sendLoadFailureMessage()
            item.deColorize()
        }
    }

    fun loadCoolDownData(): Boolean {
        return try {
            val rawJson = ConnectionUtils.requestRawJsonFrom(URL)
            if (rawJson == null) {
                ErkuiaClient.LOG.error("Failed to fetch weapon data from server (rawJson is null)")
                return false
            }
            coolDownData = gson.fromJson(rawJson, object : TypeToken<WeaponDataList>() {}.type)
            loadCoolDownData(coolDownData)
        } catch (e: Exception) {
            ErkuiaClient.LOG.error("Failed loading CoolDownData : ", e)
            ErkuiaClient.LOG.error(e.stackTraceToString())
            false
        }
    }

    private fun loadCoolDownData(coolDownData: WeaponDataList): Boolean {
        coolDown.clear()
        if (!coolDownData.availableVersions.contains(ErkuiaClient.VERSION.lowercase())) {
            ErkuiaClient.LOG.error("Update your ErkuiaClient to new version.")
            return false
        } else {
            coolDownData.weaponList.forEach { weaponData ->
                if (weaponData.maxLevel > 1) {
                    for (lvl in 0 until weaponData.maxLevel) {
                        val modifiedWeaponName =
                            if (lvl == weaponData.maxLevel - 1) weaponData.weaponName + " [ MAX ] (${weaponData.weaponGroup})"
                            else weaponData.weaponName + " [ ${lvl}강 ] (${weaponData.weaponGroup})"
                        if (!weaponData.changeByLevel) register(modifiedWeaponName, weaponData, 0)
                        else register(modifiedWeaponName, weaponData, lvl)
                    }
                } else {
                    val modifiedWeaponName = weaponData.weaponName + when {
                        weaponData.maxLevel == -1 -> " (${weaponData.weaponGroup})"
                        else -> throw Exception("Cannot Recognize the Weapon, WeaponName : ${weaponData.weaponName}")
                    }
                    register(modifiedWeaponName, weaponData, 0)
                }
            }
        }
        enabled = coolDownData.enabled
        ErkuiaClient.LOG.info("CoolDown Data loaded.")
        return true
    }

    private fun register(weaponName: String, weaponData: WeaponData, cdIndex: Int) {
        coolDown[weaponName] = WeaponCDData(
            weaponData.cooldownGroup,
            weaponData.leftCD[cdIndex],
            weaponData.rightCD[cdIndex],
        )
        //ErkuiaClient.LOG.info("$weaponName registered. Data : ${coolDown[weaponName]}")
    }

    private fun sendLoadFailureMessage() {
        if (lastErrorMessageSent + ERROR_MESSAGE_DELAY < System.currentTimeMillis()) {
            lastErrorMessageSent = System.currentTimeMillis()
            MessageUtils.sendErrorMessage("Failed to load CoolDown data.")
        }
    }

    data class WeaponDataList(
        @SerializedName("Enabled")
        var enabled: Boolean = true,
        @SerializedName("AvailableVersions")
        val availableVersions: Array<String>,
        @SerializedName("WeaponList")
        val weaponList: LinkedHashSet<WeaponData>
    ) {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (javaClass != other?.javaClass) return false

            other as WeaponDataList

            if (enabled != other.enabled) return false
            if (!availableVersions.contentEquals(other.availableVersions)) return false
            if (weaponList != other.weaponList) return false

            return true
        }

        override fun hashCode(): Int {
            var result = enabled.hashCode()
            result = 31 * result + availableVersions.contentHashCode()
            result = 31 * result + weaponList.hashCode()
            return result
        }
    }

    data class WeaponData(
        @SerializedName("WeaponName")
        val weaponName: String,
        @SerializedName("WeaponGroup")
        val weaponGroup: String,
        @SerializedName("maxLevel")
        val maxLevel: Int,
        @SerializedName("changeByLevel")
        val changeByLevel: Boolean,
        @SerializedName("LeftCoolDown")
        val leftCD: Array<Double>,
        @SerializedName("RightCoolDown")
        val rightCD: Array<Double>,
        @SerializedName("CoolDownGroup")
        val cooldownGroup: String
    ) {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (javaClass != other?.javaClass) return false

            other as WeaponData

            if (weaponName != other.weaponName) return false
            if (weaponGroup != other.weaponGroup) return false
            if (maxLevel != other.maxLevel) return false
            if (changeByLevel != other.changeByLevel) return false
            if (!leftCD.contentEquals(other.leftCD)) return false
            if (!rightCD.contentEquals(other.rightCD)) return false
            if (cooldownGroup != other.cooldownGroup) return false

            return true
        }

        override fun hashCode(): Int {
            var result = weaponName.hashCode()
            result = 31 * result + weaponGroup.hashCode()
            result = 31 * result + maxLevel
            result = 31 * result + changeByLevel.hashCode()
            result = 31 * result + leftCD.contentHashCode()
            result = 31 * result + rightCD.contentHashCode()
            result = 31 * result + cooldownGroup.hashCode()
            return result
        }
    }
}