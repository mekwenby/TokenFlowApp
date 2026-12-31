# Android 架构说明

## 系统边界

一念通流 Android App 是单模块原生客户端，采用 BYOK 直连模式。用户在 App 中配置供应商、API Base URL 和 API Key 或自定义鉴权头，模型请求直接发往对应端点；Android App 不依赖仓库中的 Go 网关、网页端或旧 `/mobile/v1` 接口。

```mermaid
flowchart LR
    UI["Jetpack Compose UI"] --> VM["AppViewModel\nStateFlow + drafts"]
    VM --> DS["ChatDataSource"]
    VM --> Coordinator["Application generation coordinator"]
    Coordinator --> DS
    Coordinator --> FGS["dataSync foreground service\nnotifications and stop actions"]
    DS --> Repo["ChatRepository"]
    Repo --> DB["Room v13"]
    Repo --> Files["App private files"]
    Repo --> Engine["DirectChatEngine"]
    Engine --> Gateway["ModelGateway adapters"]
    Gateway --> Provider["User-configured model API"]
    Engine --> Tools["WebToolExecutor"]
    Tools --> Offline["Offline calculator / unit converter"]
    Tools --> Device["Device time / timezone / battery"]
    Tools --> KB["Local knowledge FTS"]
    Tools --> Exa["Exa search"]
    Tools --> Reader["URL reader / InfoFlow"]
    Tools --> Cloud["Infinite Cloud\nSSH / SFTP / MCP"]
    Repo --> Secrets["SecretStore\nAndroid Keystore"]
    Repo --> TTS["MiMo TTS"]
```

## 工程形态

- 根工程名为 `TokenFlowChat`，只有 `:app` 一个 Gradle 模块。
- UI 使用 Jetpack Compose 和 Material 3。
- [`TokenFlowApplication`](../app/src/main/java/xyz/mek030399/tokenflow/TokenFlowApplication.kt) 创建 [`AppContainer`](../app/src/main/java/xyz/mek030399/tokenflow/data/AppContainer.kt)，后者组装数据库、文件存储、网络客户端和 Repository。
- [`MainActivity`](../app/src/main/java/xyz/mek030399/tokenflow/MainActivity.kt) 创建 [`AppViewModel`](../app/src/main/java/xyz/mek030399/tokenflow/ui/AppViewModel.kt) 并挂载 Compose。
- 依赖注入为显式构造和 `AppContainer` 手工装配，不使用 Hilt/Dagger。

## 分层职责

| 层 | 主要组件 | 职责 |
| --- | --- | --- |
| UI | `ChatApp.kt`、`WorkspaceScreens.kt`、`MarkdownRenderer.kt` | 页面、导航、输入、Markdown、弹窗、响应式布局和交互状态 |
| 状态 | `AppViewModel.kt` | `StateFlow<AppUiState>`、每会话生成任务、导航和工作区操作 |
| 业务编排 | `ChatRepository.kt` / `ChatDataSource` | 会话事务、上下文、消息落盘、知识预取、模型调用、自动标题、视觉与 TTS |
| 生成引擎 | `DirectChatEngine.kt` | 流式事件、有限传输重试、思考参数降级、工具循环和 usage 汇总 |
| 协议边界 | `ApiClient.kt`、`SseParser.kt` | OpenAI Chat、OpenAI Responses、Anthropic 请求/响应和 SSE 归一化 |
| 本地数据 | `LocalDatabase.kt` | Room 实体、DAO、事务、外键和显式迁移 |
| 文件与知识 | `AttachmentStore.kt`、`KnowledgeStore.kt`、`LocalAvatarStore.kt` | 私有文件生命周期、文档提取、分块、FTS、图片处理和头像 |
| 安全与归档 | `SecretStore.kt`、`ConfigArchive.kt` | 凭据加密、加密配置导入导出 |
| 模型与可选工具 | `OfflineCalculationTools.kt`、`DeviceInfoTools.kt`、`WebTools.kt`、`InfiniteCloud.kt`、`MimoTtsClient.kt` | 本地计算、设备信息、联网工具、SSH/SFTP、远端任务、MCP 和语音生成 |

## 消息生成数据流

