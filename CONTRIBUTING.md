# Contributing

感谢关注 Musy Water。欢迎通过 GitHub Issues 报告可复现的问题，或通过 Pull Request 提交改进。

## 开发环境

- JDK 17
- Android SDK Platform 34
- 仓库自带 Gradle Wrapper（Gradle 8.9）

## 开发步骤

1. Fork 本仓库并克隆你的 fork。
2. 从 `master` 创建一个简短、描述清楚的分支，例如 `fix/order-cache` 或 `feat/device-import`。
3. 修改代码，并为可独立验证的业务逻辑补充单元测试。
4. 运行 `./gradlew testDebugUnitTest assembleDebug`；Windows 使用 `gradlew.bat`。
5. 提交 Pull Request，说明问题背景、实现方式、验证结果；UI 改动请附截图。

## 代码约定

- 遵循现有 Kotlin 风格和 Compose 组件组织方式。
- 网络、业务协调、设备通信和 UI 尽量保持在各自现有分层中。
- 不提交 `local.properties`、签名密钥、令牌、验证码、个人账户信息或构建产物。
- 不在提交、Issue、截图或日志中包含真实用户数据。
- 不直接复制未声明兼容许可的第三方代码或资源；引用上游实现时注明来源。

## Pull Request 检查清单

- [ ] 变更范围与描述一致。
- [ ] 相关单元测试已运行，或说明未运行原因。
- [ ] 新增业务逻辑有测试覆盖（适用时）。
- [ ] 没有提交凭据、个人信息或生成文件。
- [ ] UI 行为变更附有截图或录屏。
