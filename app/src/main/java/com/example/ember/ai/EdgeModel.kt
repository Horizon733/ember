package com.example.ember.ai

import android.app.ActivityManager
import android.content.Context
import java.io.File

/**
 * The on-device models Ember can run, smallest first.
 * All are LiteRT-LM builds from huggingface.co/litert-community (ungated, no login needed).
 *
 * [minRamGb] enforces device tiers: a model is only offered if the phone has at least that much RAM.
 * (Phones report a bit less than the box says — an "8 GB" phone shows ~7.4 GB — so thresholds sit below.)
 */
enum class EdgeModel(
    val label: String,
    val fileName: String,
    val sizeMb: Int,
    val minRamGb: Double,
    /** Max tokens (prompt + reply). Small models are built with a short KV cache, so keep it small too. */
    val maxTokens: Int,
    val repo: String,
    /** Qwen3 "thinks out loud" before answering unless told not to. We turn that off for speed and clean JSON. */
    val disableThinking: Boolean = false
) {
    QWEN3_0_6B(
        label = "Qwen3 0.6B",
        fileName = "qwen3_0.6b_nothink_q4_block32_ekv1280.litertlm",   // "nothink" build: answers directly
        sizeMb = 347,
        minRamGb = 0.0,          // runs anywhere
        maxTokens = 1280,
        repo = "litert-community/Qwen3-0.6B-int4"
    ),
    QWEN3_1_7B(
        label = "Qwen3 1.7B",
        fileName = "Qwen3-1.7B_dynamic_wi4b32_afp32.litertlm",
        sizeMb = 977,
        minRamGb = 5.5,          // 6 GB+ phones
        maxTokens = 2048,
        repo = "litert-community/Qwen3-1.7B",
        disableThinking = true
    ),
    GEMMA_4_E2B(
        label = "Gemma 4 E2B",
        fileName = "gemma-4-E2B-it.litertlm",
        sizeMb = 2588,
        minRamGb = 11.0,         // 12 GB+ phones (8 GB phones run out of memory)
        maxTokens = 4096,
        repo = "litert-community/gemma-4-E2B-it-litert-lm"
    );

    val downloadUrl: String get() = "https://huggingface.co/$repo/resolve/main/$fileName"

    /** Small context window → shorter prompts, fewer tools, greedy decoding. */
    val compact: Boolean get() = maxTokens < 4096

    /**
     * How many characters of journal/task/calendar context fit in the prompt (~4 chars per token).
     * Roughly a third of the window — the rest is the system prompt, the question and the reply.
     */
    val contextChars: Int get() = maxTokens * 4 / 3

    /** Where a bundled copy lives inside the APK (app/src/main/assets/models/…), if you packed it. */
    val assetPath: String get() = "models/$fileName"
}

/** Reads the phone's hardware once and decides which models it may run. */
object DeviceTier {

    fun totalRamGb(context: Context): Double {
        val info = ActivityManager.MemoryInfo()
        context.getSystemService(ActivityManager::class.java).getMemoryInfo(info)
        return info.totalMem / 1_073_741_824.0
    }

    /** True if the GPU driver LiteRT-LM uses (OpenCL) exists. Shown in the UI; CPU stays the default. */
    fun hasGpu(): Boolean = listOf("/vendor/lib64/libOpenCL.so", "/system/vendor/lib64/libOpenCL.so", "/system/lib64/libOpenCL.so")
        .any { File(it).exists() }

    fun isAllowed(model: EdgeModel, context: Context): Boolean = totalRamGb(context) >= model.minRamGb

    /** The biggest model this phone is allowed to run. */
    fun recommended(context: Context): EdgeModel =
        EdgeModel.entries.last { isAllowed(it, context) }
}
