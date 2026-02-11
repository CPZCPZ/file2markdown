# File2Markdown

> 基于 Java Spring Boot 的多格式文件转 Markdown 服务，专为 RAG（检索增强生成）知识库构建设计。

## 功能概述

将常见的非结构化文件一键转换为 Markdown 格式，方便后续 RAG 项目中进行文本分块、向量化等处理。

### 支持的文件类型（16 种）

| 类别 | 格式 | 转换库 |
|------|------|--------|
| Word | `.doc` `.docx` | Apache POI |
| Excel | `.xls` `.xlsx` | Apache POI |
| PPT | `.ppt` `.pptx` | Apache POI |
| PDF | `.pdf` | Apache PDFBox + Tess4J (OCR) |
| 图片 | `.jpg` `.jpeg` `.png` | Tess4J (OCR) |
| 网页 | `.html` `.htm` | Jsoup + Flexmark |
| 邮件 | `.eml` | Jakarta Mail |
| 数据 | `.csv` `.json` | Commons CSV / Jackson |
| 文本 | `.txt` | 原生 Java (自动编码检测) |

### 特性

- ✅ 纯 Java 实现，无 Python/外部进程依赖
- ✅ PDF 智能处理：自动区分文本型 / 扫描件 / 混合型 PDF，按页决策
- ✅ OCR 支持：基于 Tesseract 识别扫描件和图片中的文字（支持中英文）
- ✅ 内置前端页面：拖拽上传 + 实时预览转换效果
- ✅ RESTful API：支持单文件 / 批量转换
- ✅ 文件编码自动检测（GBK / UTF-8 / ISO-8859-1 等）

---

## 环境要求

| 依赖 | 最低版本 | 说明 |
|------|----------|------|
| **JDK** | 17+ | 推荐 21（项目已测试 OpenJDK 21） |
| **Maven** | 3.8+ | 构建工具 |
| **Tesseract OCR** | 5.x | OCR 引擎（图片/扫描件 PDF 功能必需） |

> **注意**：如果你不需要 OCR 功能（即不处理图片和扫描件 PDF），可以跳过 Tesseract 安装，其他文件类型均可正常使用。

---

## 安装步骤

### 1. 安装 Tesseract OCR

Tesseract 是一个开源 OCR 引擎，项目中的 **Tess4J** 库是它的 Java 封装（JNA 调用本地 Tesseract 库）。因此你的操作系统上必须安装 Tesseract 原生程序和对应的语言训练数据。

#### Ubuntu / Debian

```bash
# 安装 Tesseract 引擎
sudo apt update
sudo apt install -y tesseract-ocr

# 安装语言包（中文简体 + 英文）
sudo apt install -y tesseract-ocr-chi-sim tesseract-ocr-eng

# 验证安装
tesseract --version
# 输出示例: tesseract 5.3.3

# 查看已安装的语言包
tesseract --list-langs
# 应包含: chi_sim, eng
```

安装完成后，语言训练数据文件（`.traineddata`）默认位于：

```
/usr/share/tesseract-ocr/5/tessdata/
├── chi_sim.traineddata   # 中文简体
├── eng.traineddata       # 英文
└── osd.traineddata       # 方向检测
```

> 这个路径已在项目配置文件 `application.yml` 中预设为默认值。

#### CentOS / RHEL / Fedora

```bash
# CentOS 8+ / Fedora
sudo dnf install -y tesseract tesseract-langpack-chi_sim tesseract-langpack-eng

# CentOS 7
sudo yum install -y tesseract tesseract-langpack-chi_sim tesseract-langpack-eng
```

安装后数据路径通常为 `/usr/share/tesseract/tessdata/`，需要修改配置文件。

#### macOS

```bash
brew install tesseract tesseract-lang
```

安装后数据路径通常为 `/usr/local/share/tessdata/` 或 `/opt/homebrew/share/tessdata/`。

#### Windows

