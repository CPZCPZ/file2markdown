# File2Markdown

> 基于 Java Spring Boot 的多格式文件转 Markdown 服务，专为 RAG（检索增强生成）知识库构建设计。  
> 支持 Word / Excel / PPT / PDF / 图片 OCR / 音频语音识别 / HTML / 邮件 等 23 种文件格式，全部本地化处理，无需联网。

---

## 快速开始

### 方式一：Docker Compose 启动（推荐，开箱即用）

> 无需安装任何依赖，Docker 镜像已内置 JDK、Tesseract OCR、ffmpeg，并在构建时**自动下载**指定语言的 Vosk 语音模型。

**第一步：选择你需要的语音识别语言**

编辑 `docker-compose.yml`，修改 `VOSK_LANGUAGES` 参数：

```yaml
build:
  args:
    # 在这里配置需要的语言 (逗号分隔)
    # 构建时会自动下载对应模型并打包进镜像
    VOSK_LANGUAGES: "zh,en,ja,ko"   # 示例: 中文+英文+日语+韩语
```

> 支持的语言代码：`zh` `en` `ja` `ko` `fr` `de` `es` `ru` `pt` `it` `nl` `pl` `uk` `tr` `ar` `fa` `hi` `vi` `ca` `el` `cs` `uz` `kk` `tl` `eo`（共 25 种）

**第二步：构建并启动**

```bash
# 克隆项目
git clone <your-repo-url> && cd file2markdown

# 一键构建并启动（首次构建会自动下载语音模型，约 5-15 分钟）
docker-compose up -d --build

# 查看日志
docker-compose logs -f

# 停止服务
docker-compose down
```

启动成功后访问：**http://localhost:8090/**

构建日志中会显示模型下载进度：

```
[下载中] 中文 (zh): vosk-model-small-cn-0.22.zip ...
[完成]   中文 (zh) -> /opt/vosk/model-zh
[下载中] English (en): vosk-model-small-en-us-0.15.zip ...
[完成]   English (en) -> /opt/vosk/model-en
```

> **说明**：模型会被打包进 Docker 镜像中，打包后的镜像可直接私有化部署到任何环境，无需再次下载。应用启动时会自动扫描 `/opt/vosk/` 目录下的所有 `model-{lang}` 目录。

#### 自定义运行时配置

通过 `docker-compose.yml` 中的 `environment` 修改配置：

```yaml
environment:
  - JAVA_OPTS=-Xms512m -Xmx2g                      # 调整 JVM 内存
  - SERVER_PORT=8090                                 # 修改端口
  - FILE2MARKDOWN_VOSK_DEFAULT-LANGUAGE=zh           # 默认语音识别语言
  - FILE2MARKDOWN_TESSERACT_LANGUAGE=chi_sim+eng     # OCR 语言
```

#### 使用更高精度的语音模型

默认下载的是轻量级 small 模型。如需更高精度，可在宿主机下载大模型并挂载：

```bash
# 下载中文大模型 (1.3GB)
wget https://alphacephei.com/vosk/models/vosk-model-cn-0.22.zip
unzip vosk-model-cn-0.22.zip
mv vosk-model-cn-0.22 vosk-model-zh-large

# 在 docker-compose.yml 的 volumes 中挂载替换:
# volumes:
#   - ./vosk-model-zh-large:/opt/vosk/model-zh
```

---

### 方式二：JAR 包直接启动（生产环境）

#### 前置依赖

| 依赖 | 最低版本 | 用途 | 必须？ |
|------|----------|------|--------|
| **JDK** | 17+ | Java 运行环境 | 是 |
| **Maven** | 3.8+ | 构建工具 | 是（仅构建时） |
| **Tesseract OCR** | 5.x | 图片/扫描件 OCR | 仅 OCR 功能需要 |
| **ffmpeg** | 4.x+ | 音频格式转换 | 仅音频功能需要 |
| **Vosk 模型** | - | 离线语音识别 | 仅音频功能需要 |

#### 安装系统依赖 (Ubuntu/Debian)

```bash
# Tesseract OCR + 中英文语言包
sudo apt update
sudo apt install -y tesseract-ocr tesseract-ocr-chi-sim tesseract-ocr-eng

# ffmpeg（音频转换需要）
sudo apt install -y ffmpeg

# 验证安装
tesseract --version && ffmpeg -version
```