1. UI 将正文、附件、会话配置和手动知识片段交给 `AppViewModel`。
2. ViewModel 为当前会话启动独立 coroutine job；不同会话的生成任务互不复用。
3. Repository 在写入新用户消息前解析附件，并在知识库模式开启时执行本地检索。
4. 准备用户消息与 metadata，固定本轮知识片段 ID 和视觉描述；此时仅准备附件私有副本，不提交用户消息，保证压缩失败可以完整恢复草稿。
5. Repository 根据最近一次“清空上下文”边界和 `ContextPolicy` 构造历史，注入系统提示词、本地知识和附件内容；实际工具 session 在提交前准备并复用，需要时先生成有界的滚动摘要。新用户消息、附件索引、摘要和回复占位在同一 Room 事务提交，失败则恢复草稿。
6. `DirectChatEngine` 调用选定协议的 `ModelGateway`，把不同供应商事件统一为文本、思考、工具、usage 和完成/错误事件。
7. 工具调用由 `WebToolExecutor` 统一分派。每次生成创建独立且可关闭的 `ToolSession`：本地/网页工具按既有边界运行；会话启用 Infinite Cloud 时，附件先上传，普通脚本通过不落任务表的即时协议执行。只有当前用户消息明确要求后台任务时才暴露持久任务工具。远端 MCP tools 只发现一次，并在该 session 内复用已验证的 SSH/MCP channel。结果回送给模型，初始化警告和过程事件持续合并到当前 Assistant metadata，结束或取消时统一释放 channel。
8. 流式正文和状态实时更新 UI；完成、失败或中断时都持久化最终正文、过程、Token usage、知识引用以及生成时的助手昵称和模型身份快照。

生成中的消息在进程恢复时会被标记为中断，而不是伪装成成功完成。

## 上下文与知识检索

- “清空上下文”写入逻辑边界，不删除已有消息；边界之前的消息不会进入后续模型请求。
- 开启知识库后，App 先用本次非空用户正文执行本地 FTS 检索，默认最多补足 5 个片段。
- 手动片段优先并保持顺序；自动结果按 chunk ID 去重。手动选择已经达到或超过 5 个时不再自动补充。
- 最终 chunk ID 写入用户消息 metadata，并以不可信的 `<local_knowledge>` 上下文注入，正文总上限为 20,000 字符。
- 模型主动调用 `search_knowledge` 时仍走本地工具路径。自动检索、手动加载和工具检索都会产生过程事件。
- 可引用片段携带 `KnowledgeCitation`。模型只能复制已提供的 `[[KB:<chunkId>]]` 标记，Markdown 层只把 Assistant metadata 允许的标记渲染为 App 内链接。
- 删除文档后，历史 citation 或 chunk ID 会被安全忽略；App 不把未知 ID 当作有效来源。

## 协议归一化

三个协议在 Adapter 边界分别编码，但上层使用统一模型：

- canonical user/assistant/tool 消息
- 文本、思考和工具调用流事件
- 输入、输出、缓存读取/写入 Token usage
- 工具定义、工具执行结果和最终停止原因

这样 Repository、过程 UI 和持久化不需要按供应商分叉。协议特有字段的新增应先在 `Models.kt` 中定义兼容默认值，再分别补齐请求、SSE 和非流式解析测试。

供应商请求头在模型操作开始时读取为不可变快照，模型调用、工具循环及重试沿用该快照，模型列表请求走同一供应商请求头合并规则。已启用的自定义鉴权头覆盖协议默认鉴权；模板应用是编辑动作，生成标识并保存静态值，不在发送时展开变量。模型 HTTP 传输只跟随同源重定向，其他工具和服务使用各自的客户端，不继承供应商请求头。

`calculate` 和 `convert_units` 与联网工具共用上述定义、调用和结果通道，也计入同一 `maxToolCalls` 额度。只要额度大于零，它们就可供模型调用；额度为零时，引擎不向任何协议发送工具定义。离线执行器不发起网络请求，但工具参数由模型生成，执行结果会进入下一轮模型请求。

## 持久化边界

- 结构化数据存放于 Room v13；保留已有 v11 的会话 kind 与 companion 资料结构，兼容写入时保留原 kind；全局用户昵称存于 `app_settings`，会话通过 `nicknameMode` 继承或覆盖。
- 智能体只从 `agents` 表读取用户保存的配置，App 不捆绑默认智能体或角色提示词。既有会话持有独立提示词快照，移除预装定义不删除用户配置、旧版本已保存的自定义副本或历史会话，无需数据库迁移。
- Infinite Cloud 私钥、口令、MCP 环境值和 HTTP 请求头值只进入 `SecretStore`；Room 保存服务器、固定指纹、非敏感 MCP 定义和任务索引。
- Assistant/User 扩展信息存放在消息行内 JSON metadata；可选字段使用默认值兼容旧记录，通常不需要修改 Room 表。
- 附件、知识原文件和头像放在 App 私有文件目录；Room 只保存索引和路径。
- API Key 不存入 Room，由 `SecretStore` 使用 Android Keystore 加密后写入私有 SharedPreferences。
- 供应商自定义请求头按 provider ID 以加密 JSON 保存在 `SecretStore`，不新增 Room 列或迁移；加密配置归档包含其完整配置，导入应用时替换对应供应商的请求头。
- TTS 音频是可重建缓存，不进入 Room。

更详细的数据位置和删除语义见 [数据与安全](DATA_AND_SECURITY.md)。

