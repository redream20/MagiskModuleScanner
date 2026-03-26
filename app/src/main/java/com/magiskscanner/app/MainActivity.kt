package com.magiskscanner.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 主界面
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                MagiskScannerApp()
            }
        }
    }
}

/**
 * ViewModel
 */
@OptIn(ExperimentalMaterial3Api::class)
class ScannerViewModel : ViewModel() {
    var analysisResult by mutableStateOf<AnalysisResult?>(null)
        private set

    var isAnalyzing by mutableStateOf(false)
        private set

    var selectedFileName by mutableStateOf<String?>(null)
        private set

    fun analyzeZip(uri: Uri, context: android.content.Context) {
        isAnalyzing = true
        analysisResult = null

        kotlinx.coroutines.MainScope().launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { inputStream ->
                        val fileName = uri.lastPathSegment ?: "unknown.zip"
                        selectedFileName = fileName
                        ModuleAnalyzer.analyze(inputStream, fileName)
                    }
                }
                analysisResult = result
            } catch (e: Exception) {
                Toast.makeText(context, "分析失败: ${e.message}", Toast.LENGTH_LONG).show()
            } finally {
                isAnalyzing = false
            }
        }
    }

    fun reset() {
        analysisResult = null
        selectedFileName = null
        isAnalyzing = false
    }
}

/**
 * 主题颜色
 */
object AppColors {
    val SafeGreen = Color(0xFF4CAF50)
    val LowRiskYellow = Color(0xFFFFC107)
    val HighRiskOrange = Color(0xFFFF9800)
    val DangerousRed = Color(0xFFF44336)
    val Background = Color(0xFFF5F5F5)
    val CardBackground = Color.White
}

/**
 * 主应用界面
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MagiskScannerApp(viewModel: ScannerViewModel = viewModel()) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    // 文件选择器
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let {
            viewModel.analyzeZip(it, context)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Magisk模块扫描器",
                        fontWeight = FontWeight.Bold
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = Color.White
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(AppColors.Background)
                .padding(16.dp)
                .verticalScroll(scrollState),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Logo区域
            Icon(
                imageVector = Icons.Default.Security,
                contentDescription = "安全图标",
                modifier = Modifier
                    .size(80.dp)
                    .padding(bottom = 16.dp),
                tint = MaterialTheme.colorScheme.primary
            )

            Text(
                text = "Magisk模块安全检测",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black87
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "分析ZIP文件，检测是否会修改系统分区",
                fontSize = 14.sp,
                color = Color.Gray,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(24.dp))

            // 选择文件按钮
            if (viewModel.analysisResult == null && !viewModel.isAnalyzing) {
                Button(
                    onClick = {
                        filePickerLauncher.launch(arrayOf("application/zip", "*/*"))
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.FolderOpen,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("选择Magisk模块ZIP", fontSize = 16.sp)
                }
            }

            // 加载中
            if (viewModel.isAnalyzing) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(48.dp),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "正在分析模块...",
                            fontSize = 16.sp,
                            color = Color.Black87
                        )
                    }
                }
            }

            // 分析结果
            viewModel.analysisResult?.let { result ->
                AnalysisResultCard(result = result)

                Spacer(modifier = Modifier.height(16.dp))

                // 重新选择按钮
                OutlinedButton(
                    onClick = {
                        viewModel.reset()
                        filePickerLauncher.launch(arrayOf("application/zip", "*/*"))
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("分析其他模块")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 说明
            InfoSection()
        }
    }
}

/**
 * 分析结果卡片
 */
