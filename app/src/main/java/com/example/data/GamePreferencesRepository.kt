package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.game.model.BoosterInventory
import com.example.game.model.BubbleSkin
import com.example.game.model.CannonSkin
import com.example.game.model.GameTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.bubbleDataStore by preferencesDataStore(name = "bubble_pop_kingdom_prefs")

data class PlayerProfile(
    val highestUnlockedLevel: Int = 1,
    val currentLevel: Int = 1,
    val coins: Int = 250,
    val boosters: BoosterInventory = BoosterInventory(),
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val musicVolume: Float = 0.72f,
    val sfxVolume: Float = 0.85f,
    val vibrationEnabled: Boolean = true,
    val colorBlindSymbols: Boolean = false,
    val levelStars: Map<Int, Int> = emptyMap(),
    val dailyStreak: Int = 0,
    val lastDailyClaimDay: Long = -1L,
    val selectedBubbleSkin: BubbleSkin = BubbleSkin.CLASSIC,
    val unlockedBubbleSkins: Set<BubbleSkin> = setOf(BubbleSkin.CLASSIC),
    val selectedCannonSkin: CannonSkin = CannonSkin.ROYAL_GOLD,
    val unlockedCannonSkins: Set<CannonSkin> = setOf(CannonSkin.ROYAL_GOLD),
    val selectedTheme: GameTheme = GameTheme.STARLIT_CASTLE,
    val unlockedThemes: Set<GameTheme> = setOf(GameTheme.STARLIT_CASTLE),
    val totalPopped: Int = 0,
    val bestCombo: Int = 0,
    val totalLevelsWon: Int = 0,
    val claimedAchievements: Set<String> = emptySet()
)

interface GameProgressStore {
    val profileFlow: Flow<PlayerProfile>
    suspend fun updateSettings(
        soundEnabled: Boolean? = null,
        musicEnabled: Boolean? = null,
        musicVolume: Float? = null,
        sfxVolume: Float? = null,
        vibrationEnabled: Boolean? = null,
        colorBlindSymbols: Boolean? = null
    )
    suspend fun saveBoostersAndCoins(boosters: BoosterInventory, coins: Int)
    suspend fun recordLevelComplete(level: Int, stars: Int, coinsEarned: Int)
    suspend fun recordPopStats(poppedDelta: Int, shotCombo: Int)
    suspend fun setCurrentLevel(level: Int)
    suspend fun claimDailyReward(
        epochDay: Long,
        bonusCoins: Int,
        newStreak: Int,
        updatedBoosters: BoosterInventory
    )
    suspend fun saveCustomization(
        selectedBubbleSkin: BubbleSkin,
        unlockedBubbleSkins: Set<BubbleSkin>,
        selectedCannonSkin: CannonSkin,
        unlockedCannonSkins: Set<CannonSkin>,
        selectedTheme: GameTheme,
        unlockedThemes: Set<GameTheme>,
        coins: Int
    )
    suspend fun claimAchievement(achievementId: String, rewardCoins: Int)
    suspend fun resetAllProgress()
}

class GamePreferencesRepository(private val context: Context) : GameProgressStore {

    private object Keys {
        val HIGHEST_LEVEL = intPreferencesKey("highest_unlocked_level")
        val CURRENT_LEVEL = intPreferencesKey("current_level")
        val COINS = intPreferencesKey("coins")
        val BOOSTER_SWAP = intPreferencesKey("booster_swap")
        val BOOSTER_AIM = intPreferencesKey("booster_aim")
        val BOOSTER_RAINBOW = intPreferencesKey("booster_rainbow")
        val BOOSTER_BOMB = intPreferencesKey("booster_bomb")
        val BOOSTER_EXTRA_SHOTS = intPreferencesKey("booster_extra_shots")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val MUSIC_ENABLED = booleanPreferencesKey("music_enabled")
        val MUSIC_VOLUME = floatPreferencesKey("music_volume")
        val SFX_VOLUME = floatPreferencesKey("sfx_volume")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val COLORBLIND_SYMBOLS = booleanPreferencesKey("colorblind_symbols")
        val LEVEL_STARS = stringPreferencesKey("level_stars")
        val DAILY_STREAK = intPreferencesKey("daily_streak")
        val LAST_DAILY_DAY = longPreferencesKey("last_daily_day")
        val SELECTED_BUBBLE_SKIN = stringPreferencesKey("selected_bubble_skin")
        val UNLOCKED_BUBBLE_SKINS = stringPreferencesKey("unlocked_bubble_skins")
        val SELECTED_CANNON_SKIN = stringPreferencesKey("selected_cannon_skin")
        val UNLOCKED_CANNON_SKINS = stringPreferencesKey("unlocked_cannon_skins")
        val SELECTED_THEME = stringPreferencesKey("selected_theme")
        val UNLOCKED_THEMES = stringPreferencesKey("unlocked_themes")
        val TOTAL_POPPED = intPreferencesKey("total_popped")
        val BEST_COMBO = intPreferencesKey("best_combo")
        val TOTAL_LEVELS_WON = intPreferencesKey("total_levels_won")
        val CLAIMED_ACHIEVEMENTS = stringPreferencesKey("claimed_achievements")
    }

