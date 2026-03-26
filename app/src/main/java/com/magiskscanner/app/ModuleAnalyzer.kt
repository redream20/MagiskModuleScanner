package com.magiskscanner.app

import android.util.Log
import java.io.InputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream

/**
 * 危险操作关键字
 */
private val DANGEROUS_SCRIPT_COMMANDS = listOf(
    // 挂载操作
    "mount(",
    "umount(",
    "/sbin/mount",
    "/system/bin/mount",

    // 系统分区文件操作
    "package_extract_dir(\"system\"",
    "package_extract_dir('system'",
    "package_extract_file(\"/system",
    "package_extract_file('/system",

    // 删除系统文件
    "delete(",
    "delete_recursive(",
    "/system/",
    "system/",
    "\\system\\",

    // 修改系统文件权限
    "set_metadata(\"/system",
    "set_metadata('/system",
    "set_metadata_recursive(\"/system",
    "set_metadata_recursive('/system",

    // 软链接到系统分区
    "symlink(\"/system",
    "symlink('/system",

    // SELinux 修改
    "restorecon(",
    "selinux_checks",
    "selinux_relabel",

    // 直接写分区
    "write_raw_image(",
    "write_raw_partition(",

    // 危险二进制
    "run_program(\"/sbin/",
    "run_program(\"/system/",
)

/**
 * 系统分区相关目录
 */
private val SYSTEM_PARTITION_PATHS = listOf(
    "system/app/",
    "system/priv-app/",
    "system/build.prop",
    "system/etc/",
    "system/lib/",
    "system/lib64/",
    "system/vendor/",
    "system/fonts/",
    "system/media/",
    "system/framework/",
    "system/bin/",
    "system/xbin/",
)

/**
 * 低风险操作（通常安全）
 */
private val LOW_RISK_PATTERNS = listOf(
    "module.prop",
    "post-fs-data.sh",
    "service.sh",
    "system/etc/magisk/",
    "system/adb_keys",
    "META-INF/com/google/android/",
)

/**
 * 分析结果
 */
data class AnalysisResult(
    val fileName: String,
    val riskLevel: RiskLevel,
    val systemModification: Boolean,
    val dangerousCommands: List<String>,
    val systemFiles: List<String>,
    val warnings: List<String>,
    val moduleInfo: ModuleInfo?,
)

/**
 * 风险等级
 */
enum class RiskLevel {
    SAFE,           // 安全
    LOW_RISK,       // 低风险
    HIGH_RISK,      // 高风险
    DANGEROUS       // 危险
}

/**
 * 模块信息
 */
data class ModuleInfo(
    val name: String,
    val version: String?,
    val author: String?,
    val description: String?,
    val minMagiskVersion: String?,
)

/**
 * Magisk 模块分析器
 */
object ModuleAnalyzer {

    private const val TAG = "ModuleAnalyzer"

    /**
     * 分析 ZIP 文件
     */
    fun analyze(inputStream: InputStream, fileName: String): AnalysisResult {
        val dangerousCommands = mutableListOf<String>()
        val systemFiles = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        var moduleInfo: ModuleInfo? = null
        var hasSystemModification = false
        var hasDirectDangerousOps = false

        try {
            ZipInputStream(inputStream).use { zis ->
                var entry: ZipEntry? = zis.nextEntry

                while (entry != null) {
                    val entryName = entry.name.lowercase()

                    // 检查 system 分区文件
                    for (sysPath in SYSTEM_PARTITION_PATHS) {
                        if (entryName.startsWith(sysPath.lowercase())) {
                            systemFiles.add(entry.name)
                            hasSystemModification = true
                            break
                        }
                    }

                    // 检查 updater-script 危险命令
                    if (entryName.endsWith("updater-script") ||
                        entryName.endsWith("updater_script")) {
                        val content = zis.bufferedReader().readText()

                        for (cmd in DANGEROUS_SCRIPT_COMMANDS) {
                            if (content.contains(cmd, ignoreCase = true)) {
                                dangerousCommands.add(cmd)
                                if (cmd.contains("mount") || cmd.contains("delete") ||
                                    cmd.contains("extract_dir(\"system") || cmd.contains("extract_dir('system")) {
                                    hasDirectDangerousOps = true
                                }
                            }
                        }

                        // 特定检测：检测是否修改了 system 分区
                        if (content.contains("mount(\"system", ignoreCase = true) ||
                            content.contains("mount('system", ignoreCase = true) ||
                            content.contains("package_extract_dir(\"system", ignoreCase = true) ||
                            content.contains("package_extract_dir('system", ignoreCase = true)) {
                            hasSystemModification = true
                        }
                    }

                    // 读取 module.prop
                    if (entryName == "module.prop") {
                        val content = zis.bufferedReader().readText()
                        moduleInfo = parseModuleProp(content)
                    }

                    // 低风险检测
                    for (pattern in LOW_RISK_PATTERNS) {
                        if (entryName.contains(pattern.lowercase()) &&
                            !entryName.contains("system/app/") &&
                            !entryName.contains("system/priv-app/")) {
                            warnings.add("包含: $entryName")
                        }
                    }

                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "分析失败: ${e.message}", e)
        }

        // 确定风险等级
        val riskLevel = when {
            hasDirectDangerousOps -> RiskLevel.DANGEROUS
            hasSystemModification && dangerousCommands.isNotEmpty() -> RiskLevel.HIGH_RISK
            hasSystemModification -> RiskLevel.HIGH_RISK
            systemFiles.isNotEmpty() -> RiskLevel.LOW_RISK
            warnings.isNotEmpty() -> RiskLevel.LOW_RISK
            else -> RiskLevel.SAFE
        }

        return AnalysisResult(
            fileName = fileName,
            riskLevel = riskLevel,
            systemModification = hasSystemModification,
            dangerousCommands = dangerousCommands.distinct(),
            systemFiles = systemFiles.distinct(),
            warnings = warnings.distinct(),
            moduleInfo = moduleInfo
        )
    }

    /**
     * 解析 module.prop
     */
    private fun parseModuleProp(content: String): ModuleInfo? {
        if (content.isBlank()) return null

        val props = mutableMapOf<String, String>()
        content.lines().forEach { line ->
            val trimmed = line.trim()
            if (trimmed.isNotEmpty() && !trimmed.startsWith("#")) {
                val parts = trimmed.split("=", limit = 2)
                if (parts.size == 2) {
                    props[parts[0].trim()] = parts[1].trim()
                }
            }
        }

        return ModuleInfo(
            name = props["name"] ?: "未知",
            version = props["version"],
            author = props["author"],
            description = props["description"],
            minMagiskVersion = props["minMagiskVersion"]
        )
    }
}