@Composable
fun AnalysisResultCard(result: AnalysisResult) {
    val (icon, color, title, description) = when (result.riskLevel) {
        RiskLevel.SAFE -> listOf(
            Icons.Default.CheckCircle,
            AppColors.SafeGreen,
            "✅ 安全",
            "该模块不会修改系统分区，可以放心刷入"
        )
        RiskLevel.LOW_RISK -> listOf(
            Icons.Default.Info,
            AppColors.LowRiskYellow,
            "⚠️ 低风险",
            "该模块包含一些系统文件，但风险较低"
        )
        RiskLevel.HIGH_RISK -> listOf(
            Icons.Default.Warning,
            AppColors.HighRiskOrange,
            "🔴 高风险",
            "该模块会修改系统分区，刷入有风险"
        )
        RiskLevel.DANGEROUS -> listOf(
            Icons.Default.Error,
            AppColors.DangerousRed,
            "❌ 危险",
            "检测到危险操作，可能导致系统损坏或变砖"
        )
    }

    // 主结果卡片
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon as ImageVector,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = color
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = title.toString(),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = color
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = description.toString(),
                fontSize = 14.sp,
                color = Color.Gray,
                textAlign = TextAlign.Center
            )

            // 系统分区修改提示
            if (result.systemModification) {
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            color.copy(alpha = 0.1f),
                            RoundedCornerShape(8.dp)
                        )
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Android,
                        contentDescription = null,
                        tint = color,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "⚠️ 检测到系统分区修改",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = color
                    )
                }
            }
        }
    }

    // 模块信息
    result.moduleInfo?.let { info ->
        Spacer(modifier = Modifier.height(12.dp))
        ModuleInfoCard(info)
    }

    // 危险命令
    if (result.dangerousCommands.isNotEmpty()) {
        Spacer(modifier = Modifier.height(12.dp))
        DangerousCommandsCard(result.dangerousCommands)
    }

    // 系统文件
    if (result.systemFiles.isNotEmpty()) {
        Spacer(modifier = Modifier.height(12.dp))
        SystemFilesCard(result.systemFiles)
    }

    // 低风险警告
    if (result.warnings.isNotEmpty() && result.riskLevel == RiskLevel.LOW_RISK) {
        Spacer(modifier = Modifier.height(12.dp))
        WarningsCard(result.warnings)
    }
}

/**
 * 模块信息卡片
 */
@Composable
fun ModuleInfoCard(info: ModuleInfo) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = "📦 模块信息",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black87
            )

            Spacer(modifier = Modifier.height(12.dp))

            InfoRow("名称", info.name)
            info.version?.let { InfoRow("版本", it) }
            info.author?.let { InfoRow("作者", it) }
            info.minMagiskVersion?.let { InfoRow("最低Magisk版本", it) }
            info.description?.takeIf { it.isNotBlank() }?.let {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "描述: $it",
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }
        }
    }
}

/**
 * 危险命令卡片
 */
@Composable
fun DangerousCommandsCard(commands: List<String>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = AppColors.DangerousRed.copy(alpha = 0.1f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = "🔍 危险操作检测",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = AppColors.DangerousRed
            )

            Spacer(modifier = Modifier.height(8.dp))

            commands.forEach { cmd ->
                Text(
                    text = "• $cmd",
                    fontSize = 12.sp,
                    color = Color.Black87,
                    modifier = Modifier.padding(vertical = 2.dp)
                )
            }
        }
    }
}

/**
 * 系统文件卡片
 */
@Composable
fun SystemFilesCard(files: List<String>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = AppColors.HighRiskOrange.copy(alpha = 0.1f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = "📁 系统分区文件",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = AppColors.HighRiskOrange
            )

            Spacer(modifier = Modifier.height(8.dp))

            files.take(10).forEach { file ->
                Text(
                    text = "• $file",
                    fontSize = 12.sp,
                    color = Color.Black87,
                    modifier = Modifier.padding(vertical = 2.dp)
                )
            }

            if (files.size > 10) {
                Text(
                    text = "... 共 ${files.size} 个文件",
                    fontSize = 12.sp,
                    color = Color.Gray,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

/**
 * 警告卡片
 */
@Composable
fun WarningsCard(warnings: List<String>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = AppColors.LowRiskYellow.copy(alpha = 0.1f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = "ℹ️ 检测到以下内容",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = AppColors.LowRiskYellow
            )

            Spacer(modifier = Modifier.height(8.dp))

            warnings.take(5).forEach { warning ->
                Text(
                    text = "• $warning",
                    fontSize = 12.sp,
                    color = Color.Black87,
                    modifier = Modifier.padding(vertical = 2.dp)
                )
            }
        }
    }
}

/**
 * 信息行
 */
@Composable
fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    ) {
        Text(
            text = "$label:",
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = Color.Gray,
            modifier = Modifier.width(100.dp)
        )
        Text(
            text = value,
            fontSize = 14.sp,
            color = Color.Black87
        )
    }
}

/**
 * 说明区域
 */
@Composable
fun InfoSection() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = AppColors.CardBackground)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = "💡 说明",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black87
            )

            Spacer(modifier = Modifier.height(8.dp))

            val infoText = """
                • 本工具仅分析ZIP文件内容，不执行任何安装操作
                • 分析基于 updater-script 和 system/ 目录检测
                • 高风险模块可能会修改系统分区，刷入前请谨慎
                • 如遇变砖，建议使用官方Recovery或Magisk恢复
            """.trimIndent()

            infoText.split("\n").forEach { line ->
                Text(
                    text = line,
                    fontSize = 12.sp,
                    color = Color.Gray,
                    modifier = Modifier.padding(vertical = 2.dp)
                )
            }
        }
    }
}
