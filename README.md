<p align="center">
  <img src="docs/icon.png" width="128" alt="Musy Water 应用图标">
</p>

<h1 align="center">Musy Water（接水）</h1>
<p align="center">Android 饮水机设备客户端：设备管理、接水操作与订单查询。</p>

<p align="center">
  <img alt="Android 8.0+" src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white">
  <img alt="Kotlin 2.0.21" src="https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?logo=kotlin&logoColor=white">
  <img alt="Jetpack Compose" src="https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?logo=jetpackcompose&logoColor=white">
  <a href="LICENSE"><img alt="MIT License" src="https://img.shields.io/badge/License-MIT-blue.svg"></a>
</p>

## 截图

### 浅色模式

<p align="center">
  <img src="docs/shots/light-devices.jpg" width="32%" alt="Musy Water 浅色模式设备页">
  <img src="docs/shots/light-orders.jpg" width="32%" alt="Musy Water 浅色模式订单页">
</p>

### 深色模式

<p align="center">
  <img src="docs/shots/dark-devices.jpg" width="32%" alt="Musy Water 深色模式设备页">
  <img src="docs/shots/dark-orders.jpg" width="32%" alt="Musy Water 深色模式订单页">
</p>

## 项目说明

Musy Water 是从 [xwxYa/jieshui](https://github.com/xwxYa/jieshui) 代码库分离并继续独立维护的 Android 客户端，使用 Kotlin 与 Jetpack Compose 编写。它通过 Qiekj 服务端 API 获取账户、设备和订单数据，并为支持的饮水设备提供控制流程。本仓库包含客户端，不包含服务端。

## 功能

- 手机号短信验证：客户端登录已有账户；如果服务端将验证结果标记为新注册账户，客户端会拒绝该账户。
- 添加设备：实时扫码、从相册选择二维码，或手动输入设备编号。
- 查看、刷新、排序和管理设备信息。
- 对支持的设备发起接水操作；部分设备支持 BLE 近场通信。
- 按年、月、日浏览订单和金额统计；查看消费汇总与设备排行。
- 浅色与深色主题。

账户、服务端接口、设备型号、相机/蓝牙硬件及系统权限都会影响相应功能的可用性。

## 技术信息

| 项目 | 配置 |
|---|---|
| 语言 | Kotlin 2.0.21 |
| UI | Jetpack Compose BOM 2024.10.01、Material 3 |
| Android Gradle Plugin | 8.5.2 |
| Gradle Wrapper | 8.9 |
| Android SDK | min 26 / compile 34 / target 34 |
| ABI | `arm64-v8a` |
| 网络 | OkHttp 4.12.0、kotlinx.serialization |
| 扫码 | CameraX 1.4.0、ML Kit Barcode Scanning 17.2.0 |
| 设备通信 | Android Bluetooth LE API |
| 本地存储 | AndroidX Security Crypto、文件缓存 |

## 构建与测试

需要 JDK 17、Android SDK Platform 34，以及首次构建时可访问 Gradle 和 Android 依赖仓库。

Windows PowerShell：

```powershell
$env:JAVA_HOME = "C:\path\to\jdk-17"
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
.\gradlew.bat testDebugUnitTest assembleDebug
```

macOS / Linux：

```bash
export JAVA_HOME=/path/to/jdk-17
export ANDROID_HOME="$HOME/Android/Sdk"
./gradlew testDebugUnitTest assembleDebug
```

调试 APK：`app/build/outputs/apk/debug/app-debug.apk`。构建 Release APK 使用 `./gradlew assembleRelease`。当前 Release 使用 debug signing config，仅供本地验证，不能作为正式发布签名。

单元测试位于 `app/src/test/`，覆盖请求签名与 HTTP 格式、API 映射、输入解析、订单分析/缓存及部分 BLE、条码逻辑。当前没有 UI instrumentation 或真机端到端测试。

## 权限与数据流

- 通过 HTTPS 访问 `https://userapi.qiekj.com`；登录、设备信息、订单及接水流程依赖该服务。
- 相机权限用于实时扫码；相册图片由 Android 系统图片选择器提供。
- 蓝牙权限用于兼容设备的 BLE 通信；另声明震动权限用于交互反馈。
- 本仓库不提供服务端、账号或设备兼容性保证。不要在 Issue、截图或日志中公开手机号、验证码、访问令牌或可识别个人的信息。

## 上游项目与关系

- [xwxYa/jieshui](https://github.com/xwxYa/jieshui) —— 本仓库从该项目代码库分离后独立维护；两者项目历史和当前维护状态各自独立。本仓库不再引用 `Night-stars-1/wash` 或 Claude 主题仓库作为直接参考来源。

本项目没有与设备厂商建立官方合作关系。

## 免责声明

本项目按现状提供，供个人学习与交流。使用者应自行确认其对相关账户、服务和设备的使用符合适用规则，并评估服务端或设备变化带来的影响。项目作者不对第三方服务的可用性、账户状态或具体设备兼容性作保证。

## 许可证

本项目按 [MIT License](LICENSE) 授权。第三方依赖、项目引用和其他单独标注的素材仍分别适用其各自的许可或条款。
