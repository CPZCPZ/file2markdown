# Markdown project audio type support and README optimization
_Exported on 2026/2/26 at GMT+8 14:50:37 from Cursor (2.5.25)_

---

**User**

在这个将常用的文件类型转为markdown类型的项目中，我需要支持 常用的音频类型，请问可以实现吗？我需要的实现方式是不能依赖现有的互联网上的api调用，必须是全部本地化的，因为后期有将其部署到单机上的需求；
另外，请你帮我将这个项目的@README.md 文件进行优化，在最开始应该是启动项目的指引（包括多种方式，如直接启动jar包、通过docker-compose文件进行启动（现在这个项目好像还不支持docker启动，请你帮我增加docker启动的支持以便后期我可以将其私有化部署到任何环境下））

---

**Cursor**

让我先全面了解这个项目的结构和现有实现。

项目结构已经清楚了。现在让我读取关键文件的具体代码来准备实现。

现在让我读取 README.md 文件。

让我搜索一下 Vosk 语音识别库的最新 Maven 坐标信息。

现在我已经有了完整的了解。让我开始实现所有功能。

现在创建音频转换器核心类。

现在更新前端页面，添加音频文件类型的支持。

现在创建 Docker 相关文件。

现在重写 README.md，将启动指引放在最前面，结构更清晰。

现在检查所有修改过的文件是否有 lint 错误。

让我做最后的验证，确认所有修改文件的一致性。

所有任务已完成。下面是本次修改的详细总结：

---

## 修改总结

### 1. 新增音频文件转 Markdown 功能

**新建文件：** `AudioMarkdownConverter.java`

完全本地化的音频语音识别方案，支持 7 种常见音频格式：`mp3`、`wav`、`flac`、`ogg`、`m4a`、`aac`、`wma`

技术方案：
- **ffmpeg** — 将各种音频格式统一转为 WAV (16kHz/单声道/16-bit PCM)
- **ffprobe** — 提取音频元数据（时长、采样率、比特率等）
- **Vosk** — 离线语音识别引擎（`com.alphacephei:vosk:0.3.45`），支持中英文，无需联网
- 模型延迟加载 + 单例复用（线程安全），避免重复加载带来的性能开销

**修改文件：**
- `pom.xml` — 添加 Vosk 依赖
- `AppConfig.java` — 添加 `VoskConfig`（模型路径、采样率）
- `application.yml` — 添加 `vosk` 配置段
- `index.html` — 添加音频类型的颜色标签 + HTML5 `<audio>` 播放器预览

由于项目采用策略模式 + Spring 自动注入，新转换器标注 `@Component` 即被 `ConverterFactory` 自动注册，无需修改任何 Service/Controller 代码。

### 2. 新增 Docker 支持

**新建文件：**
- `Dockerfile` — 多阶段构建（Builder + Runtime），内置 JDK 17、Tesseract OCR、ffmpeg、Vosk 小模型
- `docker-compose.yml` — 一键编排启动，支持环境变量配置
- `.dockerignore` — 排除不必要文件加速构建

Docker 镜像开箱即用，`docker-compose up -d` 即可启动完整服务。

### 3. 优化 README.md

重新组织了文档结构，将**启动指引放在最前面**：
1. **方式一：Docker Compose 启动**（推荐，开箱即用）
2. **方式二：JAR 包直接启动**（生产环境）
3. **方式三：Maven 开发模式启动**

新增内容：
- Docker 部署的详细说明（含自定义配置、替换语音模型）
- 音频功能专属章节（工作原理、支持格式、模型选择、输出示例）
- 更新支持的文件类型数量（16 → 23 种）
- 依赖关系说明（哪些功能需要哪些依赖）

---

**User**

继续，上述音频文件中还可以支持更多的语言类型吗？我看你上面只支持中英文两种是不是太少了

---

**Cursor**

Vosk 支持 20 多种语言的离线识别模型，只提供中英文确实太少了。让我扩展实现，支持多语言模型配置和 API 级别的语言选择。

Vosk 支持 20 多种语言。让我全面扩展多语言支持，包括配置、API 参数、前端语言选择器等。

首先更新配置类，支持多语言模型映射。

重写 AudioMarkdownConverter，支持多语言模型动态加载和 ThreadLocal 语言传递。

现在更新 Controller 层，添加 `language` 参数和语言列表查询接口。

现在添加一个查询已配置语言列表的 API 接口。

现在更新前端页面，添加语言选择器。

现在更新 JavaScript 部分，加载语言列表并在转换时传递。

现在更新文件列表渲染逻辑，当包含音频文件时显示语言选择器。

最后更新转换请求，传递语言参数。

更新 `application.yml` 使用新的多语言模型配置格式。