    override val profileFlow: Flow<PlayerProfile> = context.bubbleDataStore.data.map { prefs ->
        val selBubble = runCatching {
            BubbleSkin.valueOf(prefs[Keys.SELECTED_BUBBLE_SKIN] ?: BubbleSkin.CLASSIC.name)
        }.getOrDefault(BubbleSkin.CLASSIC)
        val unlockedBubbles = decodeBubbleSkins(prefs[Keys.UNLOCKED_BUBBLE_SKINS]) + BubbleSkin.CLASSIC

        val selCannon = runCatching {
            CannonSkin.valueOf(prefs[Keys.SELECTED_CANNON_SKIN] ?: CannonSkin.ROYAL_GOLD.name)
        }.getOrDefault(CannonSkin.ROYAL_GOLD)
        val unlockedCannons = decodeCannonSkins(prefs[Keys.UNLOCKED_CANNON_SKINS]) + CannonSkin.ROYAL_GOLD

        val selTheme = runCatching {
            GameTheme.valueOf(prefs[Keys.SELECTED_THEME] ?: GameTheme.STARLIT_CASTLE.name)
        }.getOrDefault(GameTheme.STARLIT_CASTLE)
        val unlockedThemes = decodeThemes(prefs[Keys.UNLOCKED_THEMES]) + GameTheme.STARLIT_CASTLE

        val claimedAch = prefs[Keys.CLAIMED_ACHIEVEMENTS]
            ?.split(",")
            ?.filter { it.isNotBlank() }
            ?.toSet()
            ?: emptySet()

        PlayerProfile(
            highestUnlockedLevel = prefs[Keys.HIGHEST_LEVEL] ?: 1,
            currentLevel = prefs[Keys.CURRENT_LEVEL] ?: 1,
            coins = prefs[Keys.COINS] ?: 250,
            boosters = BoosterInventory(
                swap = prefs[Keys.BOOSTER_SWAP] ?: 3,
                aimAssist = prefs[Keys.BOOSTER_AIM] ?: 3,
                rainbow = prefs[Keys.BOOSTER_RAINBOW] ?: 2,
                bomb = prefs[Keys.BOOSTER_BOMB] ?: 2,
                extraShots = prefs[Keys.BOOSTER_EXTRA_SHOTS] ?: 1
            ),
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            musicEnabled = prefs[Keys.MUSIC_ENABLED] ?: true,
            musicVolume = prefs[Keys.MUSIC_VOLUME] ?: 0.72f,
            sfxVolume = prefs[Keys.SFX_VOLUME] ?: 0.85f,
            vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
            colorBlindSymbols = prefs[Keys.COLORBLIND_SYMBOLS] ?: false,
            levelStars = decodeStars(prefs[Keys.LEVEL_STARS].orEmpty()),
            dailyStreak = prefs[Keys.DAILY_STREAK] ?: 0,
            lastDailyClaimDay = prefs[Keys.LAST_DAILY_DAY] ?: -1L,
            selectedBubbleSkin = selBubble,
            unlockedBubbleSkins = unlockedBubbles,
            selectedCannonSkin = selCannon,
            unlockedCannonSkins = unlockedCannons,
            selectedTheme = selTheme,
            unlockedThemes = unlockedThemes,
            totalPopped = prefs[Keys.TOTAL_POPPED] ?: 0,
            bestCombo = prefs[Keys.BEST_COMBO] ?: 0,
            totalLevelsWon = prefs[Keys.TOTAL_LEVELS_WON] ?: 0,
            claimedAchievements = claimedAch
        )
    }

