# ======================== Build Stage ========================
FROM eclipse-temurin:17-jdk-jammy AS builder

WORKDIR /build
COPY pom.xml .
COPY src ./src

RUN apt-get update && \
    apt-get install -y --no-install-recommends maven && \
    mvn clean package -DskipTests && \
    rm -rf /root/.m2/repository

# ======================== Runtime Stage ========================
FROM eclipse-temurin:17-jre-jammy

LABEL maintainer="file2markdown"
LABEL description="多格式文件转 Markdown 服务 (含 OCR + 多语言语音识别)"

# ---- 要包含的语音识别语言 (逗号分隔) ----
# 支持: zh,en,ja,ko,fr,de,es,ru,pt,it,nl,pl,uk,tr,ar,fa,hi,vi,ca,el,cs,uz,kk,tl,eo
# 修改此参数可控制 Docker 镜像中包含哪些语言的语音模型
ARG VOSK_LANGUAGES="zh,en"

RUN apt-get update && apt-get install -y --no-install-recommends \
    tesseract-ocr \
    tesseract-ocr-chi-sim \
    tesseract-ocr-eng \
    ffmpeg \
    wget \
    unzip \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /app

# 拷贝模型下载脚本并执行
COPY scripts/download-vosk-models.sh /tmp/download-vosk-models.sh
RUN chmod +x /tmp/download-vosk-models.sh && \
    /tmp/download-vosk-models.sh "${VOSK_LANGUAGES}" /opt/vosk && \
    rm /tmp/download-vosk-models.sh

RUN mkdir -p /app/output/images

COPY --from=builder /build/target/file2markdown-1.0.0-SNAPSHOT.jar /app/app.jar

EXPOSE 8090

ENV JAVA_OPTS="-Xms256m -Xmx1g"

HEALTHCHECK --interval=30s --timeout=10s --retries=3 \
    CMD curl -f http://localhost:${SERVER_PORT:-8090}/api/v1/convert/health || exit 1

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar /app/app.jar"]
