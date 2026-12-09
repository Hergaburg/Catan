package com.example.data

import com.example.model.CareerStats
import com.example.model.MatchHistoryEntry
import java.io.File

/**
 * Pure local on-device career statistics store with atomic file writes.
 * Persists lifetime match records, streaks, expansion wins, and recent chronicles.
 */
class LocalCareerStatsStore(private val saveDir: File) {

    companion object {
        private const val STATS_FILE_NAME = "career_stats.json"
        private const val MAX_RECENT_MATCHES = 10
    }

    private val statsFile: File
        get() = File(saveDir, STATS_FILE_NAME)

    @Synchronized
    fun load(): CareerStats {
        val file = statsFile
        if (!file.exists()) return CareerStats()
        return runCatching {
            val raw = file.readText(Charsets.UTF_8)
            decode(raw) ?: CareerStats()
        }.getOrDefault(CareerStats())
    }

    @Synchronized
    fun recordMatch(
        won: Boolean,
        winnerName: String,
        localVp: Int,
        vpTarget: Int,
        turns: Int,
        expansionName: String,
        playerCount: Int,
        difficultyName: String,
        resourcesHarvested: Int,
        tradesCompleted: Int,
        robberSteals: Int,
        heldLongestRoad: Boolean,
        heldLargestArmy: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): CareerStats {
        val prev = load()
        val safeTurns = turns.coerceAtLeast(1)
        val newStreak = if (won) prev.currentWinStreak + 1 else 0
        val newBestStreak = maxOf(prev.bestWinStreak, newStreak)
        val newFastestWin = if (won) {
            prev.fastestWinTurns?.let { minOf(it, safeTurns) } ?: safeTurns
        } else {
            prev.fastestWinTurns
        }
        val updatedExpWins = if (won) {
            prev.winsByExpansion + (expansionName to ((prev.winsByExpansion[expansionName] ?: 0) + 1))
        } else {
            prev.winsByExpansion
        }
        val entry = MatchHistoryEntry(
            timestampMillis = nowMillis,
            won = won,
            winnerName = winnerName,
            localVp = localVp,
            vpTarget = vpTarget,
            turns = safeTurns,
            expansionName = expansionName,
            playerCount = playerCount,
            difficultyName = difficultyName
        )
        val updated = CareerStats(
            matchesPlayed = prev.matchesPlayed + 1,
            matchesWon = prev.matchesWon + if (won) 1 else 0,
            currentWinStreak = newStreak,
            bestWinStreak = newBestStreak,
            totalVpEarned = prev.totalVpEarned + localVp.coerceAtLeast(0),
            highestVpInMatch = maxOf(prev.highestVpInMatch, localVp.coerceAtLeast(0)),
            fastestWinTurns = newFastestWin,
            totalTurnsPlayed = prev.totalTurnsPlayed + safeTurns,
            totalResourcesHarvested = prev.totalResourcesHarvested + resourcesHarvested.coerceAtLeast(0),
            totalTradesCompleted = prev.totalTradesCompleted + tradesCompleted.coerceAtLeast(0),
            totalRobberSteals = prev.totalRobberSteals + robberSteals.coerceAtLeast(0),
            longestRoadAwards = prev.longestRoadAwards + if (heldLongestRoad) 1 else 0,
            largestArmyAwards = prev.largestArmyAwards + if (heldLargestArmy) 1 else 0,
            winsByExpansion = updatedExpWins,
            recentMatches = (listOf(entry) + prev.recentMatches).take(MAX_RECENT_MATCHES)
        )
        save(updated)
        return updated
    }

    @Synchronized
    fun reset(): CareerStats {
        val empty = CareerStats()
        runCatching {
            if (statsFile.exists()) statsFile.delete()
        }
        return empty
    }

    private fun save(stats: CareerStats) {
        runCatching {
            if (!saveDir.exists()) saveDir.mkdirs()
            val json = encode(stats)
            val target = statsFile
            val tmp = File(saveDir, "${target.name}.tmp")
            tmp.writeText(json, Charsets.UTF_8)
            if (target.exists() && !tmp.renameTo(target)) {
                target.writeText(json, Charsets.UTF_8)
                tmp.delete()
            } else if (!target.exists()) {
                tmp.renameTo(target)
            }
        }
    }