#### 下载 Vosk 语音模型

```bash
# 创建模型目录
sudo mkdir -p /opt/vosk

# 下载中文小模型（42MB，适合一般场景）
wget https://alphacephei.com/vosk/models/vosk-model-small-cn-0.22.zip
sudo unzip vosk-model-small-cn-0.22.zip -d /opt/vosk
sudo mv /opt/vosk/vosk-model-small-cn-0.22 /opt/vosk/model

# 或下载中文大模型（1.3GB，精度更高）
# wget https://alphacephei.com/vosk/models/vosk-model-cn-0.22.zip
```

#### 构建并启动

```bash
cd file2markdown

# 打包为可执行 JAR
mvn clean package -DskipTests

# 启动服务
java -jar target/file2markdown-1.0.0-SNAPSHOT.jar
```

#### 运行时覆盖配置

```bash
java -jar target/file2markdown-1.0.0-SNAPSHOT.jar \
  --server.port=9090 \
  --file2markdown.tesseract.data-path=/usr/share/tesseract-ocr/5/tessdata \
  --file2markdown.vosk.model-path=/opt/vosk/model
```

---

### 方式三：Maven 开发模式启动

```bash
cd file2markdown

# 直接运行（支持热重启）
mvn spring-boot:run
```

---

### 启动成功标志

```
  .   ____          _            __ _ _
 /\\ / ___'_ __ _ _(_)_ __  __ _ \ \ \ \
( ( )\___ | '_ | '_| | '_ \/ _` | \ \ \ \
 \\/  ___)| |_)| | | | | || (_| |  ) ) ) )
  '  |____| .__|_| |_|_| |_\__, | / / / /
 =========|_|==============|___/=/_/_/_/

Started File2MarkdownApplication in X.XXX seconds
Tomcat started on port 8090 (http)
```

启动后在浏览器访问：**http://localhost:8090/**

---

## 功能概述

将常见的非结构化文件一键转换为 Markdown 格式，方便后续 RAG 项目中进行文本分块、向量化等处理。

### 支持的文件类型（23 种）

| 类别 | 格式 | 转换库 | 说明 |
|------|------|--------|------|
| Word | `.doc` `.docx` | Apache POI | 保留标题/列表/表格/图片/公式 |
| Excel | `.xls` `.xlsx` | Apache POI | 每个 Sheet 转为 Markdown 表格 |
| PPT | `.ppt` `.pptx` | Apache POI | 提取幻灯片文本/备注 |
| PDF | `.pdf` | PDFBox + Tess4J | 智能区分文本型/扫描件，自动 OCR |
| 图片 | `.jpg` `.jpeg` `.png` | Tess4J (OCR) | 图片预处理 + 文字识别 |
| 音频 | `.mp3` `.wav` `.flac` `.ogg` `.m4a` `.aac` `.wma` | Vosk + ffmpeg | 离线语音识别，提取音频元数据 |
| 网页 | `.html` `.htm` | Jsoup + Flexmark | HTML 结构化转 Markdown |
| 邮件 | `.eml` | Jakarta Mail | 提取邮件头/正文/附件信息 |
| 数据 | `.csv` `.json` | Commons CSV / Jackson | CSV 转表格，JSON 格式化 |
| 文本 | `.txt` | 原生 Java | 自动编码检测（GBK/UTF-8 等） |

### 核心特性

- **全本地化处理** — 所有转换均在本地完成，无需联网，支持私有化部署
- **PDF 智能处理** — 自动区分文本型/扫描件/混合型 PDF，按页决策
- **OCR 支持** — 基于 Tesseract 识别扫描件和图片中的文字（支持中英文）
- **离线语音识别** — 基于 Vosk 引擎，支持 7 种常见音频格式转文字
- **Docker 一键部署** — 提供 Dockerfile 和 docker-compose.yml，开箱即用
- **内置前端页面** — 拖拽上传 + 实时预览转换效果（含音频播放器）
- **RESTful API** — 支持单文件/批量转换
- **文件编码自动检测** — 自动识别 GBK/UTF-8/ISO-8859-1 等编码

---

## 使用方式

### 前端页面（推荐）

启动后直接在浏览器中访问：`http://localhost:8090/`

