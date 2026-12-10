# 交流群 UI（Android）

面向「北通游戏厅离线版」交流群界面的独立 Android Java 示例项目。重点优化普通交流群入口、群状态提示、群号复制和内部群审核申请的视觉分区。

## 页面功能

- 页面顶部集中展示普通群。一群、二群标记为「已满」，三群、其他群聊标记为「有位」。状态来自本地配置，最终以 QQ 页面为准。
- 每个群显示群名、群号、状态，支持复制群号和通过已配置的链接打开 QQ 入群页。已满群保留「查看群聊」入口。
- 内部群拥有独立的说明、管理员联系方式、可展开的审核要求和申请按钮。只有勾选阅读确认且链接已配置时，申请按钮才会启用。
- 外部链接仅允许 `https://qun.qq.com` 域名。打开失败时给出提示。
- 使用 Android 原生控件，无第三方 UI 运行时依赖。所有按钮最小触控高度为 48dp。

## 使用

1. 使用支持 Java 17 的 Android Studio 打开本目录，按提示安装 Android SDK 35、Android Gradle Plugin 8.7.3 和 Gradle 8.9。
2. 将 `app/src/main/assets/community.example.json` 复制为同目录 `community.json`，填写管理员 QQ 与真实邀请链接。`community.json` 已被 Git 忽略。
3. 在 Android Studio 中运行 `app`，或使用配置好的 Gradle 8.9 执行 `gradle assembleDebug`。

未配置 `community.json` 时，应用会读取示例配置。示例保留四个普通群的群号和状态，邀请链接留空，入群按钮将不可用。

## 配置结构

配置中 `groups` 每项包含 `name`、`qq`、`status`、`inviteUrl`。`admins` 每项包含 `name`、`qq`。`internal` 包含 `title`、`inviteUrl` 和 `requirements`（字符串数组）。

群邀请 URL 可能带有临时 `authKey` 等凭据。**请将真实 URL 仅放到本地 `community.json`，提交代码前检查 Git 暂存内容。** 此仓库只收录示例配置。

## 移植到现有 APK 工程

此工程可独立运行，用于预览和验证页面交互。现有离线版项目使用 `OfflineUi` 和 Apktool/Smali 结构，将设计迁入原 App 时，需要按现有页面的 Activity 生命周期、资源和签名流程分别适配，不能直接将示例 APK 覆盖原软件。

## 验证范围

源文件基于标准 Android API 和 JSON 配置。实际设备上的 QQ 跳转、不同字号与系统版本兼容性，需要在 Android Studio 连接设备后确认。
