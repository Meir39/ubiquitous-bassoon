package com.example.appblocker.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Entity(tableName = "blocked_apps")
@Serializable
data class BlockedApp(
    @PrimaryKey
    val packageName: String,
    val appName: String,
    val blockDurationMinutes: Int,  // 禁止时长(分钟)
    val isActive: Boolean = true,   // 是否启用限制
    val createdAt: Long = System.currentTimeMillis(),
    val lastBlockedAt: Long = 0     // 最后一次被拦截的时间
) {
    // 判断是否在限制时间内
    fun isInBlockPeriod(): Boolean {
        if (!isActive) return false
        val elapsedMinutes = (System.currentTimeMillis() - lastBlockedAt) / (1000 * 60)
        return elapsedMinutes < blockDurationMinutes
    }
    
    // 剩余限制时间(分钟)
    fun remainingBlockMinutes(): Long {
        if (!isActive) return 0
        val elapsedMinutes = (System.currentTimeMillis() - lastBlockedAt) / (1000 * 60)
        return maxOf(0, blockDurationMinutes.toLong() - elapsedMinutes)
    }
}