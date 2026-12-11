package com.example.data.repository

import com.example.data.model.PredictionSize
import com.example.data.remote.WinGoApiService
import com.example.data.remote.WinGoDrawItem
import java.math.BigInteger
import kotlin.random.Random

class PredictorRepository(
    private val apiService: WinGoApiService = WinGoApiService.create()
) {
    private val bigPool = listOf(5, 6, 7, 8, 9)
    private val smallPool = listOf(0, 1, 2, 3, 4)

    suspend fun fetchHistory(): Result<List<WinGoDrawItem>> = try {
        val response = apiService.getHistory(System.currentTimeMillis())
        val list = response.data?.list.orEmpty()
        if (list.isEmpty()) {
            Result.failure(IllegalStateException("History data unavailable"))
        } else {
            Result.success(list)
        }
    } catch (e: Exception) {
        Result.failure(e)
    }

    fun calculateBasePrediction(history: List<WinGoDrawItem>): PredictionSize {
        if (history.size < 5) {
            return if (Random.nextBoolean()) PredictionSize.BIG else PredictionSize.SMALL
        }
        var bigs = 0
        var smalls = 0
        val count = minOf(10, history.size)
        for (i in 0 until count) {
            val num = history[i].number.toIntOrNull() ?: 0
            val weight = 10 - i
            if (num >= 5) bigs += weight else smalls += weight
        }
        val last3 = history.take(3).map { item ->
            val num = item.number.toIntOrNull() ?: 0
            if (num >= 5) PredictionSize.BIG else PredictionSize.SMALL
        }
        if (last3.size == 3 && last3[0] == last3[1] && last3[1] == last3[2]) {
            return if (last3[0] == PredictionSize.BIG) PredictionSize.SMALL else PredictionSize.BIG
        }
        return if (bigs >= smalls) PredictionSize.BIG else PredictionSize.SMALL
    }

    fun generateNumbers(prediction: PredictionSize): List<Int> {
        val primaryPool = if (prediction == PredictionSize.BIG) bigPool else smallPool
        val secondaryPool = if (prediction == PredictionSize.BIG) smallPool else bigPool
        val num1 = primaryPool[Random.nextInt(primaryPool.size)]
        val num2 = secondaryPool[Random.nextInt(secondaryPool.size)]
        return listOf(num1, num2).sorted()
    }

    fun nextPeriodFrom(latestIssue: String): String {
        return runCatching {
            BigInteger(latestIssue.trim()).add(BigInteger.ONE).toString()
        }.getOrElse { latestIssue }
    }

    fun formatCopyPrediction(period: String, prediction: PredictionSize, numbers: List<Int>): String {
        val suffix = period.takeLast(3).padStart(3, '0')
        val predWord = if (prediction == PredictionSize.BIG) "𝐁𝐈𝐆" else "𝐒𝐌𝐀𝐋𝐋"
        return "🦅 𝐁𝐌𝐖 𝐕𝟔\n⚡ 𝐏𝐄𝐑𝐈𝐎𝐃 » $suffix\n🎯 $predWord » ${numbers.joinToString(" / ")}"
    }
}
