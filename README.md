<div align="center">

<img src="docs/logo.png" width="112" height="112" alt="文文拾光 · ww.folio Logo" />

# 文文拾光 · ww.folio

**兼具 Apple 液态玻璃光学质感、全品牌实况灵动岛无感记账、Ultra HDR 原生专业相机与记忆舱、端云多模型 AI 财务顾问及 5GHz 双机零流量加密互传的 Android 隐私记账应用**

### 🌐 [**访问官方网站（电脑 / 手机自适应）**](https://yuelangmanle.github.io/ww.folio/) &nbsp;·&nbsp; 📦 [**直接下载最新版 APK**](https://github.com/yuelangmanle/ww.folio/releases/latest)

[简体中文](README.md) · [English](README_EN.md) · [官方网站](https://yuelangmanle.github.io/ww.folio/) · [更新日志](CHANGELOG.md) · [贡献指南](CONTRIBUTING.md)

[![Website](https://img.shields.io/badge/Official%20Site-yuelangmanle.github.io%2Fww.folio-E5C898?style=for-the-badge&logo=googlechrome&logoColor=111216)](https://yuelangmanle.github.io/ww.folio/)
[![Version](https://img.shields.io/badge/Version-v6.2.0%20(Build%2039)-111216?style=for-the-badge)](https://github.com/yuelangmanle/ww.folio/releases/latest)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4%20%2B%20Compose-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Android](https://img.shields.io/badge/Android-8.0%2B%20(API%2026--36)-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://developer.android.com/)
[![CI](https://img.shields.io/github/actions/workflow/status/yuelangmanle/ww.folio/android-ci.yml?style=for-the-badge&label=CI)](https://github.com/yuelangmanle/ww.folio/actions/workflows/android-ci.yml)
[![License](https://img.shields.io/badge/License-MIT-blue?style=for-the-badge)](LICENSE)

</div>

---

## ✨ 核心设计理念

**文文拾光（ww.folio）** 以「零视觉噪音的静奢美学」、「旗舰级影像与动效打磨」和「100% 本地隐私优先」为核心原则：

- **本地优先（Local-First）**：所有账单、账户、预算、生活影像加密舱（`.nomedia` 隔离）与 AI 财务会话均保存在本机，无需强制注册账号即可完整使用。
- **物理真实感（120Hz Optical Glass）**：全系解锁 LTPO 120Hz 自适应高刷、硬件高斯模糊与液态玻璃光环涟漪动效。

---

## 🚀 核心特性一览

### 1. 跨应用 0 秒无感记账 & 全品牌实况灵动岛
- **多品牌原生实况岛联动**：支持小米 **HyperOS 超级岛**、OPPO/一加/真我 **ColorOS 流体云**、vivo/iQOO **OriginOS 原子岛**、荣耀 **MagicOS 灵动胶囊**、华为 **HarmonyOS 实况窗**、魅族 **Flyme 实况胶囊**、三星 **One UI Now Bar** 与 Android 16 Promoted Live Updates。
- **液态玻璃同心涟漪识屏补记**：支持通知监听自动入账，以及侧边热区 / 顶角 / 通知栏磁贴一键触发识屏补记，底层屏幕通透映射叠加四层棱镜涟漪光环。

### 2. 原生旗舰专业相机 & 独立加密生活影像舱
- **自适应高像素与 Ultra HDR**：支持全镜头 Camera2 硬件探测、自动关闭 ZSL 以释放最大像素模式，支持 `12MP / 25MP / 50MP / 1亿 / 2亿` 切换与清晰 HUD 反馈（受第三方 HAL 限制的机型支持一键直达系统原相机拍完自动入库），默认启用原生 Ultra HDR 拍照，并支持实况动态照片（Motion Photo）、4K 60fps 锁定帧率录像与变焦轮盘。
- **拾光影集 & 无损可撤回媒体管理**：每笔账单支持全屏展开生活随笔、独立加密舱隔离与可撤回画质压缩。

### 3. 3D 交互统计、桌面小组件与端云混合 AI 顾问
- **时间维度趋势与 3D 立体柱状图**：支持按日/月/年趋势折线图、交互式环形图、桌面快记/预算小组件、精致月报海报与独立月度/年度图文 PDF 账单。
- **端侧离线 + 云端统一多模型轮询池**：支持自定义 OpenAI 兼容 API 与端侧离线模型；云端多模型池全场景（财务顾问、快记解析、票据识图、跨应用补记）统一调度，支持故障自动顺延、权重连用轮询、空闲自动归位首位与视觉多模态自动过滤。

### 4. 5GHz 双机零流量端到端加密互传
- **Wi-Fi Direct (SCC 并发) / 局域网 / 蓝牙 BLE L2CAP**：采用 ECDH P-256 + 4 位核对码 + AES-256-GCM 端到端加密，智能匹配路由器频段解决混合联网直连冲突，搭配 512KB 高速流控窗口实现海量影音与账单秒级增量去重同步。

---

## 📦 下载安装与官网实时同步

1. 访问 **[文文拾光官方网站](https://yuelangmanle.github.io/ww.folio/)** 或前往 **[GitHub Releases](https://github.com/yuelangmanle/ww.folio/releases/latest)** 下载最新的 `ww.folio-v*.apk`。
2. 安装后可在应用内 **「我的」→「检查更新」** 实时检索更新并一键后台下载安装。

> 仓库内置双自动化流水线：推送新版本到主分支后，GitHub Actions 会自动编译发布 `ww.folio-v*.apk` + `SHA256SUMS.txt` 至 Releases，并自动同步部署最新版官方网站到 **GitHub Pages**（请在仓库 `Settings → Pages → Source` 中确认已选择 `GitHub Actions`）。

---

## 🔧 本地编译与开发说明

```bash
git clone https://github.com/yuelangmanle/ww.folio.git
cd ww.folio

# 1. 运行核心逻辑 JVM 单元测试
./gradlew :app:testDebugUnitTest --tests "com.example.CoreLogicUnitTest"

# 2. 编译 Debug APK
./gradlew :app:assembleDebug
```

环境要求：**JDK 17+**（推荐 JDK 21）、Android SDK `compileSdk = 36` · `minSdk = 24`。

### Firebase、签名与开源安全配置
- **切勿将私密配置文件提交至公开仓库**：`.gitignore` 已默认忽略 `app/google-services.json`、`firebase-applet-config.json`、`*.jks`、`*.keystore` 与 `.env`。
- **自定义云端 API Key**：均在应用内安全输入，由 Android Keystore `AES-GCM` 硬件加密存储，已从系统云备份与换机迁移规则中排除。

---

## 📄 开源协议

本项目基于 [MIT License](LICENSE) 开源。
