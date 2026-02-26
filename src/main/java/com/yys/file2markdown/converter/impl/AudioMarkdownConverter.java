package com.yys.file2markdown.converter.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yys.file2markdown.config.AppConfig;
import com.yys.file2markdown.converter.ConvertResult;
import com.yys.file2markdown.converter.FileConverter;
import com.yys.file2markdown.converter.util.MarkdownBuilder;
import com.yys.file2markdown.exception.ConversionException;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.vosk.LibVosk;
import org.vosk.LogLevel;
import org.vosk.Model;
import org.vosk.Recognizer;

import javax.sound.sampled.AudioSystem;
import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

/**
 * 音频文件转 Markdown 转换器 (支持多语言离线语音识别)
 * <p>
 * 处理流程:
 * 1. 保存音频流为临时文件
 * 2. 通过 ffprobe 提取音频元数据
 * 3. 通过 ffmpeg 转换为 WAV 格式 (16kHz, 单声道, 16-bit PCM)
 * 4. 根据语言参数选择对应的 Vosk 模型进行语音识别
 * 5. 构建 Markdown 输出
 * <p>
 * 多语言支持:
 * - 通过 application.yml 配置多个语言模型 (vosk.models.xx = /path/to/model)
 * - API 调用时通过 language 参数指定识别语言
 * - 使用 ThreadLocal 在请求链路中传递语言参数
 */
@Slf4j
@Component
public class AudioMarkdownConverter implements FileConverter {

    private static final ThreadLocal<String> LANGUAGE_HINT = new ThreadLocal<>();

    private static final Map<String, String> LANGUAGE_NAMES = Map.ofEntries(
            Map.entry("zh", "中文"),
            Map.entry("en", "English"),
            Map.entry("ja", "日本語"),
            Map.entry("ko", "한국어"),
            Map.entry("ru", "Русский"),
            Map.entry("fr", "Français"),
            Map.entry("de", "Deutsch"),
            Map.entry("es", "Español"),
            Map.entry("pt", "Português"),
            Map.entry("it", "Italiano"),
            Map.entry("nl", "Nederlands"),
            Map.entry("pl", "Polski"),
            Map.entry("uk", "Українська"),
            Map.entry("tr", "Türkçe"),
            Map.entry("ar", "العربية"),
            Map.entry("fa", "فارسی"),
            Map.entry("hi", "हिन्दी"),
            Map.entry("vi", "Tiếng Việt"),
            Map.entry("ca", "Català"),
            Map.entry("el", "Ελληνικά"),
            Map.entry("cs", "Čeština"),
            Map.entry("uz", "O'zbek"),
            Map.entry("kk", "Қазақ"),
            Map.entry("tl", "Filipino"),
            Map.entry("eo", "Esperanto")
    );

    private final AppConfig appConfig;
    private final ObjectMapper objectMapper;
    private final Map<String, Model> loadedModels = new ConcurrentHashMap<>();
    /** 已发现的语言 → 模型路径映射 (启动时扫描确定) */
    private Map<String, String> discoveredModels = new LinkedHashMap<>();

    public AudioMarkdownConverter(AppConfig appConfig) {
        this.appConfig = appConfig;
        this.objectMapper = new ObjectMapper();
        LibVosk.setLogLevel(LogLevel.INFO);
    }

