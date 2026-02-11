package com.yys.file2markdown.converter.util;

import lombok.extern.slf4j.Slf4j;

import java.awt.*;
import java.awt.color.ColorSpace;
import java.awt.image.*;

/**
 * OCR 图片预处理工具类
 * <p>
 * 通过一系列图像处理操作提升 Tesseract OCR 的识别准确率:
 * 1. 放大 (小图放大到合适尺寸)
 * 2. 灰度化
 * 3. 对比度增强
 * 4. 二值化 (自适应阈值)
 * 5. 降噪 (中值滤波)
 * </p>
 */
@Slf4j
public class ImagePreprocessor {

    /** 送入 OCR 的最小宽度 (像素), 小于此值会被放大 */
    private static final int MIN_OCR_WIDTH = 1500;
    /** 送入 OCR 的最小高度 (像素) */
    private static final int MIN_OCR_HEIGHT = 1000;

    private ImagePreprocessor() {}

    /**
     * 完整预处理流程: 放大 -> 灰度 -> 增强对比度 -> 二值化 -> 降噪
     *
     * @param source 原始图片
     * @return 预处理后的图片
     */
    public static BufferedImage preprocess(BufferedImage source) {
        if (source == null) return null;

        long start = System.currentTimeMillis();

        BufferedImage result = source;

        // 1. 放大小图
        result = upscaleIfNeeded(result);

        // 2. 灰度化
        result = toGrayscale(result);

        // 3. 对比度增强
        result = enhanceContrast(result, 1.5f, 0);

        // 4. 自适应二值化 (Otsu 方法)
        result = otsuBinarize(result);

        // 5. 降噪 (3x3 中值滤波)
        result = medianFilter(result, 3);

        log.debug("图片预处理完成: {}x{} -> {}x{}, 耗时 {}ms",
                source.getWidth(), source.getHeight(),
                result.getWidth(), result.getHeight(),
                System.currentTimeMillis() - start);

        return result;
    }

    /**
     * 轻度预处理 (适用于已经比较清晰的 PDF 渲染图片):
     * 灰度 -> 轻微对比度增强 -> 二值化
     */
    public static BufferedImage preprocessLight(BufferedImage source) {
        if (source == null) return null;

        BufferedImage result = source;
        result = toGrayscale(result);
        result = enhanceContrast(result, 1.3f, 10);
        result = otsuBinarize(result);
        return result;
    }

    // ==================== 具体处理步骤 ====================

    /**
     * 放大小图: 如果图片宽或高低于阈值, 按比例放大
     */
    public static BufferedImage upscaleIfNeeded(BufferedImage image) {
        int w = image.getWidth();
        int h = image.getHeight();

        double scaleX = (double) MIN_OCR_WIDTH / w;
        double scaleY = (double) MIN_OCR_HEIGHT / h;
        double scale = Math.max(scaleX, scaleY);

        if (scale <= 1.0) {
            return image; // 已经足够大
        }

        // 限制最大放大倍数
        scale = Math.min(scale, 4.0);

        int newW = (int) (w * scale);
        int newH = (int) (h * scale);

        BufferedImage scaled = new BufferedImage(newW, newH, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2d = scaled.createGraphics();
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.drawImage(image, 0, 0, newW, newH, null);
        g2d.dispose();

        log.debug("图片放大: {}x{} -> {}x{} (scale={}x)", w, h, newW, newH, String.format("%.1f", scale));
        return scaled;
    }

    /**
     * 灰度化
     */
    public static BufferedImage toGrayscale(BufferedImage image) {
        if (image.getType() == BufferedImage.TYPE_BYTE_GRAY) {
            return image;
        }

        BufferedImage gray = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_BYTE_GRAY);
        ColorConvertOp op = new ColorConvertOp(
                image.getColorModel().getColorSpace(),
                ColorSpace.getInstance(ColorSpace.CS_GRAY),
                null);
        op.filter(image, gray);
        return gray;
    }