    override suspend fun updateSettings(
        soundEnabled: Boolean?,
        musicEnabled: Boolean?,
        musicVolume: Float?,
        sfxVolume: Float?,
        vibrationEnabled: Boolean?,
        colorBlindSymbols: Boolean?
    ) {
        context.bubbleDataStore.edit { prefs ->
            soundEnabled?.let { prefs[Keys.SOUND_ENABLED] = it }
            musicEnabled?.let { prefs[Keys.MUSIC_ENABLED] = it }
            musicVolume?.let { prefs[Keys.MUSIC_VOLUME] = it.coerceIn(0f, 1f) }
            sfxVolume?.let { prefs[Keys.SFX_VOLUME] = it.coerceIn(0f, 1f) }
            vibrationEnabled?.let { prefs[Keys.VIBRATION_ENABLED] = it }
            colorBlindSymbols?.let { prefs[Keys.COLORBLIND_SYMBOLS] = it }
        }
    }

    override suspend fun saveBoostersAndCoins(boosters: BoosterInventory, coins: Int) {
        context.bubbleDataStore.edit { prefs ->
            prefs[Keys.BOOSTER_SWAP] = boosters.swap
            prefs[Keys.BOOSTER_AIM] = boosters.aimAssist
            prefs[Keys.BOOSTER_RAINBOW] = boosters.rainbow
            prefs[Keys.BOOSTER_BOMB] = boosters.bomb
            prefs[Keys.BOOSTER_EXTRA_SHOTS] = boosters.extraShots
            prefs[Keys.COINS] = coins.coerceAtLeast(0)
        }
    }

    override suspend fun recordLevelComplete(level: Int, stars: Int, coinsEarned: Int) {
        context.bubbleDataStore.edit { prefs ->
            val currHighest = prefs[Keys.HIGHEST_LEVEL] ?: 1
            val nextUnlocked = maxOf(currHighest, level + 1)
            prefs[Keys.HIGHEST_LEVEL] = nextUnlocked
            prefs[Keys.CURRENT_LEVEL] = level + 1
            val currCoins = prefs[Keys.COINS] ?: 250
            prefs[Keys.COINS] = currCoins + coinsEarned
            prefs[Keys.TOTAL_LEVELS_WON] = (prefs[Keys.TOTAL_LEVELS_WON] ?: 0) + 1
            val starsMap = decodeStars(prefs[Keys.LEVEL_STARS].orEmpty()).toMutableMap()
            val prev = starsMap[level] ?: 0
            starsMap[level] = maxOf(prev, stars.coerceIn(1, 3))
            prefs[Keys.LEVEL_STARS] = encodeStars(starsMap)
        }
    }

    override suspend fun recordPopStats(poppedDelta: Int, shotCombo: Int) {
        if (poppedDelta <= 0 && shotCombo <= 0) return
        context.bubbleDataStore.edit { prefs ->
            prefs[Keys.TOTAL_POPPED] = (prefs[Keys.TOTAL_POPPED] ?: 0) + poppedDelta
            prefs[Keys.BEST_COMBO] = maxOf(prefs[Keys.BEST_COMBO] ?: 0, shotCombo)
        }
    }

    override suspend fun setCurrentLevel(level: Int) {
        context.bubbleDataStore.edit { prefs ->
            prefs[Keys.CURRENT_LEVEL] = level.coerceAtLeast(1)
        }
    }

    override suspend fun claimDailyReward(
        epochDay: Long,
        bonusCoins: Int,
        newStreak: Int,
        updatedBoosters: BoosterInventory
    ) {
        context.bubbleDataStore.edit { prefs ->
            prefs[Keys.LAST_DAILY_DAY] = epochDay
            prefs[Keys.DAILY_STREAK] = newStreak
            prefs[Keys.COINS] = (prefs[Keys.COINS] ?: 250) + bonusCoins
            prefs[Keys.BOOSTER_SWAP] = updatedBoosters.swap
            prefs[Keys.BOOSTER_AIM] = updatedBoosters.aimAssist
            prefs[Keys.BOOSTER_RAINBOW] = updatedBoosters.rainbow
            prefs[Keys.BOOSTER_BOMB] = updatedBoosters.bomb
            prefs[Keys.BOOSTER_EXTRA_SHOTS] = updatedBoosters.extraShots
        }
    }

