# 私人记账本（MyBookkeeping）

一个仅安装在自己安卓手机上的本地记账本 App，无需云服务，所有数据本地存储。支持手动记账、通知栏自动抓取微信/支付宝消费记录、分类统计、CSV 导入导出等功能。

## 功能特性

- **手动记账**：金额、时间、分类、备注
- **收支分离**：支出与收入分类管理，支持自定义分类
- **通知栏自动记账**：监听微信/支付宝支付通知，自动解析金额与商户
- **月度柱形图**：首页展示当月每日支出/收入柱状图，点击可查看当日明细
- **分类饼图统计**：按日/月/年维度查看收支分类占比
- **CSV 导入导出**：支持按日期范围导出，用于备份或电脑端分析
- **零网络请求**：不申请网络权限，数据完全本地存储

## 技术栈

- **语言**：Kotlin
- **最低版本**：Android 6.0 (API 23)
- **本地数据库**：Room + SQLite
- **图表库**：MPAndroidChart
- **CSV 解析**：OpenCSV

## 项目结构

```
app/src/main/java/com/example/mybookkeeping/
├── data/                    # 数据层
│   ├── entity/              # Room 实体 (Expense, Category)
│   ├── dao/                 # Room DAO
│   ├── repository/          # 数据仓库
│   └── AppDatabase.kt       # 数据库配置
├── service/                 # 通知监听服务
│   └── NotificationCollectorService.kt
├── ui/                      # UI 层
│   ├── main/                # 首页（明细 + 图表）
│   ├── addedit/             # 记账页
│   ├── category/            # 分类管理
│   └── stats/               # 统计图表
└── util/                    # 工具类
    └── CsvUtil.kt
```

## 使用说明

### 1. 环境准备

- Android Studio（建议最新稳定版）
- JDK 17+

### 2. 克隆与运行

```bash
git clone <仓库地址>
cd project2
```

用 Android Studio 打开项目，等待 Gradle 同步完成后，点击 **Run** 即可。

### 3. 打包 APK

```bash
# 方式一：Android Studio 菜单
Build → Generate App Bundles or APKs → Build APK(s)

# 方式二：命令行
./gradlew assembleDebug
```

APK 输出路径：
```
app/build/outputs/apk/debug/app-debug.apk
```

### 4. 通知栏自动记账（可选）

安装后首次打开，进入首页点击底部导航 **更多 → 通知权限设置**，在系统设置中为"私人记账本"开启通知使用权，即可自动监听微信/支付宝的支付通知。

> 通知内容格式可能随 App 版本变化，若解析失败可手动补录。

## 数据迁移

数据库版本从 1 升级到 2 时，会自动执行 Migration，新增 `type` 字段（1=支出，2=收入），旧数据默认标记为支出，无需手动处理。

## 注意事项

- 本 App 为私人自用设计，未针对多分辨率、多语言、多厂商 ROM 做深度适配
- 通知栏自动抓取依赖系统通知内容，微信/支付宝通知格式变化时可能需要调整解析规则
- CSV 导入建议使用 UTF-8 编码文件，GBK 编码可能出现乱码

## License

MIT License — 仅供个人学习与非商业用途。
