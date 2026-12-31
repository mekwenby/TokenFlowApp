# Android 测试与设备部署

本文把“验证代码”和“向保留用户数据的设备部署”严格分开。`127.0.0.1:5557` 只用于覆盖安装和人工冒烟，不是 instrumentation 测试目标。

日常调试默认使用 `127.0.0.1:5555`（已写入根目录 `AGENTS.md`）。调试命令须显式指定 `adb -s 127.0.0.1:5555`；允许查看日志、设备状态、覆盖安装 App 和人工冒烟，保留现有数据，不安装 AndroidTest APK，不运行 instrumentation。设备自动化仍使用独立 boot ID 的 disposable AVD。

## 自动化测试概况

测试数量会随代码演进变化；是否通过以 Gradle 实际结果为准。

### JVM 主要覆盖

- OpenAI Chat、OpenAI Responses、Anthropic 请求、SSE、重放、工具和缓存 usage
- 供应商自定义头的名称/值校验、大小写合并、启用/停用、自定义鉴权及空 API Key、模板切换清理与手动头保留、静态标识、三协议及模型列表请求、重试快照、同源重定向和跨源阻断
- 引擎重试/降级、上下文边界与 ViewModel 多会话并发
- HTTP 等待响应头/流中停顿时取消、MiMo 响应体截断/超时、生成收尾防重及跨会话设置返回
- Exa、URL Reader、InfoFlow、SSRF 校验和输出限制
- `.tfcfg` 加密、归档校验和导入冲突策略
- 知识自动检索、引用传播、伪造标记和 Markdown 安全
- 中文标点附近的 Markdown 加粗、嵌套行内格式、转义与代码保护，以及没有 URL 的服务内部引用显示
- Token/排版、主题、笔记重写校验和工作区状态
- Infinite Cloud 私钥拒绝规则、工具启用边界、MCP 名称规范化和云配置归档泄密边界
- `AgentPromptTest`：合成的长智能体提示词在三个模型协议中完整保留，不依赖预装角色资源
- `MarkdownAgentImportTest` 和 ViewModel 导入回归：标题/文件名、代码围栏、完整提示词、独立 UUID、UTF-8 正文字节上限、重复导入、错误及取消时的状态恢复
- `DeviceInfoToolsTest`：当前时间与偏移、时区变更和夏令时、电池比例及未知读数、参数拒绝、平台错误及取消传播

### Instrumentation 主要覆盖

- Room 外键、级联删除和完整 `1 -> ... -> 10 -> 12 -> 13` migration、预发布 `8 -> 9` 及已有设备 `11 -> 12` / `12 -> 13` 兼容路径
- 配置原子合并、SecretStore 和回滚
- 供应商请求头的加密 JSON 存储、编辑重载、停用/删除、归档往返、旧归档空配置提示与替换、导入失败回滚；数据库保持 v13
- 附件、相机 EXIF、头像和显示偏好
- 知识预取、引用、笔记快照与并发幂等
- 2 MiB 及已有更大笔记的分块读取、跨块 UTF-8/NUL、标题与编辑/删除竞争、生成状态与会话设置并发
- Compose 主要工作流和 Media3 播放状态
- Markdown 变长单元格的同行等高、手机两列宽度、大字体重排及宽表横向滚动
- `CustomAgentRepositoryTest`：全新工作区没有预装智能体、自定义智能体创建与删除、会话提示词快照、模型选择和容量检查，以及旧版本自定义副本和曾保留 ID 的普通归档读写
- `TokenFlowAppTest.emptyAgentsWorkspaceOffersCreationAndMarkdownImport`：无智能体时显示创建与 Markdown 导入入口，并可打开普通智能体编辑器
- `TokenFlowAppTest.agentChatSettingsCanEditAndSaveTheCompleteLongPrompt`：合成的自定义长提示词在大字体手机布局中打开、编辑、保存并重新打开设置，验证长正文保留和后续控件可达

## 本地门禁

从项目根目录执行：

```powershell
.\gradlew.bat testDebugUnitTest lintDebug assembleDebug assembleDebugAndroidTest
```

这会验证 JVM 测试和 Lint，并构建 App/Test APK，但不会连接设备。