    @PostConstruct
    public void init() {
        Map<String, String> result = new LinkedHashMap<>();

        // 优先使用显式配置
        Map<String, String> explicitModels = appConfig.getVosk().getModels();
        if (explicitModels != null && !explicitModels.isEmpty()) {
            explicitModels.forEach((lang, path) -> {
                if (Files.exists(Path.of(path))) {
                    result.put(lang, path);
                } else {
                    log.warn("Vosk 模型路径不存在, 跳过: {} -> {}", lang, path);
                }
            });
        }

        // 向后兼容单模型配置
        String legacyPath = appConfig.getVosk().getModelPath();
        if (legacyPath != null && !legacyPath.isBlank() && Files.exists(Path.of(legacyPath))) {
            result.putIfAbsent(appConfig.getVosk().getDefaultLanguage(), legacyPath);
        }

        // 自动扫描 modelBaseDir 下的 model-{lang} 目录
        String baseDir = appConfig.getVosk().getModelBaseDir();
        if (baseDir != null && !baseDir.isBlank()) {
            Path basePath = Path.of(baseDir);
            if (Files.exists(basePath) && Files.isDirectory(basePath)) {
                try (Stream<Path> dirs = Files.list(basePath)) {
                    dirs.filter(Files::isDirectory)
                            .filter(p -> p.getFileName().toString().startsWith("model-"))
                            .forEach(p -> {
                                String dirName = p.getFileName().toString();
                                String lang = dirName.substring("model-".length());
                                result.putIfAbsent(lang, p.toAbsolutePath().toString());
                            });
                } catch (IOException e) {
                    log.warn("扫描 Vosk 模型目录失败: {}", baseDir, e);
                }
            }
        }

        discoveredModels = Collections.unmodifiableMap(result);

        if (discoveredModels.isEmpty()) {
            log.warn("未发现任何 Vosk 语音模型, 音频转文字功能不可用。" +
                    "请将模型放置到 {} 目录下 (格式: model-zh, model-en 等)", baseDir);
        } else {
            log.info("Vosk 语音识别已发现 {} 种语言模型: {}, 默认语言: {}",
                    discoveredModels.size(), discoveredModels.keySet(),
                    appConfig.getVosk().getDefaultLanguage());
        }
    }

    public static void setLanguageHint(String language) {
        if (language != null && !language.isBlank()) {
            LANGUAGE_HINT.set(language.toLowerCase().trim());
        }
    }

    public static void clearLanguageHint() {
        LANGUAGE_HINT.remove();
    }

    /**
     * 获取当前已发现的语言列表 (自动扫描 + 显式配置)
     */
    public Set<String> getConfiguredLanguages() {
        return discoveredModels.keySet();
    }

    @Override
    public Set<String> supportedExtensions() {
        return Set.of("mp3", "wav", "flac", "ogg", "m4a", "aac", "wma");
    }

    @Override
    public ConvertResult convert(InputStream inputStream, String fileName) throws ConversionException {
        long start = System.currentTimeMillis();
        String ext = fileName.substring(fileName.lastIndexOf('.') + 1).toLowerCase();

        String language = resolveLanguage();

        Path tempInput = null;
        Path tempWav = null;

        try {
            tempInput = Files.createTempFile("audio_input_", "." + ext);
            Files.copy(inputStream, tempInput, StandardCopyOption.REPLACE_EXISTING);

            Map<String, String> metadata = getAudioMetadata(tempInput);

            tempWav = Files.createTempFile("audio_wav_", ".wav");
            convertToWav(tempInput, tempWav);

            Model model = getOrLoadModel(language);
            String transcription = transcribe(model, tempWav);

            MarkdownBuilder md = new MarkdownBuilder();
            md.heading(1, "音频文件: " + fileName);

            md.heading(2, "音频信息");
            List<String> headers = List.of("属性", "值");
            List<List<String>> rows = new ArrayList<>();
            rows.add(new ArrayList<>(List.of("文件格式", ext.toUpperCase())));
            if (metadata.containsKey("duration")) {
                rows.add(new ArrayList<>(List.of("时长", formatDuration(metadata.get("duration")))));
            }
            if (metadata.containsKey("sample_rate")) {
                rows.add(new ArrayList<>(List.of("采样率", metadata.get("sample_rate") + " Hz")));
            }
            if (metadata.containsKey("channels")) {
                String channelDesc = "1".equals(metadata.get("channels")) ? "单声道" : metadata.get("channels") + " 声道";
                rows.add(new ArrayList<>(List.of("声道", channelDesc)));
            }
            if (metadata.containsKey("bit_rate")) {
                try {
                    long bitRate = Long.parseLong(metadata.get("bit_rate"));
                    String brStr = bitRate > 1000 ? (bitRate / 1000) + " kbps" : bitRate + " bps";
                    rows.add(new ArrayList<>(List.of("比特率", brStr)));
                } catch (NumberFormatException ignored) {
                }
            }
            if (metadata.containsKey("codec_name")) {
                rows.add(new ArrayList<>(List.of("编码格式", metadata.get("codec_name"))));
            }
            String langName = LANGUAGE_NAMES.getOrDefault(language, language);
            rows.add(new ArrayList<>(List.of("识别语言", langName + " (" + language + ")")));
            md.table(headers, rows);

            md.heading(2, "语音识别内容");
            if (transcription != null && !transcription.isBlank()) {
                String[] parts = transcription.split("(?<=[。！？.!?])\\s*");
                StringBuilder paragraph = new StringBuilder();
                for (String part : parts) {
                    paragraph.append(part);
                    if (paragraph.length() > 200) {
                        md.paragraph(paragraph.toString().trim());
                        paragraph.setLength(0);
                    }
                }
                if (!paragraph.isEmpty()) {
                    md.paragraph(paragraph.toString().trim());
                }
            } else {
                md.paragraph("> 语音识别未识别到有效文字内容（可能是纯音乐/噪音/非语音内容）");
            }

            long elapsed = System.currentTimeMillis() - start;
            log.info("音频转换完成: {} (语言: {}, 识别 {} 字符, 耗时 {}ms)", fileName, language,
                    transcription != null ? transcription.length() : 0, elapsed);

            return ConvertResult.builder()
                    .markdown(md.build())
                    .fileName(fileName)
                    .fileType(ext)
                    .convertTimeMs(elapsed)
                    .build();

        } catch (ConversionException e) {
            throw e;
        } catch (Exception e) {
            throw new ConversionException("音频转换失败: " + fileName, e);
        } finally {
            deleteTempFile(tempInput);
            deleteTempFile(tempWav);
            LANGUAGE_HINT.remove();
        }
    }

