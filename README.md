# MagiskModuleScanner

一个用于分析 Magisk 模块 ZIP 文件安全性的 Android 应用。

## 功能特点

- 🔍 **智能分析** - 自动检测模块是否修改系统分区
- 🛡️ **风险分级** - 清晰的安全/低风险/高风险/危险四级评级
- 📦 **模块信息展示** - 显示模块名称、版本、作者等信息
- ⚠️ **危险操作检测** - 识别 updater-script 中的危险命令
- 📁 **系统文件检测** - 列出所有涉及系统分区的文件

## 安全评级

| 等级 | 颜色 | 说明 |
|------|------|------|
| 🟢 安全 | 绿色 | 模块仅使用 Magisk HOOK，不修改系统分区 |
| 🟡 低风险 | 黄色 | 包含系统文件但风险较低 |
| 🔴 高风险 | 橙色 | 会修改系统分区，刷入有风险 |
| ❌ 危险 | 红色 | 检测到危险操作，可能导致变砖 |

## 检测项目

### 危险操作
- `mount()` 系统分区挂载
- `package_extract_dir("system")` 系统文件释放
- `delete()` 系统文件删除
- `set_metadata()` 修改系统文件权限
- `symlink()` 系统软链接创建

### 系统分区目录
- `system/app/` - 系统应用
- `system/priv-app/` - 系统特权应用
- `system/build.prop` - 系统属性文件
- `system/etc/` - 系统配置
- `system/lib/` - 系统库

## 构建

### 环境要求
- Android Studio Hedgehog (2023.1.1) 或更高版本
- JDK 17
- Android SDK 34

### 构建步骤

1. 克隆仓库
```bash
git clone https://github.com/你的用户名/MagiskModuleScanner.git
cd MagiskModuleScanner
```

2. 在 Android Studio 中打开项目

3. 等待 Gradle 同步完成

4. 连接手机或启动模拟器

5. 点击 Run 按钮编译运行

### 生成 APK
```bash
./gradlew assembleDebug
# APK 输出位置: app/build/outputs/apk/debug/app-debug.apk
```

## 使用方法

1. 安装 APK 到手机
2. 打开应用
3. 点击「选择Magisk模块ZIP」
4. 选择要检测的模块 ZIP 文件
5. 查看分析结果

## 截图

（待添加）

## 免责声明

本工具仅用于分析 Magisk 模块的安全性，不对因刷入模块导致的设备损坏承担责任。刷入任何模块前请自行评估风险。

## License

MIT License

## Contributing

Issues 和 Pull Requests 欢迎！