涉及 JSch、反射加载或 R8 规则时，还必须执行 `.\gradlew.bat -PfdroidBuild=true assembleRelease --no-configuration-cache`，并检查压缩后的未签名 APK。正式发布工作流会将 JSch 依赖 JAR 的完整类集合与 `mapping.txt` 比较，并用 `apkanalyzer` 验证最终 DEX；缺少或重命名任何运行时类都会阻止发布。

完整仓库门禁还包括远程 helper 文件操作测试，需要 Python 3 和标准库。从仓库根目录执行：

```powershell
python -m unittest discover -s app/src/test/python -p 'test_*.py'
```

Linux/macOS 可使用 `python3`。测试只在临时目录内操作普通文件、目录和符号链接，验证删除链接不会删除目标、移动保留链接身份；不会连接 SSH 服务器。Windows 对不支持的符号链接场景显式跳过，Ubuntu CI 和正式发布工作流运行同一套测试。

本仓库只有 Android App 与随包分发的 Python helper，不包含 Go 或网页测试。JVM/Python 测试、测试 APK 构建和现有设备覆盖安装后的冒烟均不能替代隔离 AVD 的 instrumentation；未运行设备自动化时必须在验证结果中注明。

## 数据库 v13 兼容验收

- 从 v12 升级时，验证 `app_settings.userNickname` 默认为空、`conversations.nicknameMode` 默认 `INHERIT`，原非空会话昵称迁移为 `OVERRIDE`，原助手昵称、提示词和会话数据保持不变。
- 从 v10 升级时，验证 `kind` 默认 `CHAT`、companion 表/唯一索引/级联外键存在，原会话、消息、模型及配置仍可读取。
- 从已知兼容 v11 升级时，预先写入非默认 kind 和完整 companion 资料，验证 `11 -> 12` 保留全部值；保存会话设置后仍保留 kind，删除会话时仅按原外键规则级联删除其 companion 资料。
- 对缺列、错误默认值或缺失唯一索引等不匹配的 v11，验证 Room 拒绝打开，原数据没有被清空或重建。不要把额外未映射表的存在视为 Room 必然拒绝的条件。
- 保留历史 `7/8 -> 9 -> 10 -> 12` 路径的原文、摘要、知识范围及外键回归。迁移与数据写入自动化只运行在隔离 AVD；日常设备仅做保留数据的覆盖安装和配置导入人工验收。

## Instrumentation 只能使用隔离设备

不要在受保护实例连接时运行无目标的 `connectedDebugAndroidTest`。该任务会枚举设备，并可能在测试安装/清理阶段影响不应触碰的包。

截至 2026-08-17，当前两个可见序列号：

```text
127.0.0.1:5557
emulator-5556
```

二者报告相同 product/model 和相同 `/proc/sys/kernel/random/boot_id`，是同一 Android 实例的两个 ADB 别名。因此当前两者都禁止 instrumentation。必须启动一个具有不同 boot ID 的独立 AVD。

### 运行前验证不是同一实例

```powershell
$TokenFlowAdb = 'C:\Users\Mek\AppData\Local\Android\Sdk\platform-tools\adb.exe'
$TokenFlowProtectedSerial = '127.0.0.1:5557'
$TokenFlowTestSerial = 'emulator-XXXX'

$TokenFlowProtectedBootId = (& $TokenFlowAdb -s $TokenFlowProtectedSerial shell cat /proc/sys/kernel/random/boot_id).Trim()
$TokenFlowTestBootId = (& $TokenFlowAdb -s $TokenFlowTestSerial shell cat /proc/sys/kernel/random/boot_id).Trim()

if ($TokenFlowProtectedBootId -eq $TokenFlowTestBootId) {
    throw 'Test target is an alias of the protected Android instance.'
}
```

确认测试 AVD 不含需要保留的数据后，显式指定序列号：

```powershell
& $TokenFlowAdb -s $TokenFlowTestSerial install -r -t '.\app\build\outputs\apk\debug\app-debug.apk'
& $TokenFlowAdb -s $TokenFlowTestSerial install -r -t '.\app\build\outputs\apk\androidTest\debug\app-debug-androidTest.apk'
& $TokenFlowAdb -s $TokenFlowTestSerial shell am instrument -w `
  'xyz.mek030399.tokenflow.debug.test/androidx.test.runner.AndroidJUnitRunner'