    private String resolveLanguage() {
        String hint = LANGUAGE_HINT.get();
        if (hint != null && !hint.isBlank()) {
            if (discoveredModels.containsKey(hint)) {
                return hint;
            }
            log.warn("请求的语言 '{}' 无可用模型, 回退到默认语言 '{}' (已发现: {})",
                    hint, appConfig.getVosk().getDefaultLanguage(), discoveredModels.keySet());
        }
        return appConfig.getVosk().getDefaultLanguage();
    }

    private Model getOrLoadModel(String language) throws ConversionException {
        if (discoveredModels.isEmpty()) {
            throw new ConversionException(
                    "未发现任何 Vosk 语音模型。请将模型下载到 " + appConfig.getVosk().getModelBaseDir() +
                            " 目录 (格式: model-zh, model-en 等)。模型下载: https://alphacephei.com/vosk/models");
        }

        return loadedModels.computeIfAbsent(language, lang -> {
            String modelPath = discoveredModels.get(lang);
            if (modelPath == null) {
                throw new RuntimeException(new ConversionException(
                        "语言 '" + lang + "' 无可用模型。已发现的语言: " + discoveredModels.keySet()));
            }

            log.info("加载 Vosk 语音模型: {} (语言: {})", modelPath, lang);
            try {
                Model model = new Model(modelPath);
                log.info("Vosk 语音模型加载成功 (语言: {})", lang);
                return model;
            } catch (IOException e) {
                throw new RuntimeException(new ConversionException(
                        "Vosk 模型加载失败 (语言: " + lang + "): " + e.getMessage(), e));
            }
        });
    }

    private String transcribe(Model model, Path wavFile) throws ConversionException {
        float sampleRate = appConfig.getVosk().getSampleRate();

        try (InputStream ais = AudioSystem.getAudioInputStream(
                new BufferedInputStream(new FileInputStream(wavFile.toFile())));
             Recognizer recognizer = new Recognizer(model, sampleRate)) {

            StringBuilder result = new StringBuilder();
            byte[] buffer = new byte[4096];
            int nbytes;

            while ((nbytes = ais.read(buffer)) >= 0) {
                if (recognizer.acceptWaveForm(buffer, nbytes)) {
                    String text = extractText(recognizer.getResult());
                    if (!text.isEmpty()) {
                        if (!result.isEmpty()) result.append(" ");
                        result.append(text);
                    }
                }
            }

            String finalText = extractText(recognizer.getFinalResult());
            if (!finalText.isEmpty()) {
                if (!result.isEmpty()) result.append(" ");
                result.append(finalText);
            }

            return result.toString().trim();

        } catch (Exception e) {
            throw new ConversionException("语音识别失败: " + e.getMessage(), e);
        }
    }