页面功能：
- **拖拽/点击上传** — 支持同时选择多个文件
- **一键转换** — 点击「开始转换」批量处理所有文件
- **转换状态** — 实时显示每个文件的转换状态
- **预览** — 左右分栏：左侧原文件预览（含音频播放），右侧 Markdown 渲染效果
- **Markdown 源码** — 可切换 Tab 查看原始 Markdown 文本
- **下载** — 一键下载转换后的 `.md` 文件

### REST API

#### 单文件转换

```bash
curl -X POST http://localhost:8090/api/v1/convert \
  -F "file=@/path/to/your/document.pdf"
```

响应示例：

```json
{
  "success": true,
  "message": "转换成功",
  "fileName": "document.pdf",
  "fileType": "pdf",
  "markdown": "# PDF 文件: document.pdf\n\n## 第 1 页\n\n...",
  "convertTimeMs": 1234
}
```

#### 批量转换

```bash
curl -X POST http://localhost:8090/api/v1/convert/batch \
  -F "files=@file1.docx" \
  -F "files=@file2.pdf" \
  -F "files=@recording.mp3"
```

#### 获取支持的文件类型

```bash
curl http://localhost:8090/api/v1/convert/supported-types
```

#### 健康检查

```bash
curl http://localhost:8090/api/v1/convert/health
```

---

## 配置说明

项目配置文件位于 `src/main/resources/application.yml`：

```yaml
server:
  port: 8090                          # 服务端口

spring:
  servlet:
    multipart:
      max-file-size: 100MB            # 单文件最大 100MB
      max-request-size: 200MB         # 单次请求最大 200MB

file2markdown:
  temp-dir: ${java.io.tmpdir}/file2markdown

  # Tesseract OCR 配置
  tesseract:
    data-path: /usr/share/tesseract-ocr/5/tessdata
    language: chi_sim+eng             # 多语言用 + 连接

  # PDF 处理配置
  pdf:
    scan-text-threshold: 20           # 扫描件判定阈值
    ocr-dpi: 300                      # OCR 渲染 DPI

  # Vosk 语音识别配置 (多语言)
  vosk:
    default-language: zh              # 默认识别语言
    model-base-dir: /opt/vosk         # 模型基础目录 (自动扫描 model-{lang} 子目录)
    sample-rate: 16000                # 采样率 (Hz)
```

### 关键配置项

| 配置项 | 说明 | 默认值 |
|--------|------|--------|
| `tesseract.data-path` | Tesseract 训练数据目录 | `/usr/share/tesseract-ocr/5/tessdata` |
| `tesseract.language` | OCR 语言，多语言用 `+` 连接 | `chi_sim+eng` |
| `pdf.scan-text-threshold` | 扫描件判定阈值（每页文字数） | `20` |
| `pdf.ocr-dpi` | PDF 页面渲染为图片的 DPI | `300` |
| `vosk.default-language` | 默认语音识别语言 | `zh` |
| `vosk.model-base-dir` | 模型目录 (自动扫描 `model-{lang}` 子目录) | `/opt/vosk` |
| `vosk.sample-rate` | 语音识别采样率 (Hz) | `16000` |

### 不同操作系统的 Tesseract 路径

| 系统 | tessdata 路径 |
|------|--------------|
| Ubuntu/Debian | `/usr/share/tesseract-ocr/5/tessdata` |
| CentOS/RHEL | `/usr/share/tesseract/tessdata` |
| macOS (Homebrew) | `/opt/homebrew/share/tessdata` |
| Windows | `C:\Program Files\Tesseract-OCR\tessdata` |

---

## 音频文件转换（多语言支持）

### 工作原理

音频转换采用全本地化方案，不依赖任何在线 API：

1. **格式转换** — 通过 ffmpeg 将任意音频格式转为标准 WAV（16kHz, 单声道, 16-bit PCM）
2. **元数据提取** — 通过 ffprobe 获取时长、采样率、编码格式等信息
3. **语音识别** — 根据指定的语言选择对应的 Vosk 模型进行离线语音转文字
4. **Markdown 构建** — 将音频信息和识别文本输出为结构化 Markdown

### 支持的音频格式

