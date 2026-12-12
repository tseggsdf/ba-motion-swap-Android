# 参与开发

## 环境要求

- JDK 17
- Android SDK（`compileSdk 36`，构建工具随 AGP 自动拉取）
- 不需要单独装 Gradle：用仓库里的 wrapper

工具链版本（2026-12）：AGP 9.5.3 / Gradle 9.6.0 / Kotlin 2.2.20 / Compose BOM 2025.09.01。
AGP 9 起内置 Kotlin 支持，所以 `build.gradle.kts` 里**没有** `org.jetbrains.kotlin.android` 插件，
只有 `org.jetbrains.kotlin.plugin.compose`。

## 本地构建与测试

```sh
cd android
./gradlew :app:testDebugUnitTest   # 单元测试（42 个，纯 JVM，不需要设备）
./gradlew :app:lintDebug           # 静态检查（不挡构建，仅参考）
./gradlew :app:assembleRelease     # 打 APK
```

签名密钥在 `android/app/keystore/release.jks`（密码在 `android/gradle.properties`），
所以本地打的包和 Release 里的包可以互相覆盖安装。

没有本地环境时，推送到 `main` 会由 GitHub Actions 完成「单元测试 → lint → 出 APK」。

## 目录

```
android/app/src/main/java/com/qwe123535/bamotionswap/
  gltf/      GLB / glTF 2.0 解析（Json.kt 是自带的最小 JSON 解析器）
  engine/    场景图、骨骼、动画采样、模型装配、动作互换的世界空间数学
  render/    GLES3 渲染器、着色器、相机、离屏捕获
  swap/      动作互换（世界空间旋转转移 + 身高缩放）
  data/      模型清单、下载与缓存、设置、分类表（StudentInfo）
  ui/        Jetpack Compose 界面
  export/    GIF / APNG / WebM 编码
android/app/src/test/    JVM 单元测试
tools/                   资源生成脚本（清单、中文名、家具图标）
docs/                    使用说明、FAQ、维护说明
```

## 提交约定

- 一个改动一个提交，提交信息用中文，首行概括「做了什么」，正文写「为什么」
- 用户能感知的改动要更新 `CHANGELOG.md`，并递增 `versionCode` / `versionName`
- 改了渲染或动画数学，尽量在 `android/app/src/test/` 补一条测试
- 同步模型库后，`AssetIntegrityTest` 会检查图标、中文名、家具名是否齐全

## 发版

1. 改 `android/app/build.gradle.kts` 的 `versionCode` / `versionName`
2. 更新 `CHANGELOG.md` 和 README 的「当前版本」
3. 推送 `main`，等 CI 绿
4. `git tag -a vX.Y -m "..." && git push origin vX.Y` —— 打标签会自动构建并发布正式 Release

## 不要做的事

- 不要删 `android/app/keystore/release.jks`：删了之后新包无法覆盖安装旧版
- 不要提交 `local.properties`、构建产物、模型缓存
- 不要把 `models.json` 的 `commit` 改成 `main`：必须固定到具体 commit，否则缓存会悄悄过期