    override suspend fun saveCustomization(
        selectedBubbleSkin: BubbleSkin,
        unlockedBubbleSkins: Set<BubbleSkin>,
        selectedCannonSkin: CannonSkin,
        unlockedCannonSkins: Set<CannonSkin>,
        selectedTheme: GameTheme,
        unlockedThemes: Set<GameTheme>,
        coins: Int
    ) {
        context.bubbleDataStore.edit { prefs ->
            prefs[Keys.SELECTED_BUBBLE_SKIN] = selectedBubbleSkin.name
            prefs[Keys.UNLOCKED_BUBBLE_SKINS] = unlockedBubbleSkins.joinToString(",") { it.name }
            prefs[Keys.SELECTED_CANNON_SKIN] = selectedCannonSkin.name
            prefs[Keys.UNLOCKED_CANNON_SKINS] = unlockedCannonSkins.joinToString(",") { it.name }
            prefs[Keys.SELECTED_THEME] = selectedTheme.name
            prefs[Keys.UNLOCKED_THEMES] = unlockedThemes.joinToString(",") { it.name }
            prefs[Keys.COINS] = coins.coerceAtLeast(0)
        }
    }

    override suspend fun claimAchievement(achievementId: String, rewardCoins: Int) {
        context.bubbleDataStore.edit { prefs ->
            val current = prefs[Keys.CLAIMED_ACHIEVEMENTS]
                ?.split(",")
                ?.filter { it.isNotBlank() }
                ?.toMutableSet()
                ?: mutableSetOf()
            if (current.add(achievementId)) {
                prefs[Keys.CLAIMED_ACHIEVEMENTS] = current.joinToString(",")
                prefs[Keys.COINS] = (prefs[Keys.COINS] ?: 250) + rewardCoins
            }
        }
    }

    override suspend fun resetAllProgress() {
        context.bubbleDataStore.edit { prefs ->
            val sound = prefs[Keys.SOUND_ENABLED] ?: true
            val music = prefs[Keys.MUSIC_ENABLED] ?: true
            val musicVol = prefs[Keys.MUSIC_VOLUME] ?: 0.72f
            val sfxVol = prefs[Keys.SFX_VOLUME] ?: 0.85f
            val vib = prefs[Keys.VIBRATION_ENABLED] ?: true
            val cb = prefs[Keys.COLORBLIND_SYMBOLS] ?: false
            prefs.clear()
            prefs[Keys.SOUND_ENABLED] = sound
            prefs[Keys.MUSIC_ENABLED] = music
            prefs[Keys.MUSIC_VOLUME] = musicVol
            prefs[Keys.SFX_VOLUME] = sfxVol
            prefs[Keys.VIBRATION_ENABLED] = vib
            prefs[Keys.COLORBLIND_SYMBOLS] = cb
        }
    }

    private fun decodeStars(raw: String): Map<Int, Int> {
        if (raw.isBlank()) return emptyMap()
        val result = mutableMapOf<Int, Int>()
        for (entry in raw.split(",")) {
            val parts = entry.split(":")
            if (parts.size == 2) {
                val lvl = parts[0].toIntOrNull()
                val st = parts[1].toIntOrNull()
                if (lvl != null && st != null) {
                    result[lvl] = st
                }
            }
        }
        return result
    }

    private fun encodeStars(map: Map<Int, Int>): String {
        return map.entries.joinToString(",") { "${it.key}:${it.value}" }
    }

    private fun decodeBubbleSkins(raw: String?): Set<BubbleSkin> {
        if (raw.isNullOrBlank()) return emptySet()
        return raw.split(",").mapNotNull { runCatching { BubbleSkin.valueOf(it) }.getOrNull() }.toSet()
    }

    private fun decodeCannonSkins(raw: String?): Set<CannonSkin> {
        if (raw.isNullOrBlank()) return emptySet()
        return raw.split(",").mapNotNull { runCatching { CannonSkin.valueOf(it) }.getOrNull() }.toSet()
    }

    private fun decodeThemes(raw: String?): Set<GameTheme> {
        if (raw.isNullOrBlank()) return emptySet()
        return raw.split(",").mapNotNull { runCatching { GameTheme.valueOf(it) }.getOrNull() }.toSet()
    }
}