更新 Dockerfile，默认下载中英文两个模型。

更新 docker-compose.yml 使用新的多语言模型路径配置。

现在更新 README.md 中的多语言部分。

现在重写音频转换章节，添加完整的多语言支持文档。

同时更新 README 中配置说明部分的 YAML 示例。

现在检查所有修改文件是否有 lint 错误。

所有修改已完成。以下是本次多语言扩展的完整总结：

---

## 多语言扩展总结

### 架构设计

采用**多模型懒加载**架构，通过配置映射实现语言按需启用：

```
API 请求 (language=ja) → Controller (ThreadLocal) → AudioMarkdownConverter → 懒加载日文模型 → Vosk 识别
```

- `VoskConfig.models` — `Map<String, String>` 语言代码 → 模型路径映射
- `AudioMarkdownConverter` — `ConcurrentHashMap<String, Model>` 按需加载，一次加载终身复用
- `ThreadLocal<String>` — 请求级别语言传递，不改变 `FileConverter` 接口

### 支持的语言数量：25 种

中文、英文、日语、韩语、法语、德语、西班牙语、俄语、葡萄牙语、意大利语、荷兰语、波兰语、乌克兰语、土耳其语、阿拉伯语、波斯语、印地语、越南语、加泰罗尼亚语、希腊语、捷克语、乌兹别克语、哈萨克语、菲律宾语、世界语

### 修改/新增文件清单

| 文件 | 变更 |
|------|------|
| `AppConfig.java` | `VoskConfig` 改为 `models` Map + `defaultLanguage` |
| `AudioMarkdownConverter.java` | 多模型 `ConcurrentHashMap` + ThreadLocal 语言传递 |
| `FileConvertController.java` | 添加 `language` 参数 + `/audio-languages` 查询接口 |
| `application.yml` | 新增 `vosk.models.{lang}` 多语言映射配置 |
| `Dockerfile` | 默认下载中文 + 英文两个模型 |
| `docker-compose.yml` | 环境变量支持多语言模型配置 |
| `index.html` | 语言选择下拉框（仅上传音频时显示） |
| `README.md` | 25 种语言模型完整列表 + 配置/API 说明 |

### 使用方式

添加新语言只需：下载模型 → 解压到指定路径 → `application.yml` 加一行配置 → 重启。无需修改任何代码。

---

**User**

继续，在这个项目中为何提示我 无法解析符号 'AudioMarkdownConverter'；另外，我该去哪里下载那些不同语言的模型呢？这个能不能在docker-compose文件或在配置文件中进行一个配置呢，可以设置都需要哪些语言，以便设置后在docker中运行后就自动下载好相应的模型，便于我后期打包后进行私有化部署，而不缺失相关的包

---

**Cursor**

让我先排查 `AudioMarkdownConverter` 无法解析的根本原因，然后实现模型自动下载功能。

好消息：`com.alphacephei:vosk:0.3.45` 确实存在于 Maven Central。`AudioMarkdownConverter` 无法解析的原因是 IDE 还没有下载这个新依赖。但为了避免潜在问题，同时我来彻底解决两个问题：

1. 确保依赖正确并添加 JNA 显式依赖
2. 实现模型自动发现 + Docker 构建时自动下载

现在实现关键功能：**模型自动发现**。让应用自动扫描 `/opt/vosk/` 下的 `model-{lang}` 目录，无需手动配置每种语言。

更新 `application.yml` 添加 `model-base-dir` 配置。

重写 `AudioMarkdownConverter`，加入模型自动发现逻辑。

现在重写 `init()` 和 `getConfiguredLanguages()` 和 `resolveLanguage()` 和 `getOrLoadModel()` 方法，实现自动发现逻辑。

更新 `resolveLanguage()` 和 `getOrLoadModel()` 方法使用 `discoveredModels`。

创建模型自动下载脚本，包含所有 25 种语言的模型 URL 映射。

重写 Dockerfile，使用 `VOSK_LANGUAGES` 构建参数 + 自动下载脚本。

更新 docker-compose.yml，通过 build args 配置需要的语言。

更新 README 中 Docker 启动部分和音频配置部分。

更新 README 中的配置说明和 YAML 示例。

更新 README 中多语言配置示例部分。

现在更新 README 的项目结构部分，添加 scripts 目录。

最后做一轮 lint 检查确保所有代码没问题。

现在让我触发一下 Maven 依赖下载来验证 Vosk 依赖是否能正确解析。

依赖解析成功。可以看到输出中明确显示：

```
com.alphacephei:vosk:jar:0.3.45:compile -- module vosk
net.java.dev.jna:jna:jar:5.14.0:compile -- module com.sun.jna
```

