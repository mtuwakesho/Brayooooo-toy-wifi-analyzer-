package com.example.wifihelper.data

import kotlin.math.abs

data class ChannelStat(
    val channel: Int,
    val networks: Int,
    val score: Float,
)

data class ChannelReport(
    val total: Int,
    val stats24: List<ChannelStat>,
    val best24: Int?,
    val stats5: List<ChannelStat>,
    val best5: Int?,
)

object ChannelAnalyzer {

    // Only 1, 6 and 11 do not overlap each other on 2.4 GHz.
    private val CANDIDATES_24 = listOf(1, 6, 11)

    // Non-DFS 5 GHz channels, which work on every router and phone.
    private val CANDIDATES_5 = listOf(36, 40, 44, 48, 149, 153, 157, 161)

    private fun strength(level: Int): Float = ((level + 100) / 60f).coerceIn(0.1f, 1f)

    private fun overlapWeight(distance: Int): Float = when (distance) {
        0 -> 1f
        1 -> 0.75f
        2 -> 0.5f
        3 -> 0.25f
        4 -> 0.1f
        else -> 0f
    }

    private fun score24(aps: List<AccessPoint>, channel: Int): Float =
        aps.map { overlapWeight(abs(it.channel - channel)) * strength(it.level) }.sum()

    private fun score5(aps: List<AccessPoint>, channel: Int): Float =
        aps.filter { it.channel == channel }.map { strength(it.level) }.sum()

    fun analyze(all: List<AccessPoint>): ChannelReport {
        val aps24 = all.filter { it.frequencyMhz in 2400..2500 }
        val aps5 = all.filter { it.frequencyMhz in 5000..5900 }

        val stats24 = (1..13).map { ch ->
            ChannelStat(ch, aps24.count { it.channel == ch }, score24(aps24, ch))
        }
        val best24 = if (aps24.isEmpty()) {
            null
        } else {
            CANDIDATES_24.minByOrNull { score24(aps24, it) }
        }

        val channels5 = (CANDIDATES_5 + aps5.map { it.channel }).distinct().sorted()
        val stats5 = channels5.map { ch ->
            ChannelStat(ch, aps5.count { it.channel == ch }, score5(aps5, ch))
        }
        val best5 = if (aps5.isEmpty()) {
            null
        } else {
            CANDIDATES_5.minByOrNull { score5(aps5, it) }
        }

        return ChannelReport(
            total = all.size,
            stats24 = stats24,
            best24 = best24,
            stats5 = stats5,
            best5 = best5,
        )
    }
}