```

测试完成后的包清理由隔离 AVD 自己承担，不对 `127.0.0.1:5557` 执行卸载或 `pm clear`。

### 离线界面截图

完成上面的隔离设备核对与两个调试 APK 的安装后，可在 API 28 及以上的一次性 AVD 使用虚构数据采集各页面截图。普通测试默认跳过此用例。使用 PowerShell 7.4 或更新版本保留二进制管道数据。

```powershell
& $TokenFlowAdb -s $TokenFlowTestSerial shell am instrument -w `
  -e class xyz.mek030399.tokenflow.ui.UiGalleryAndroidTest -e captureGallery true `
  'xyz.mek030399.tokenflow.debug.test/androidx.test.runner.AndroidJUnitRunner'
New-Item -ItemType Directory -Force -Path output/ui-refresh/screenshots | Out-Null
& $TokenFlowAdb -s $TokenFlowTestSerial exec-out run-as xyz.mek030399.tokenflow.debug tar -c -C files/ui-gallery . |
  tar -x -C output/ui-refresh/screenshots
```

验收时检查长消息展开与收起、模型检索及取消多选、输入法遮挡、数字清空重输、敏感字段显隐、深浅主题对比度，以及短屏侧栏最后一个入口的可达性。

### 分段朗读专项

完成前述隔离 AVD 身份核验和安装后运行以下测试。播放器使用本地测试 WAV，长文合成由离线测试源模拟，不读取真实 MiMo 密钥。语音截图通过 `captureSpeech` 显式开启。

```powershell
& $TokenFlowAdb -s $TokenFlowTestSerial shell am instrument -w `
  -e class xyz.mek030399.tokenflow.ui.SpeechReadingAndroidTest,xyz.mek030399.tokenflow.ui.SpeechPlayerBarAndroidTest,xyz.mek030399.tokenflow.ui.SpeechPlaybackControllerTest `
  -e captureSpeech true 'xyz.mek030399.tokenflow.debug.test/androidx.test.runner.AndroidJUnitRunner'
& $TokenFlowAdb -s $TokenFlowTestSerial logcat -d -s TokenFlowTtsTest:I
New-Item -ItemType Directory -Force -Path output/tts/screenshots | Out-Null
& $TokenFlowAdb -s $TokenFlowTestSerial exec-out run-as xyz.mek030399.tokenflow.debug tar -c -C files/speech-gallery . |
  tar -x -C output/tts/screenshots
```

日志里的起播时间包含本地解析、模拟响应和播放器准备时间。衔接等待值由播放器事件与文件时长推算。真实网络耗时、服务计费、音色衔接及扬声器实际静音长度仍需单独验收。

## 受保护设备覆盖安装

目标：`127.0.0.1:5557`

允许：

- `adb connect`
- 查询包信息
- `adb install -r` 覆盖 Debug APK
- 显式启动 App 和人工冒烟

禁止：

- `adb uninstall`
- `adb shell pm clear`
- 安装 AndroidTest APK
- `am instrument` 或 `connectedDebugAndroidTest`
- 用 `-d` 强行降级
- 遇到签名冲突后通过卸载绕过

### 部署步骤

```powershell
$TokenFlowAdb = 'C:\Users\Mek\AppData\Local\Android\Sdk\platform-tools\adb.exe'
$TokenFlowDevice = '127.0.0.1:5557'
$TokenFlowDebugApk = '.\app\build\outputs\apk\debug\app-debug.apk'

& $TokenFlowAdb connect $TokenFlowDevice
# 首次安装新包时可能查不到包信息；保留输出用于区分首次安装和后续覆盖。
& $TokenFlowAdb -s $TokenFlowDevice shell dumpsys package xyz.mek030399.tokenflow.debug |
  Select-String 'versionName|versionCode|firstInstallTime|lastUpdateTime'

& $TokenFlowAdb -s $TokenFlowDevice install -r -t $TokenFlowDebugApk
& $TokenFlowAdb -s $TokenFlowDevice shell am start -n `
  'xyz.mek030399.tokenflow.debug/xyz.mek030399.tokenflow.MainActivity'

& $TokenFlowAdb -s $TokenFlowDevice shell dumpsys package xyz.mek030399.tokenflow.debug |
  Select-String 'versionName|versionCode|firstInstallTime|lastUpdateTime'
```