1. 从 [UB Mannheim Tesseract](https://github.com/UB-Mannheim/tesseract/wiki) 下载安装程序
2. 安装时勾选需要的语言包（Chinese Simplified、English）
3. 默认安装路径：`C:\Program Files\Tesseract-OCR\tessdata`

#### 使用更高精度的训练数据（可选）

默认安装的是 **fast** 版本的训练数据。如需更高精度，可下载 **best** 版本：

```bash
# 下载 best 版本训练数据（更准确但更慢）
cd /usr/share/tesseract-ocr/5/tessdata/

# 备份原有文件
sudo mv chi_sim.traineddata chi_sim.traineddata.bak
sudo mv eng.traineddata eng.traineddata.bak

# 下载 best 版本
sudo wget https://github.com/tesseract-ocr/tessdata_best/raw/main/chi_sim.traineddata
sudo wget https://github.com/tesseract-ocr/tessdata_best/raw/main/eng.traineddata
```

### 2. 验证 Tesseract 安装

```bash
# 检查 Tesseract 是否可正常运行
tesseract --version

# 检查语言包
tesseract --list-langs

# 检查 .traineddata 文件
ls -la /usr/share/tesseract-ocr/5/tessdata/*.traineddata
```

### 3. 构建项目

```bash
cd /home/yys/cpz_Project/java_project/file2markdown

# 编译（首次执行会下载 Maven 依赖，可能需要几分钟）
mvn clean compile

# 打包为可执行 JAR
mvn clean package -DskipTests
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
  temp-dir: ${java.io.tmpdir}/file2markdown   # 临时文件目录

  # Tesseract OCR 配置
  tesseract:
    data-path: /usr/share/tesseract-ocr/5/tessdata  # tessdata 路径（按实际安装路径修改）
    language: chi_sim+eng             # OCR 语言（中文简体+英文，用 + 连接）

  # PDF 处理配置
  pdf:
    scan-text-threshold: 20           # 每页提取文字数低于此值，判定为扫描件走 OCR
    ocr-dpi: 300                      # OCR 渲染 DPI（越高越清晰但越慢）
```

### 关键配置项

| 配置项 | 说明 | 默认值 |
|--------|------|--------|
| `tesseract.data-path` | Tesseract 训练数据目录路径 | `/usr/share/tesseract-ocr/5/tessdata` |
| `tesseract.language` | OCR 识别语言，多语言用 `+` 连接 | `chi_sim+eng` |
| `pdf.scan-text-threshold` | 扫描件判定阈值（每页文字数） | `20` |
| `pdf.ocr-dpi` | PDF 页面渲染为图片的 DPI | `300` |

#### 常见配置调整场景

```yaml
# 如果 Tesseract 安装在其他路径（如 CentOS）
tesseract:
  data-path: /usr/share/tesseract/tessdata

# 如果不需要中文 OCR，只保留英文
tesseract:
  language: eng

# 如果希望 OCR 更快但精度略低
pdf:
  ocr-dpi: 200

# 如果希望 OCR 更精确但更慢
pdf:
  ocr-dpi: 400
```

---

## 启动项目

### 方式一：Maven 直接运行（开发环境推荐）

```bash
cd /home/yys/cpz_Project/java_project/file2markdown

# 启动服务
mvn spring-boot:run
```

### 方式二：运行打包后的 JAR（生产环境推荐）

```bash
# 先打包
mvn clean package -DskipTests

# 运行 JAR
java -jar target/file2markdown-1.0.0-SNAPSHOT.jar
```

### 方式三：指定配置运行

```bash
# 运行时覆盖配置（例如修改端口和 tessdata 路径）
java -jar target/file2markdown-1.0.0-SNAPSHOT.jar \
  --server.port=9090 \
  --file2markdown.tesseract.data-path=/custom/path/tessdata
```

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

---

## 使用方式

### 前端页面（推荐）

启动后直接在浏览器中访问：

```
http://localhost:8090/
```

页面功能：
- **拖拽 / 点击上传**：支持同时选择多个文件
- **一键转换**：点击「开始转换」批量处理所有文件
- **转换状态**：实时显示每个文件的转换状态（等待 / 转换中 / 成功 / 失败）
- **失败提示**：转换失败的文件会在状态列显示错误原因
- **预览**：左右分栏对比——左侧原文件预览，右侧 Markdown 渲染效果
- **Markdown 源码**：可切换 Tab 查看原始 Markdown 文本
- **下载**：一键下载转换后的 `.md` 文件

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
  -F "files=@file3.png"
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

## 项目结构

```
file2markdown/
├── pom.xml                                   # Maven 依赖配置
├── README.md
├── src/main/
│   ├── java/com/yys/file2markdown/
│   │   ├── File2MarkdownApplication.java     # Spring Boot 启动类
│   │   ├── config/
│   │   │   ├── AppConfig.java                # 应用配置（Tesseract / PDF 参数）
│   │   │   ├── AsyncTaskConfig.java          # 异步线程池配置
│   │   │   └── WebConfig.java                # CORS 跨域配置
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
│   │   │   │   ├── HtmlMarkdownConverter.java   # HTML (html/htm)
│   │   │   │   ├── EmlMarkdownConverter.java    # 邮件 (eml)
│   │   │   │   ├── CsvMarkdownConverter.java    # CSV
│   │   │   │   ├── JsonMarkdownConverter.java   # JSON
│   │   │   │   └── TxtMarkdownConverter.java    # 纯文本 (txt)
│   │   │   └── util/
│   │   │       ├── MarkdownBuilder.java         # Markdown 构建工具
│   │   │       ├── TableToMarkdown.java         # 表格转 Markdown
│   │   │       └── EncodingDetector.java        # 文件编码检测
│   │   ├── model/
│   │   │   └── ConvertResponse.java          # API 响应模型
│   │   └── exception/
│   │       ├── ConversionException.java      # 转换异常
│   │       ├── UnsupportedFileTypeException.java
│   │       └── GlobalExceptionHandler.java   # 全局异常处理
│   └── resources/
│       ├── application.yml                   # 应用配置文件
│       ├── static/
│       │   └── index.html                    # 前端页面
│       └── tessdata/                         # (可选) 内置 tessdata 目录
```

---

## 常见问题

### Q: 启动时端口被占用？

```bash
# 查看端口占用
ss -tlnp | grep 8090

# 方法 1: 杀掉占用进程
kill -9 <PID>

# 方法 2: 换一个端口启动
mvn spring-boot:run -Dspring-boot.run.arguments="--server.port=9090"
```

### Q: OCR 识别结果为空或乱码？

1. 确认已安装正确的语言包：`tesseract --list-langs`
2. 确认 `application.yml` 中的 `data-path` 指向正确的 `tessdata` 目录
3. 尝试使用 **best** 版本的训练数据（见上方安装说明）
4. 对于中文文档，确保 `language` 包含 `chi_sim`

### Q: 不需要 OCR，可以跳过 Tesseract 安装吗？

可以。不安装 Tesseract 时：
- **doc/docx/xls/xlsx/ppt/pptx/csv/json/txt/html/eml** → 正常转换
- **jpg/jpeg/png** → 转换时会报错（因为图片只能靠 OCR）
- **pdf** → 文本型 PDF 正常转换；扫描件 PDF 的 OCR 页面会报错，但文本页面不受影响

### Q: 上传大文件时超时？

修改 `application.yml` 中的文件大小限制：

```yaml
spring:
  servlet:
    multipart:
      max-file-size: 500MB
      max-request-size: 1GB
```

### Q: 如何只支持部分文件类型？

项目使用 Spring 自动注入机制，只需删除或注释对应的 `Converter` 类上的 `@Component` 注解即可禁用该类型。

---

## 技术栈

| 组件 | 版本 | 用途 |
|------|------|------|
| Spring Boot | 3.2.5 | Web 框架 |
| Apache POI | 5.2.5 | Word / Excel / PPT 解析 |
| Apache PDFBox | 3.0.2 | PDF 文本提取 + 页面渲染 |
| Tess4J | 5.11.0 | Tesseract OCR Java 封装 |
| Jsoup | 1.17.2 | HTML 解析 |
| Flexmark | 0.64.8 | HTML → Markdown 转换 |
| Commons CSV | 1.11.0 | CSV 解析 |
| Jackson | (Spring 管理) | JSON 解析 |
| Jakarta Mail | (Spring 管理) | EML 邮件解析 |
| juniversalchardet | 2.4.0 | 文件编码自动检测 |
| Lombok | (Spring 管理) | 简化 Java 代码 |

---

## License

MIT