## 分段语音

`AppViewModel` 持有单个 `SpeechSynthesisCoordinator`，由 Activity 提供仅使用应用上下文的播放器工厂。播放器按需创建，在 ViewModel 清理时释放。会话或正文变化时停止播放，后台暂停和配置变化分别处理。语音与后台模型生成使用独立的任务和生命周期。

1. Repository 核对消息身份、正文与完成状态。MiMo 客户端固定本次音色，在后台用与 UI 共用的 Markdown 解析器生成语音文本，创建分段计划。
2. 调度器优先加载当前段，听到播放器的播放事件后预取后续两段。每段在磁盘缓存中单独校验，按索引向 Media3 队列追加连续就绪的文件。非末段的队尾事件会等待下一段，最终段的队尾事件才表示全文结束。
3. 当前源、请求任务和播放器队列编号共同隔离过期回调。单独的 StateFlow 驱动固定播放条，播放器仅在播放期间每 250 毫秒上报位置，消息列表只观察当前朗读的消息和播放意图。

## 响应式 UI

`ChatApp.kt` 负责页面分发、全局设置和通知，`ChatWorkspace.kt` 管理聊天与输入交互，`ProvidersScreen.kt` 管理供应商及模型草稿。工作区与配置页共用 `TokenFlowControls.kt` 的输入、单选、多选、开关和自适应编辑器。聊天正文草稿由 ViewModel 按会话持有，展开状态、选区与输入法组合状态由同一个 Compose 输入控件管理。

布局直接基于 Compose `BoxWithConstraints` 的可用宽度，不使用 Android WindowSizeClass：

| 宽度 | 布局 |
| --- | --- |
| `< 600dp` | 手机布局，导航使用抽屉 |
| `>= 600dp` | 常驻导航侧栏 |
| `>= 1000dp` | Chat 可显示第三栏 inspector |

Chat 的会话列表与“功能与设置”入口互斥占用侧栏剩余高度并分别保留滚动位置；其他工作区的导航入口也位于独立滚动区域，保证横屏短高度和大字体下最后一项仍可访问。

新增固定格式控件时应给出稳定尺寸或约束，避免流式内容、Token 行或动态按钮造成布局抖动。

## 关键设计约束

- 保持 App 对 Go 后端无运行时依赖。
- 数据库升级必须增加显式 migration，并提交新的 Room schema 快照；禁止 destructive fallback。
- 不在请求日志或诊断信息中记录 API Key、完整请求正文或签名凭据。
- Provider Base URL 与 URL Reader 的安全策略不同，不要共用一套宽松校验。
- 过程、usage、citation 和消息正文必须在完成、错误与取消路径上保持一致落盘。
- 删除会话依赖 Room 外键级联删除消息、附件和收藏；UI 还应立即过滤陈旧状态。

## 搜索与分享入口

`searchMessages` 用 Room 参数化子串查询和时间/消息 ID 游标返回有界片段。ViewModel 在 300 ms 防抖后查询，以版本号阻止过期结果覆盖新请求。搜索导航先载入目标会话，再发布滚动目标，避免空列表消费定位事件。

`ContextBuilder` 统一轮次选择、摘要来源校验和 Token 估算；`ContextCompressor` 按模型容量分批合并历史，通过可注入的无工具模型调用返回候选。手动摘要须显式保存，自动摘要和本轮消息一起提交。工具 session 只发现一次，后续工具轮次在发出请求前再次检查容量。

`MainActivity` 接受系统分享 Intent，并使用可恢复的事件 ID 去重。`ShareDraftStore` 拥有附件副本与原子草稿状态；ViewModel 按会话管理文字和附件，输入框不再拥有独立文本状态。分享目标选择只追加草稿，模型初始化完成前保留待导入内容。

## 应用级生成任务

GenerationCoordinator 使用 Application 生命周期的 CoroutineScope 持有请求与准备阶段，GenerationService 只负责前台提升、状态通知和停止命令；ViewModel 观察完整快照，重建后不重新发请求。启动前等待前台服务成功提升；未能提升时恢复提交草稿。收尾先检查数据库中的 requestId 接受状态并原子恢复/清理草稿，再发布非运行状态。进程恢复仅标记中断，不恢复网络调用。

历史 `9 -> 10` 显式新增会话 `knowledgeScopeJson` 列，以兼容默认值表示全部知识文档。`10 -> 12` 添加已有 v11 的 `conversations.kind` 和 `companion_profiles` 兼容结构，`11 -> 12` 保留现有结构后交给 Room 校验；`12 -> 13` 新增 `app_settings.userNickname` 与 `conversations.nicknameMode`，已有非空会话昵称转为 `OVERRIDE`。不做数据库降级或破坏性重建，兼容结构不新增功能 UI。
