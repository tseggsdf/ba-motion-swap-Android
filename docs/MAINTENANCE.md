# 维护说明

这份文档写给接手维护的人（包括未来的自己），说明这个仓库怎么跑、怎么改、怎么发版。

## 仓库关系

| 仓库 | 角色 |
| --- | --- |
| [kotonbu/ba-motion-swap](https://github.com/kotonbu/ba-motion-swap) | 网页版原作，**仍在更新**，新功能通常先出现在这里 |
| [qwe123535/ba-motion-swap](https://github.com/qwe123535/ba-motion-swap) | Android 原生移植的原始仓库，2026-12-06 之后停更 |
| [tseggsdf/ba-motion-swap-Android](https://github.com/tseggsdf/ba-motion-swap-Android) | 当前维护的 fork，CI 构建与 Release 都在这里 |

网页版源码（`index.html` / `app.js` / `i18n.js` 等）保留在仓库根目录，仅作参考，**不参与 Android 构建**。
Android 工程在 `android/`，资源在 `android/app/src/main/assets/`。

## 日常流程

1. 改动落在 `main` 分支，CI 做两件事：
   - `gradle :app:testDebugUnitTest` —— JVM 单元测试（`android/app/src/test/`）
   - `gradle :app:assembleRelease` —— 出 APK
   - 成功后发布到滚动 Release `latest-build`；失败则上传测试报告与 Gradle 日志
   - 每周一 03:00 UTC 还会定时跑一次（只验证构建，不覆盖 `latest-build`），用来发现上游工具链悄悄变化
2. 推送 `main` 或 `v*` 标签会自动触发构建。**fork 刚建时 workflow 是关着的**，需要在
   Actions 页点一次「I understand my workflows, go ahead and enable them」（或用 API
   `PUT /repos/{owner}/{repo}/actions/workflows/{id}/enable`）之后 push 才会触发；
   关着的时候只能用 `workflow_dispatch` 手动跑。
3. 要发正式版：改 `android/app/build.gradle.kts` 的 `versionCode` / `versionName`，
   更新 `CHANGELOG.md` 与 README 的「当前版本」，然后 `git tag vX.Y && git push origin vX.Y`。
4. APK 用仓库内自带密钥 `android/app/keystore/release.jks` 签名，覆盖安装不会掉数据。
   **这个密钥在 git 里，别公开分发仓库以外的 APK 时用错密钥**。

## 资源维护

| 文件 | 来源 | 怎么更新 |
| --- | --- | --- |
| `models.json` | [kotonbu/BlueArchiveModels](https://github.com/kotonbu/BlueArchiveModels) | `tools/make_manifest.py`（需要 python3 + 网络），会把清单固定到模型仓库当时的 commit |
| `icons/*.webp` | SchaleDB / BA wiki | 同上脚本下载；NPC 图标是手工放的 `npc_<name>.webp` |
| `icons/furniture/*.webp` | SchaleDB 家具图标 | `node tools/fetch_furniture_icons.mjs`（并发下载，`--check` 只报告缺哪些） |
| `name-zh.json` | 本仓库维护 | `node tools/gen-name-zh.js`，新增学生要在脚本里补基础名/变体名 |
| `furniture-names.json`、`victory-interactions.json`、`field-interactions.json` | 上游网页版仓库 | 直接同步上游同名文件 |
| `student-info.json` | 上游网页版仓库（SchaleDB 分类表） | 直接同步上游同名文件；模型靠 SchaleDB 图标 id 与学生对上 |
| `cafe_interactions.json`（Android 专用） | 由家具互动数据加工 | **目前没有生成脚本**，改它之前先补脚本（见待办） |

快速同步上游资源的做法（不跑 python，直接取上游生成好的清单）：

```sh
for f in models.json student-info.json furniture-names.json victory-interactions.json field-interactions.json; do
  curl -fsSL "https://raw.githubusercontent.com/kotonbu/ba-motion-swap/main/$f" -o "$f"
done
node tools/gen-name-zh.js          # 重新生成中文名，缺失会报出来
```

然后核对 `models.json` 里引用的每个 `icon` 是否都在 `icons/` 与 `android/app/src/main/assets/icons/` 下。

## 代码地图

```
android/app/src/main/java/com/qwe123535/bamotionswap/
  gltf/     GLB / glTF 2.0 解析（Json.kt 是自带的极简 JSON 解析器）
  engine/   场景图、骨骼、动画采样（Animation.kt）、动作互换（swap/MotionSwap.kt）
  render/   GLES3 渲染器、着色器、相机、离屏捕获
  data/     模型清单、下载与缓存、设置
  ui/       Jetpack Compose 界面
  export/   GIF / APNG / WebM 编码
android/app/src/test/  JVM 单元测试（不依赖 Android 框架的部分）
```

## 已知坑

- **动画轨道越界**：拿别人的动作播时，动作者的节点数可能多于本体。
  `AnimationPlayer.apply()` 现在会跳过越界轨道（有回归测试），新增采样路径时要保持这个保护。
- **GL 线程异常**：`Renderer.draw()` 用 try/catch 兜住上传与绘制，崩溃会被记进
  `下载/BA-MotionSwap/` 的诊断日志，而不是直接闪退。改动渲染路径后记得看日志。
- **模型缓存**：按 sha 缓存，3GB 上限 LRU 清理。改 `models.json` 的 sha 会让用户重新下载。
- 无 JDK / Android SDK 的机器上没法本地编译，只能靠 CI；CI 是唯一的验证手段。

## 待办（按优先级）

- [x] 家具图标预览（v2.6，202 件；8 件活动家具 SchaleDB 无图）
- [x] 自定义环境导入（v4.2，GLB/OBJ/STL/PLY）
- [x] 按学校 / 社团分类筛选与分类搜索（v2.5）
- [x] 图片背景（v2.7）、3D 环境（v2.8）
- [x] 环境摆放微调（v3.0：旋转 / 缩放 / 升降）
- [ ] 环境着色器选项
- [ ] 家具动作带动身体切换（body switch）、隐藏 `Recorded*` 空片段
- [ ] `cafe_interactions.json` 的生成脚本
- [x] 依赖升级：AGP 8.13.2 / Kotlin 2.2.20 / Compose BOM 2025.09（v4.0）、AGP 9.5.3 / Gradle 9.6.0（v4.1）