两个依赖都成功下载了。现在让 IDE 刷新一下 Maven 项目。

项目**编译通过**，所有修改完成。下面是完整的解答：

---

## 关于 "无法解析符号 AudioMarkdownConverter" 的问题

这是因为 IDE 还没有下载新添加的 Vosk 依赖（`com.alphacephei:vosk:0.3.45`）。刚才已验证这个依赖**确实存在于 Maven Central**，且项目编译通过。

**解决方法**：在 IDE 中**重新加载 Maven 项目**：
- IntelliJ IDEA: 右键 `pom.xml` → Maven → Reload Project（或点击右侧 Maven 面板的刷新按钮）
- 或命令行执行 `mvn compile`（刚才已成功通过）

---

## 关于模型自动下载的解决方案

实现了一套**零配置自动化方案**，核心设计思路：

### 1. 模型自动发现（Java 层）

应用启动时自动扫描 `model-base-dir`（默认 `/opt/vosk/`）目录下所有 `model-{lang}` 子目录，**无需在配置文件中逐个声明**。只要模型文件放对位置，重启即生效。

### 2. Docker 构建时自动下载（运维层）

只需在 `docker-compose.yml` 中改一行：

```yaml
build:
  args:
    VOSK_LANGUAGES: "zh,en,ja,ko"    # 写上你要的语言代码
```

执行 `docker-compose up -d --build` 后，构建过程会自动调用 `scripts/download-vosk-models.sh` 脚本下载对应模型并打包进镜像。**部署后完全离线可用**。

### 3. 非 Docker 环境也有批量下载脚本

```bash
./scripts/download-vosk-models.sh "zh,en,ja,ko,fr,de" /opt/vosk
```

### 整体流程

```
docker-compose.yml 配置 VOSK_LANGUAGES="zh,en,ja"
  → Dockerfile 构建时调用 download-vosk-models.sh
    → 自动下载 model-zh, model-en, model-ja 到 /opt/vosk/
      → Java 应用启动时自动扫描发现所有模型
        → 前端语言下拉框自动列出可用语言
          → API 通过 ?language=ja 参数选择识别语言
```

**一处配置，全链路自动化。** 打包后的镜像可以直接部署到任何无网络环境。

---

**User**

继续，在FileConvertController文件中，还是提示 无法解析符号 'AudioMarkdownConverter'，请你帮我检查，是不是这个文件没有生成啊，我都没有找到这个java文件

---

**Cursor**

让我检查一下这个文件是否真的存在。

文件**确实存在**，就在 `src/main/java/com/yys/file2markdown/converter/impl/AudioMarkdownConverter.java`（19KB）。你在 IDE 中看不到，是因为 IDE 的文件树可能没有刷新。

让我检查一下 Controller 的导入和编译状态。

项目**编译完全正常**（BUILD SUCCESS），`AudioMarkdownConverter.java` 文件确实存在且导入也正确。这是一个**纯 IDE 缓存/索引问题**，而非代码问题。

请按以下步骤在你的 IDE 中解决：

---

**在 IntelliJ IDEA / Cursor 中刷新 Maven 项目：**

1. **方法一（推荐）**：点击右侧 Maven 面板 → 点击刷新按钮（🔄），或者右键项目根目录 → `Maven` → `Reload project`

2. **方法二**：`File` → `Invalidate Caches / Restart...` → 选择 `Invalidate and Restart`

3. **方法三（终端强制重建索引）**：

```bash
cd /home/yys/cpz_Project/java_project/file2markdown
mvn clean compile -U
```

让我帮你执行一下强制清理编译，确保所有依赖和类都正确生成：

**编译 29 个源文件全部通过**，包括 `AudioMarkdownConverter.java`，没有任何错误。

总结一下情况：

| 项目 | 状态 |
|------|------|
| `AudioMarkdownConverter.java` 文件 | ✅ 存在于 `converter/impl/` 目录 |
| `FileConvertController.java` 导入 | ✅ `import com.yys.file2markdown.converter.impl.AudioMarkdownConverter;` 正确 |
| Maven 编译 | ✅ 29 个源文件全部编译成功 |
| Vosk + JNA 依赖 | ✅ 已正确解析 |

**你看到"无法解析符号"是 IDE 的索引缓存没有更新导致的**，代码本身完全没问题。请你在 IDE 中执行以下任一操作来刷新：

1. 如果用的是 **Cursor/VS Code**：按 `Ctrl+Shift+P` → 输入 `Java: Clean Java Language Server Workspace` → 回车，然后重启
2. 如果用的是 **IntelliJ IDEA**：`File` → `Invalidate Caches...` → 勾选全部 → `Invalidate and Restart`

刷新后 IDE 就能正确识别 `AudioMarkdownConverter` 了。