`xyz.mek030399.tokenflow.debug` 首次安装时会创建全新的应用沙箱；后续再次执行 `install -r` 时，其 `firstInstallTime` 应保持不变、`lastUpdateTime` 应更新。当前设备原有基线是旧包 `com.tokenflow.chat.debug`，它不会被新包覆盖或迁移，新旧 Debug 包可以并存。

若返回 `INSTALL_FAILED_UPDATE_INCOMPATIBLE`，说明 APK 签名与已安装包不同。停止部署并找回同签名 APK/keystore；不得卸载。若版本号更低，重新构建正确版本，不使用 `-d`。

正式 APK 的包名是 `xyz.mek030399.tokenflow`，与 Debug 包不同。部署前必须先确认目标包和历史签名，不能把 Debug 覆盖成功当作正式升级验证，也不能把旧 `com.tokenflow.chat` 的安装视为新包的上一版本。

## 手工验收矩阵

| 范围 | 最低检查 |
| --- | --- |
| Android 版本 | API 26 手机、API 36 手机 |
| 屏幕 | 手机竖/横屏、`>=600dp` 平板、`>=1000dp` 三栏 |
| 协议 | 三种协议各至少一次连续多轮、停止和重试 |
| 供应商请求头 | JSON 编辑、校验、格式化和取消；Claude Code/OpenCode/Pi 模板切换保留手动及鉴权头；自定义鉴权时 API Key 留空；模型列表/聊天/重试沿用保存值；旧归档清空提示与导入回滚 |
| 上下文 | 清空上下文分割线、重载、分支和历史附件 |
| 流式 UI | 长正文、过程、Token/cache、完成前后按钮不抖动 |
| Markdown | 长文、表格、代码、外部 URL、本地 citation、伪造 citation |
| 工作区 | 收藏级联、笔记重写、快照去重、知识检索过程和来源预览 |
| 自定义智能体 | 全新工作区无预装项、自行创建/Markdown 导入、工作区及分享入口一致、开始聊天、编辑/删除及配置归档；升级保留已有自定义副本和会话提示词 |
| 智能体提示词 | 智能体编辑页和聊天设置中的全屏文本预览、滚动和编辑。返回后保存并重新打开，核对完整长文本和跟随全局时的只读预览 |
| 智能体 Markdown 导入 | UTF-8/BOM、`.md` 大小写、512 KiB 边界、非法编码/超限/空正文、取消选择、标题与文件名回退、重复导入生成独立智能体 |
| 设备信息工具 | 普通聊天和智能体分别读取时间、系统时区、电量及充电状态；更改时区后再次读取、无读数情况、关闭联网工具仍可用、最大工具调用数为 0 时禁用 |
| 附件 | 图片、相机 EXIF、PDF、Word、Excel、视觉兜底 |
| 生命周期 | 进程中断恢复、旋转、软键盘、切换会话继续生成 |
| 外观 | 中英文、六主题、字体/字间距/行间距、头像裁剪 |
| 语音 | 首段起播后预取、切换段落、调速、失败重试、缓存清理、后台暂停、切会话停止及旋转保留进度 |
| Infinite Cloud | 指纹首次确认/变化阻断、Python/Node/Shell、附件上传、Assistant 产物、后台恢复、文件 SAF、stdio/HTTP MCP、自动执行指引、输入框尺寸、预算和保存状态、真实调用状态 |

### Infinite Cloud 专用测试环境

端到端验收必须使用专用低权限 Linux 测试账号，不得使用生产服务器或保存真实资料的账号。测试主机需要 POSIX shell、Python 3，并为 JavaScript 场景安装 Node.js；准备 Ed25519、ECDSA 和 RSA-SHA2 测试私钥，以及一个可替换主机密钥的隔离 SSH/SFTP 服务。

stdio MCP fixture 应通过 SSH exec 启动并覆盖初始化、工具发现、调用和断线清理。Streamable HTTP fixture 应只从已验证 SSH 隧道访问，并同时覆盖 loopback HTTP 与保留原主机名校验的 HTTPS。验收结束后清理测试账号的 `~/.tokenflow/infinite-cloud/`；不要把测试凭据、远端日志或产物提交仓库。