    private String extractText(String json) {
        try {
            JsonNode node = objectMapper.readTree(json);
            if (node.has("text")) {
                return node.get("text").asText().trim();
            }
        } catch (Exception e) {
            log.warn("解析 Vosk 识别结果失败: {}", json);
        }
        return "";
    }

    private void convertToWav(Path input, Path output) throws ConversionException {
        try {
            List<String> command = List.of(
                    "ffmpeg", "-y",
                    "-i", input.toString(),
                    "-ar", "16000",
                    "-ac", "1",
                    "-sample_fmt", "s16",
                    "-f", "wav",
                    output.toString()
            );

            ProcessBuilder pb = new ProcessBuilder(command);
            pb.redirectErrorStream(true);
            Process process = pb.start();

            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                while (reader.readLine() != null) {
                    // consume output to prevent blocking
                }
            }

            boolean finished = process.waitFor(120, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                throw new ConversionException("ffmpeg 音频转换超时 (>120s)");
            }

            if (process.exitValue() != 0) {
                throw new ConversionException("ffmpeg 音频转换失败, 退出码: " + process.exitValue() +
                        "。请确保系统已安装 ffmpeg");
            }

        } catch (ConversionException e) {
            throw e;
        } catch (Exception e) {
            throw new ConversionException("音频格式转换失败 (需要安装 ffmpeg): " + e.getMessage(), e);
        }
    }

    private Map<String, String> getAudioMetadata(Path audioFile) {
        Map<String, String> metadata = new LinkedHashMap<>();

        try {
            List<String> command = List.of(
                    "ffprobe",
                    "-v", "quiet",
                    "-print_format", "json",
                    "-show_format",
                    "-show_streams",
                    audioFile.toString()
            );

            ProcessBuilder pb = new ProcessBuilder(command);
            pb.redirectErrorStream(true);
            Process process = pb.start();

            String output;
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line);
                }
                output = sb.toString();
            }

            boolean finished = process.waitFor(30, TimeUnit.SECONDS);
            if (!finished || process.exitValue() != 0) {
                log.warn("ffprobe 获取音频元数据失败");
                return metadata;
            }

            JsonNode root = objectMapper.readTree(output);

            if (root.has("format")) {
                JsonNode format = root.get("format");
                if (format.has("duration")) {
                    metadata.put("duration", format.get("duration").asText());
                }
                if (format.has("bit_rate")) {
                    metadata.put("bit_rate", format.get("bit_rate").asText());
                }
            }

            if (root.has("streams")) {
                for (JsonNode stream : root.get("streams")) {
                    if ("audio".equals(stream.path("codec_type").asText())) {
                        if (stream.has("sample_rate")) {
                            metadata.put("sample_rate", stream.get("sample_rate").asText());
                        }
                        if (stream.has("channels")) {
                            metadata.put("channels", String.valueOf(stream.get("channels").asInt()));
                        }
                        if (stream.has("codec_name")) {
                            metadata.put("codec_name", stream.get("codec_name").asText());
                        }
                        break;
                    }
                }
            }

        } catch (Exception e) {
            log.warn("获取音频元数据失败: {}", e.getMessage());
        }

        return metadata;
    }

    private String formatDuration(String durationStr) {
        try {
            double seconds = Double.parseDouble(durationStr);
            int hours = (int) (seconds / 3600);
            int minutes = (int) ((seconds % 3600) / 60);
            int secs = (int) (seconds % 60);

            if (hours > 0) {
                return String.format("%d 小时 %d 分 %d 秒", hours, minutes, secs);
            } else if (minutes > 0) {
                return String.format("%d 分 %d 秒", minutes, secs);
            } else {
                return String.format("%.1f 秒", seconds);
            }
        } catch (NumberFormatException e) {
            return durationStr + " 秒";
        }
    }

    private void deleteTempFile(Path path) {
        if (path != null) {
            try {
                Files.deleteIfExists(path);
            } catch (IOException e) {
                log.warn("删除临时文件失败: {}", path);
            }
        }
    }

    @PreDestroy
    public void cleanup() {
        loadedModels.forEach((lang, model) -> {
            try {
                model.close();
                log.info("Vosk 模型已释放 (语言: {})", lang);
            } catch (Exception e) {
                log.warn("释放 Vosk 模型时出错 (语言: {})", lang, e);
            }
        });
        loadedModels.clear();
    }
}