| 格式 | 扩展名 | 说明 |
|------|--------|------|
| MP3 | `.mp3` | 最常见的压缩音频格式 |
| WAV | `.wav` | 无损 PCM 音频 |
| FLAC | `.flac` | 无损压缩音频 |
| OGG | `.ogg` | 开源音频容器格式 |
| M4A | `.m4a` | AAC 编码的 MPEG-4 音频 |
| AAC | `.aac` | 高级音频编码 |
| WMA | `.wma` | Windows Media Audio |

### 支持的识别语言（25 种）

Vosk 提供 25+ 种语言的离线识别模型，按需下载对应语言的模型即可启用：

| 语言 | 代码 | 轻量模型（推荐移动端/树莓派） | 大模型（推荐服务器高精度） |
|------|------|-------------------------------|---------------------------|
| **中文** | `zh` | [vosk-model-small-cn-0.22](https://alphacephei.com/vosk/models/vosk-model-small-cn-0.22.zip) (42MB) | [vosk-model-cn-0.22](https://alphacephei.com/vosk/models/vosk-model-cn-0.22.zip) (1.3GB) |
| **英语** | `en` | [vosk-model-small-en-us-0.15](https://alphacephei.com/vosk/models/vosk-model-small-en-us-0.15.zip) (40MB) | [vosk-model-en-us-0.22](https://alphacephei.com/vosk/models/vosk-model-en-us-0.22.zip) (1.8GB) |
| **日语** | `ja` | [vosk-model-small-ja-0.22](https://alphacephei.com/vosk/models/vosk-model-small-ja-0.22.zip) (48MB) | [vosk-model-ja-0.22](https://alphacephei.com/vosk/models/vosk-model-ja-0.22.zip) (1.0GB) |
| **韩语** | `ko` | [vosk-model-small-ko-0.22](https://alphacephei.com/vosk/models/vosk-model-small-ko-0.22.zip) (42MB) | — |
| **法语** | `fr` | [vosk-model-small-fr-0.22](https://alphacephei.com/vosk/models/vosk-model-small-fr-0.22.zip) (41MB) | [vosk-model-fr-0.22](https://alphacephei.com/vosk/models/vosk-model-fr-0.22.zip) (1.4GB) |
| **德语** | `de` | [vosk-model-small-de-0.15](https://alphacephei.com/vosk/models/vosk-model-small-de-0.15.zip) (45MB) | [vosk-model-de-0.21](https://alphacephei.com/vosk/models/vosk-model-de-0.21.zip) (1.9GB) |
| **西班牙语** | `es` | [vosk-model-small-es-0.42](https://alphacephei.com/vosk/models/vosk-model-small-es-0.42.zip) (39MB) | [vosk-model-es-0.42](https://alphacephei.com/vosk/models/vosk-model-es-0.42.zip) (1.4GB) |
| **俄语** | `ru` | [vosk-model-small-ru-0.22](https://alphacephei.com/vosk/models/vosk-model-small-ru-0.22.zip) (45MB) | [vosk-model-ru-0.42](https://alphacephei.com/vosk/models/vosk-model-ru-0.42.zip) (1.8GB) |
| **葡萄牙语** | `pt` | [vosk-model-small-pt-0.3](https://alphacephei.com/vosk/models/vosk-model-small-pt-0.3.zip) (31MB) | [vosk-model-pt-fb-v0.1.1-20220516_2113](https://alphacephei.com/vosk/models/vosk-model-pt-fb-v0.1.1-20220516_2113.zip) (1.6GB) |
| **意大利语** | `it` | [vosk-model-small-it-0.22](https://alphacephei.com/vosk/models/vosk-model-small-it-0.22.zip) (48MB) | [vosk-model-it-0.22](https://alphacephei.com/vosk/models/vosk-model-it-0.22.zip) (1.2GB) |
| **荷兰语** | `nl` | [vosk-model-small-nl-0.22](https://alphacephei.com/vosk/models/vosk-model-small-nl-0.22.zip) (39MB) | [vosk-model-nl-0.22](https://alphacephei.com/vosk/models/vosk-model-nl-0.22.zip) (1.0GB) |
| **波兰语** | `pl` | [vosk-model-small-pl-0.22](https://alphacephei.com/vosk/models/vosk-model-small-pl-0.22.zip) (50MB) | — |
| **乌克兰语** | `uk` | [vosk-model-small-uk-v3-nano](https://alphacephei.com/vosk/models/vosk-model-small-uk-v3-nano.zip) (73MB) | [vosk-model-uk-v3](https://alphacephei.com/vosk/models/vosk-model-uk-v3.zip) (343MB) |
| **土耳其语** | `tr` | [vosk-model-small-tr-0.3](https://alphacephei.com/vosk/models/vosk-model-small-tr-0.3.zip) (35MB) | — |
| **阿拉伯语** | `ar` | [vosk-model-ar-mgb2-0.4](https://alphacephei.com/vosk/models/vosk-model-ar-mgb2-0.4.zip) (318MB) | — |
| **波斯语** | `fa` | [vosk-model-small-fa-0.5](https://alphacephei.com/vosk/models/vosk-model-small-fa-0.5.zip) (60MB) | [vosk-model-fa-0.5](https://alphacephei.com/vosk/models/vosk-model-fa-0.5.zip) (1.0GB) |
| **印地语** | `hi` | [vosk-model-small-hi-0.22](https://alphacephei.com/vosk/models/vosk-model-small-hi-0.22.zip) (42MB) | [vosk-model-hi-0.22](https://alphacephei.com/vosk/models/vosk-model-hi-0.22.zip) (1.5GB) |
| **越南语** | `vi` | [vosk-model-small-vn-0.4](https://alphacephei.com/vosk/models/vosk-model-small-vn-0.4.zip) (32MB) | [vosk-model-vn-0.4](https://alphacephei.com/vosk/models/vosk-model-vn-0.4.zip) (78MB) |
| **加泰罗尼亚语** | `ca` | [vosk-model-small-ca-0.4](https://alphacephei.com/vosk/models/vosk-model-small-ca-0.4.zip) (42MB) | — |
| **希腊语** | `el` | — | [vosk-model-el-gr-0.7](https://alphacephei.com/vosk/models/vosk-model-el-gr-0.7.zip) (1.1GB) |
| **捷克语** | `cs` | [vosk-model-small-cs-0.4-rhasspy](https://alphacephei.com/vosk/models/vosk-model-small-cs-0.4-rhasspy.zip) (44MB) | — |
| **乌兹别克语** | `uz` | [vosk-model-small-uz-0.22](https://alphacephei.com/vosk/models/vosk-model-small-uz-0.22.zip) (49MB) | — |
| **哈萨克语** | `kk` | [vosk-model-small-kz-0.15](https://alphacephei.com/vosk/models/vosk-model-small-kz-0.15.zip) (42MB) | [vosk-model-kz-0.15](https://alphacephei.com/vosk/models/vosk-model-kz-0.15.zip) (378MB) |
| **菲律宾语** | `tl` | [vosk-model-tl-ph-generic-0.6](https://alphacephei.com/vosk/models/vosk-model-tl-ph-generic-0.6.zip) (320MB) | — |
| **世界语** | `eo` | [vosk-model-small-eo-0.42](https://alphacephei.com/vosk/models/vosk-model-small-eo-0.42.zip) (42MB) | — |

> 完整模型列表和最新版本请访问：https://alphacephei.com/vosk/models

### 添加语言模型

#### Docker 方式（推荐）

只需修改 `docker-compose.yml` 中的一行配置，重新构建即可：

```yaml
build:
  args:
    VOSK_LANGUAGES: "zh,en,ja,ko,fr,de"   # 加上你需要的语言代码
```

```bash
docker-compose up -d --build    # 重新构建并启动
```

构建时自动下载并打包，部署后**无需联网**。

#### 非 Docker 方式

手动下载模型到 `model-base-dir` 目录（默认 `/opt/vosk`）：

```bash
# 1. 下载模型
wget https://alphacephei.com/vosk/models/vosk-model-small-ja-0.22.zip

# 2. 解压到 model-{lang} 格式的目录
unzip vosk-model-small-ja-0.22.zip -d /opt/vosk
mv /opt/vosk/vosk-model-small-ja-0.22 /opt/vosk/model-ja

# 3. 重启服务即可, 应用会自动发现新模型
```

也可使用项目自带的批量下载脚本：

```bash
# 一键下载多个语言模型
./scripts/download-vosk-models.sh "zh,en,ja,ko" /opt/vosk
```

> 应用启动时自动扫描 `model-base-dir` 下所有 `model-{lang}` 目录，无需修改配置文件。

### API 语言参数

转换音频文件时可通过 `language` 参数指定识别语言（不指定则使用默认语言）：

```bash
# 使用中文识别
curl -X POST http://localhost:8090/api/v1/convert?language=zh \
  -F "file=@recording.mp3"

# 使用英文识别
curl -X POST http://localhost:8090/api/v1/convert?language=en \
  -F "file=@podcast.mp3"

# 使用日文识别
curl -X POST http://localhost:8090/api/v1/convert?language=ja \
  -F "file=@interview.wav"

# 查询已配置的语言列表
curl http://localhost:8090/api/v1/convert/audio-languages
```

前端页面上传音频文件时，会自动显示语言选择下拉框。

### 输出示例

```markdown
# 音频文件: meeting_recording.mp3

## 音频信息

| 属性 | 值 |
| --- | --- |
| 文件格式 | MP3 |
| 时长 | 5 分 32 秒 |
| 采样率 | 44100 Hz |
| 声道 | 单声道 |
| 比特率 | 128 kbps |
| 编码格式 | mp3 |
| 识别语言 | 中文 (zh) |

## 语音识别内容

今天的会议主要讨论了三个议题第一个是关于产品的新功能开发计划...
```

---

## 项目结构

```
file2markdown/
├── pom.xml                                   # Maven 依赖配置
├── Dockerfile                                # Docker 镜像构建文件
├── docker-compose.yml                        # Docker Compose 编排文件
├── .dockerignore                             # Docker 构建排除规则
├── scripts/
│   └── download-vosk-models.sh               # Vosk 模型批量下载脚本 (支持 25 种语言)
├── README.md
├── src/main/
│   ├── java/com/yys/file2markdown/
│   │   ├── File2MarkdownApplication.java     # Spring Boot 启动类
│   │   ├── config/
│   │   │   ├── AppConfig.java                # 应用配置（Tesseract / PDF / Vosk）
│   │   │   ├── AsyncTaskConfig.java          # 异步线程池配置
│   │   │   └── WebConfig.java                # CORS 跨域 + 静态资源配置
│   │   ├── controller/
│   │   │   └── FileConvertController.java    # REST API 控制器
│   │   ├── service/
│   │   │   └── FileConvertService.java       # 文件转换业务服务
│   │   ├── converter/
│   │   │   ├── FileConverter.java            # 转换器接口
│   │   │   ├── ConvertResult.java            # 转换结果 DTO
│   │   │   ├── ConverterFactory.java         # 转换器工厂（按扩展名分派）
│   │   │   ├── impl/
│   │   │   │   ├── DocxMarkdownConverter.java   # Word (doc/docx)
│   │   │   │   ├── XlsxMarkdownConverter.java   # Excel (xls/xlsx)
│   │   │   │   ├── PptxMarkdownConverter.java   # PPT (ppt/pptx)
│   │   │   │   ├── PdfMarkdownConverter.java    # PDF (文本+OCR)
│   │   │   │   ├── ImageMarkdownConverter.java  # 图片 OCR (jpg/jpeg/png)
│   │   │   │   ├── AudioMarkdownConverter.java  # 音频语音识别 (mp3/wav/flac/...)
│   │   │   │   ├── HtmlMarkdownConverter.java   # HTML (html/htm)
│   │   │   │   ├── EmlMarkdownConverter.java    # 邮件 (eml)
│   │   │   │   ├── CsvMarkdownConverter.java    # CSV
│   │   │   │   ├── JsonMarkdownConverter.java   # JSON
│   │   │   │   └── TxtMarkdownConverter.java    # 纯文本 (txt)
│   │   │   └── util/
│   │   │       ├── MarkdownBuilder.java         # Markdown 构建工具
│   │   │       ├── TableToMarkdown.java         # 表格转 Markdown
│   │   │       ├── EncodingDetector.java        # 文件编码检测
│   │   │       ├── ImagePreprocessor.java       # OCR 图片预处理
│   │   │       └── OmmlToLatexConverter.java    # OMML → LaTeX 转换
│   │   ├── model/
│   │   │   └── ConvertResponse.java          # API 响应模型
│   │   └── exception/
│   │       ├── ConversionException.java      # 转换异常
│   │       ├── UnsupportedFileTypeException.java
│   │       └── GlobalExceptionHandler.java   # 全局异常处理
│   └── resources/
│       ├── application.yml                   # 应用配置文件
│       └── static/
│           └── index.html                    # 前端页面
```

---

## 常见问题

### Q: 不需要音频功能，可以跳过 ffmpeg 和 Vosk 安装吗？

可以。不安装 ffmpeg 和 Vosk 模型时：
- **doc/docx/xls/xlsx/ppt/pptx/csv/json/txt/html/eml** → 正常转换
- **jpg/jpeg/png** → 需要 Tesseract，否则报错
- **pdf** → 文本型正常，扫描件需要 Tesseract
- **mp3/wav/flac/ogg/m4a/aac/wma** → 转换时会提示缺少依赖

### Q: 不需要 OCR 功能，可以跳过 Tesseract 安装吗？

可以。不安装 Tesseract 时，只有图片和扫描件 PDF 的 OCR 功能不可用，其他文件类型均可正常转换。

### Q: 启动时端口被占用？

```bash
# 查看端口占用
ss -tlnp | grep 8090

# 方法 1: 杀掉占用进程
kill -9 <PID>

# 方法 2: 换一个端口启动
java -jar target/file2markdown-1.0.0-SNAPSHOT.jar --server.port=9090
```

### Q: OCR 识别结果为空或乱码？

1. 确认已安装正确的语言包：`tesseract --list-langs`
2. 确认 `application.yml` 中的 `data-path` 指向正确的 `tessdata` 目录
3. 尝试使用 **best** 版本的训练数据：

```bash
cd /usr/share/tesseract-ocr/5/tessdata/
sudo wget https://github.com/tesseract-ocr/tessdata_best/raw/main/chi_sim.traineddata
sudo wget https://github.com/tesseract-ocr/tessdata_best/raw/main/eng.traineddata
```

### Q: 音频识别结果不准确？

1. 确认使用了合适的语音模型（大模型精度更高）
2. 音频质量影响识别效果——背景噪音大、说话不清晰会降低准确率
3. 确保音频中主要是中文或英文语音，模型需要与语言匹配

### Q: 上传大文件时超时？

修改 `application.yml` 中的文件大小限制：

```yaml
spring:
  servlet:
    multipart:
      max-file-size: 500MB
      max-request-size: 1GB
```

### Q: Docker 构建太慢？

首次构建需要下载 Maven 依赖、Vosk 模型等，耗时较长。后续构建会利用 Docker 缓存，速度会显著提升。

也可以先在本地构建 JAR，然后只构建运行时镜像：

```bash
# 本地构建 JAR
mvn clean package -DskipTests

# 使用简化 Dockerfile（只拷贝 JAR，不包含 Maven 构建阶段）
docker build -t file2markdown:latest --target runtime .
```

### Q: 如何只支持部分文件类型？

项目使用 Spring 自动注入机制，只需删除或注释对应 `Converter` 类上的 `@Component` 注解即可禁用该类型。

---

## 技术栈

| 组件 | 版本 | 用途 |
|------|------|------|
| Spring Boot | 3.2.5 | Web 框架 |
| Apache POI | 5.2.5 | Word / Excel / PPT 解析 |
| Apache PDFBox | 3.0.2 | PDF 文本提取 + 页面渲染 |
| Tess4J | 5.11.0 | Tesseract OCR Java 封装 |
| Vosk | 0.3.45 | 离线语音识别引擎 |
| ffmpeg | (系统安装) | 音频格式转换 |
| Jsoup | 1.17.2 | HTML 解析 |
| Flexmark | 0.64.8 | HTML → Markdown 转换 |
| Commons CSV | 1.11.0 | CSV 解析 |
| Jackson | (Spring 管理) | JSON 解析 |
| Jakarta Mail | (Spring 管理) | EML 邮件解析 |
| juniversalchardet | 2.4.0 | 文件编码自动检测 |

---

## License

MIT