    private fun encode(stats: CareerStats): String {
        val root = linkedMapOf<String, Any?>(
            "version" to 1,
            "matchesPlayed" to stats.matchesPlayed,
            "matchesWon" to stats.matchesWon,
            "currentWinStreak" to stats.currentWinStreak,
            "bestWinStreak" to stats.bestWinStreak,
            "totalVpEarned" to stats.totalVpEarned,
            "highestVpInMatch" to stats.highestVpInMatch,
            "fastestWinTurns" to stats.fastestWinTurns,
            "totalTurnsPlayed" to stats.totalTurnsPlayed,
            "totalResourcesHarvested" to stats.totalResourcesHarvested,
            "totalTradesCompleted" to stats.totalTradesCompleted,
            "totalRobberSteals" to stats.totalRobberSteals,
            "longestRoadAwards" to stats.longestRoadAwards,
            "largestArmyAwards" to stats.largestArmyAwards,
            "winsByExpansion" to stats.winsByExpansion,
            "recentMatches" to stats.recentMatches.map { m ->
                linkedMapOf(
                    "timestampMillis" to m.timestampMillis,
                    "won" to m.won,
                    "winnerName" to m.winnerName,
                    "localVp" to m.localVp,
                    "vpTarget" to m.vpTarget,
                    "turns" to m.turns,
                    "expansionName" to m.expansionName,
                    "playerCount" to m.playerCount,
                    "difficultyName" to m.difficultyName
                )
            }
        )
        return SaveJsonCodec.writeJson(root)
    }

    @Suppress("UNCHECKED_CAST")
    private fun decode(raw: String): CareerStats? {
        val root = SaveJsonCodec.parseJson(raw) as? Map<String, Any?> ?: return null
        val expMap = (root["winsByExpansion"] as? Map<String, Any?>)?.entries?.mapNotNull { (k, v) ->
            val cnt = (v as? Number)?.toInt() ?: return@mapNotNull null
            k to cnt
        }?.toMap() ?: emptyMap()

        val recent = (root["recentMatches"] as? List<Any?>)?.mapNotNull { item ->
            val m = item as? Map<String, Any?> ?: return@mapNotNull null
            MatchHistoryEntry(
                timestampMillis = (m["timestampMillis"] as? Number)?.toLong() ?: 0L,
                won = (m["won"] as? Boolean) ?: false,
                winnerName = (m["winnerName"] as? String) ?: "Player",
                localVp = (m["localVp"] as? Number)?.toInt() ?: 0,
                vpTarget = (m["vpTarget"] as? Number)?.toInt() ?: 10,
                turns = (m["turns"] as? Number)?.toInt() ?: 1,
                expansionName = (m["expansionName"] as? String) ?: "Classic",
                playerCount = (m["playerCount"] as? Number)?.toInt() ?: 4,
                difficultyName = (m["difficultyName"] as? String) ?: "Medium"
            )
        } ?: emptyList()

        return CareerStats(
            matchesPlayed = (root["matchesPlayed"] as? Number)?.toInt() ?: 0,
            matchesWon = (root["matchesWon"] as? Number)?.toInt() ?: 0,
            currentWinStreak = (root["currentWinStreak"] as? Number)?.toInt() ?: 0,
            bestWinStreak = (root["bestWinStreak"] as? Number)?.toInt() ?: 0,
            totalVpEarned = (root["totalVpEarned"] as? Number)?.toInt() ?: 0,
            highestVpInMatch = (root["highestVpInMatch"] as? Number)?.toInt() ?: 0,
            fastestWinTurns = (root["fastestWinTurns"] as? Number)?.toInt(),
            totalTurnsPlayed = (root["totalTurnsPlayed"] as? Number)?.toInt() ?: 0,
            totalResourcesHarvested = (root["totalResourcesHarvested"] as? Number)?.toInt() ?: 0,
            totalTradesCompleted = (root["totalTradesCompleted"] as? Number)?.toInt() ?: 0,
            totalRobberSteals = (root["totalRobberSteals"] as? Number)?.toInt() ?: 0,
            longestRoadAwards = (root["longestRoadAwards"] as? Number)?.toInt() ?: 0,
            largestArmyAwards = (root["largestArmyAwards"] as? Number)?.toInt() ?: 0,
            winsByExpansion = expMap,
            recentMatches = recent
        )
    }
}