调用策略验收覆盖普通聊天和智能体，包括运行 Python 并返回实际输出、处理附件并交付可下载文件、查询远程目录，以及只解释代码或明确要求不执行。新消息检查提示词与实际工具定义一致。用旧版必用消息验证显式重新生成继承模式，覆盖三协议的强制选择字段和 Anthropic 的扩展思考兼容。

失败场景覆盖未暴露工具、无效参数、远端报错、预算为 0、取消及不可用 MCP。界面回归检查 Cloud 开关前后输入框尺寸一致、设置保存期间暂缓发送、保存失败与切换会话后草稿仍可恢复。调用状态以真实执行事件为准。

App 侧 instrumentation 仍只能在具有独立 boot ID 的 disposable AVD 执行。Linux fixture 与 AVD 缺少任一项时，构建通过不能替代真实 SSH/MCP E2E，发布记录必须明确标记未运行的场景。

真实供应商限流、计费、协议兼容、在线 Exa/InfoFlow/MiMo、Infinite Cloud SSH/MCP 和正式签名覆盖升级仍需单独 E2E 验收，不能由 MockWebServer 或 JVM 测试证明。

## 测试失败记录

提交问题时至少记录：

- Git commit、构建变体、包名、versionCode/versionName
- `gradlew --version` 的 Gradle/JVM 信息
- 设备序列号、API level、product/model 和 boot ID 是否与受保护设备重复
- 失败任务与首个根因堆栈，不上传 API Key、完整聊天正文或签名材料
- 涉及迁移时记录升级前 schema/version，不要先清数据复测

## 搜索、上下文与分享回归

- JVM：近期轮次与边界、80% 触发/输出预留、图片/文档/工具估算、有界分批摘要、失败和取消；草稿跨会话归属、搜索竞态与首次加载定位。
- 隔离设备：字面子串查询、中文/英文、归档、特殊字符、分页和删除；摘要提交/手动确认、原文保留、取消/失败、重试与分支引用；v7/v8 到 v9 的 schema 校验与数据保留。
- 分享：单项与多项副本、源 URI 失效、实际字节限制、私有状态恢复、已有草稿追加、重复 Intent、首次模型配置和旋转。只在隔离设备运行 App/Test APK 自动化。
- 手工调试可以在用户指定设备上使用 `adb install -r`；这不授予卸载、清理数据或安装测试 APK 的权限。

## 后台生成与范围回归

- JVM 覆盖知识范围兼容默认值、任务幂等、取消与准备失败、应用级任务跨 ViewModel 重建、提交草稿归属与恢复。
- 隔离 AVD 覆盖失败重试/取消、实际前台服务提升、后台完成通知、停止按钮与前台静默完成。测试模型流为本地 fixture，不发起真实供应商请求。
- 范围测试覆盖空选择、指定片段和工具不能越界、过滤先于分页限额、9 → 10 数据保留与不匹配结构拒绝。历史 7/8 → 9 兼容测试继续保留。

## Markdown 显示回归记录（2026-10-29）

针对已完成回复中的表格行高错位、中文标点附近的加粗和服务内部引用标记，使用截图中的结构构造本地回归内容。

- `testDebugUnitTest --rerun-tasks`：344 项通过，包含 11 项新增的加粗／引用兼容测试。
- `lintDebug`：0 错误、98 条警告；`assembleDebug` 与 `assembleDebugAndroidTest` 通过。
- 全新隔离 AVD `codex_tokenflow_markdown_20261029`（API 36，`emulator-5580`）上 5 项页面回归通过：变长单元格同行等高与两列宽度、字体倍率变化、宽表横向滚动、代码块间距与复制、AMOLED 深色主题链接。
- 代码块间距检查使用真实文本布局高度与容器高度的差值，避免把 Compose 已包含内边距的语义边界当成文字边界。旧断言在修复前调试包中也会失败。
- 截图、设备结果和本地调试 APK 位于被 Git 忽略的 `output/markdown-display-fix`。没有连接供应商服务，也没有在保留用户数据的设备上安装或运行测试 APK。

本次检查验证本地排版和交互，不代表已在用户具体设备上重现或验收；调试包与正式 GitHub 包使用不同的应用 ID。此修复纳入 `2.6.3`，正式包和发布状态以 GitHub Release 为准。
