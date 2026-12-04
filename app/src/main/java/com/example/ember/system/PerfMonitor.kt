package com.example.ember.system

import android.os.Debug
import android.os.SystemClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.io.File

/** One reading. [gpuPercent] is null when the phone doesn't let apps read GPU load. */
data class PerfSample(val cpuPercent: Int, val gpuPercent: Int?, val ramMb: Int)

/**
 * Live CPU / GPU / RAM of *this app* — handy on stage to show the model working.
 *
 *  - CPU: our process's CPU time from /proc/self/stat (no permission needed), as % of all cores.
 *  - GPU: vendor sysfs files. Qualcomm (Adreno) usually allows reading it; many other phones don't → "n/a".
 *  - RAM: our process's PSS, which includes the model's native memory.
 */
object PerfMonitor {

    private val cores = Runtime.getRuntime().availableProcessors()

    private val gpuFiles = listOf(
        "/sys/class/kgsl/kgsl-3d0/gpu_busy_percentage",   // Qualcomm Adreno: "23 %"
        "/sys/kernel/gpu/gpu_busy",                       // some MediaTek / Samsung kernels
        "/sys/devices/platform/gpu/utilization"           // some Mali kernels
    )

    fun samples(intervalMs: Long = 1_000): Flow<PerfSample> = flow {
        var lastCpuTicks = cpuTicks()
        var lastTime = SystemClock.elapsedRealtime()
        while (true) {
            delay(intervalMs)
            val ticks = cpuTicks()
            val now = SystemClock.elapsedRealtime()
            // Ticks are 1/100 s. CPU seconds used ÷ wall seconds ÷ cores = share of the whole CPU.
            val cpuSeconds = (ticks - lastCpuTicks) / 100.0
            val wallSeconds = (now - lastTime) / 1000.0
            val cpu = (cpuSeconds / wallSeconds / cores * 100).toInt().coerceIn(0, 100)
            lastCpuTicks = ticks
            lastTime = now
            emit(PerfSample(cpu, readGpuPercent(), (Debug.getPss() / 1024).toInt()))
        }
    }.flowOn(Dispatchers.IO)

    /** utime + stime (fields 14 and 15) of /proc/self/stat. */
    private fun cpuTicks(): Long = runCatching {
        val fields = File("/proc/self/stat").readText().substringAfterLast(')').trim().split(' ')
        fields[11].toLong() + fields[12].toLong()   // indices shift by 3 after removing "pid (name)"
    }.getOrDefault(0L)

    private fun readGpuPercent(): Int? = gpuFiles.firstNotNullOfOrNull { path ->
        runCatching { File(path).readText().filter { it.isDigit() }.take(3).toInt() }.getOrNull()
    }
}