    /**
     * 对比度和亮度增强
     *
     * @param image    输入图片 (灰度)
     * @param contrast 对比度因子 (>1 增强, <1 降低, 1.0 不变)
     * @param brightness 亮度偏移 (-255 ~ 255)
     */
    public static BufferedImage enhanceContrast(BufferedImage image, float contrast, int brightness) {
        int w = image.getWidth();
        int h = image.getHeight();

        BufferedImage result = new BufferedImage(w, h, image.getType());

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int pixel = image.getRaster().getSample(x, y, 0);
                int newPixel = (int) (contrast * (pixel - 128) + 128 + brightness);
                newPixel = Math.max(0, Math.min(255, newPixel));
                result.getRaster().setSample(x, y, 0, newPixel);
            }
        }

        return result;
    }

    /**
     * Otsu 自适应阈值二值化
     * <p>
     * 自动计算最佳阈值, 将灰度图转为黑白二值图。
     * 比固定阈值更能适应不同亮度的文档。
     * </p>
     */
    public static BufferedImage otsuBinarize(BufferedImage grayImage) {
        int w = grayImage.getWidth();
        int h = grayImage.getHeight();

        // 1. 计算灰度直方图
        int[] histogram = new int[256];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int pixel = grayImage.getRaster().getSample(x, y, 0);
                histogram[pixel]++;
            }
        }

        // 2. Otsu 方法计算最佳阈值
        int totalPixels = w * h;
        int threshold = computeOtsuThreshold(histogram, totalPixels);

        // 3. 二值化
        BufferedImage binary = new BufferedImage(w, h, BufferedImage.TYPE_BYTE_GRAY);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int pixel = grayImage.getRaster().getSample(x, y, 0);
                binary.getRaster().setSample(x, y, 0, pixel > threshold ? 255 : 0);
            }
        }

        log.debug("Otsu 二值化阈值: {}", threshold);
        return binary;
    }

    /**
     * 计算 Otsu 最佳阈值
     */
    private static int computeOtsuThreshold(int[] histogram, int totalPixels) {
        double sumAll = 0;
        for (int i = 0; i < 256; i++) {
            sumAll += (double) i * histogram[i];
        }

        double sumBackground = 0;
        int weightBackground = 0;
        double maxVariance = 0;
        int bestThreshold = 0;

        for (int t = 0; t < 256; t++) {
            weightBackground += histogram[t];
            if (weightBackground == 0) continue;

            int weightForeground = totalPixels - weightBackground;
            if (weightForeground == 0) break;

            sumBackground += (double) t * histogram[t];

            double meanBackground = sumBackground / weightBackground;
            double meanForeground = (sumAll - sumBackground) / weightForeground;

            double variance = (double) weightBackground * weightForeground
                    * (meanBackground - meanForeground) * (meanBackground - meanForeground);

            if (variance > maxVariance) {
                maxVariance = variance;
                bestThreshold = t;
            }
        }

        return bestThreshold;
    }

    /**
     * 中值滤波降噪
     *
     * @param image  输入灰度图
     * @param kernel 滤波核大小 (奇数, 如 3, 5)
     */
    public static BufferedImage medianFilter(BufferedImage image, int kernel) {
        int w = image.getWidth();
        int h = image.getHeight();
        int radius = kernel / 2;

        BufferedImage result = new BufferedImage(w, h, image.getType());
        int[] neighbors = new int[kernel * kernel];

        for (int y = radius; y < h - radius; y++) {
            for (int x = radius; x < w - radius; x++) {
                int idx = 0;
                for (int ky = -radius; ky <= radius; ky++) {
                    for (int kx = -radius; kx <= radius; kx++) {
                        neighbors[idx++] = image.getRaster().getSample(x + kx, y + ky, 0);
                    }
                }
                java.util.Arrays.sort(neighbors, 0, idx);
                result.getRaster().setSample(x, y, 0, neighbors[idx / 2]);
            }
        }

        // 边缘像素直接复制
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (y < radius || y >= h - radius || x < radius || x >= w - radius) {
                    result.getRaster().setSample(x, y, 0, image.getRaster().getSample(x, y, 0));
                }
            }
        }

        return result;
    }
}

