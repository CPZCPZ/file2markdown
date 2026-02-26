#!/bin/bash
#
# Vosk 语音模型自动下载脚本
# 用法: ./download-vosk-models.sh "zh,en,ja,ko" [/opt/vosk]
#
# 参数:
#   $1 - 逗号分隔的语言代码列表 (如: zh,en,ja,ko,fr,de)
#   $2 - 模型存储基础目录 (默认: /opt/vosk)
#

set -e

LANGUAGES="${1:-zh,en}"
BASE_DIR="${2:-/opt/vosk}"
VOSK_BASE_URL="https://alphacephei.com/vosk/models"

get_model_filename() {
    local lang="$1"
    case "$lang" in
        zh) echo "vosk-model-small-cn-0.22" ;;
        en) echo "vosk-model-small-en-us-0.15" ;;
        ja) echo "vosk-model-small-ja-0.22" ;;
        ko) echo "vosk-model-small-ko-0.22" ;;
        fr) echo "vosk-model-small-fr-0.22" ;;
        de) echo "vosk-model-small-de-0.15" ;;
        es) echo "vosk-model-small-es-0.42" ;;
        ru) echo "vosk-model-small-ru-0.22" ;;
        pt) echo "vosk-model-small-pt-0.3" ;;
        it) echo "vosk-model-small-it-0.22" ;;
        nl) echo "vosk-model-small-nl-0.22" ;;
        pl) echo "vosk-model-small-pl-0.22" ;;
        uk) echo "vosk-model-small-uk-v3-nano" ;;
        tr) echo "vosk-model-small-tr-0.3" ;;
        ar) echo "vosk-model-ar-mgb2-0.4" ;;
        fa) echo "vosk-model-small-fa-0.5" ;;
        hi) echo "vosk-model-small-hi-0.22" ;;
        vi) echo "vosk-model-small-vn-0.4" ;;
        ca) echo "vosk-model-small-ca-0.4" ;;
        el) echo "vosk-model-el-gr-0.7" ;;
        cs) echo "vosk-model-small-cs-0.4-rhasspy" ;;
        uz) echo "vosk-model-small-uz-0.22" ;;
        kk) echo "vosk-model-small-kz-0.15" ;;
        tl) echo "vosk-model-tl-ph-generic-0.6" ;;
        eo) echo "vosk-model-small-eo-0.42" ;;
        *)
            echo ""
            return 1
            ;;
    esac
}

get_language_name() {
    local lang="$1"
    case "$lang" in
        zh) echo "中文" ;;
        en) echo "English" ;;
        ja) echo "日本語" ;;
        ko) echo "한국어" ;;
        fr) echo "Français" ;;
        de) echo "Deutsch" ;;
        es) echo "Español" ;;
        ru) echo "Русский" ;;
        pt) echo "Português" ;;
        it) echo "Italiano" ;;
        nl) echo "Nederlands" ;;
        pl) echo "Polski" ;;
        uk) echo "Українська" ;;
        tr) echo "Türkçe" ;;
        ar) echo "العربية" ;;
        fa) echo "فارسی" ;;
        hi) echo "हिन्दी" ;;
        vi) echo "Tiếng Việt" ;;
        ca) echo "Català" ;;
        el) echo "Ελληνικά" ;;
        cs) echo "Čeština" ;;
        uz) echo "O'zbek" ;;
        kk) echo "Қазақ" ;;
        tl) echo "Filipino" ;;
        eo) echo "Esperanto" ;;
        *) echo "$lang" ;;
    esac
}

echo "========================================"
echo "  Vosk 语音模型下载器"
echo "========================================"
echo "目标语言: $LANGUAGES"
echo "存储目录: $BASE_DIR"
echo ""

mkdir -p "$BASE_DIR"

IFS=',' read -ra LANG_ARRAY <<< "$LANGUAGES"

SUCCESS_COUNT=0
FAIL_COUNT=0

for lang in "${LANG_ARRAY[@]}"; do
    lang=$(echo "$lang" | tr -d ' ')
    [ -z "$lang" ] && continue

    model_name=$(get_model_filename "$lang")
    if [ -z "$model_name" ]; then
        echo "[跳过] 不支持的语言代码: $lang"
        FAIL_COUNT=$((FAIL_COUNT + 1))
        continue
    fi

    target_dir="$BASE_DIR/model-$lang"
    lang_name=$(get_language_name "$lang")

    if [ -d "$target_dir" ]; then
        echo "[已存在] $lang_name ($lang) -> $target_dir"
        SUCCESS_COUNT=$((SUCCESS_COUNT + 1))
        continue
    fi

    echo "[下载中] $lang_name ($lang): $model_name.zip ..."
    zip_file="/tmp/vosk-model-$lang.zip"

    if wget -q --show-progress "${VOSK_BASE_URL}/${model_name}.zip" -O "$zip_file" 2>&1; then
        echo "[解压中] $lang_name ($lang) ..."
        unzip -q "$zip_file" -d "$BASE_DIR"
        mv "$BASE_DIR/$model_name" "$target_dir"
        rm -f "$zip_file"
        echo "[完成]   $lang_name ($lang) -> $target_dir"
        SUCCESS_COUNT=$((SUCCESS_COUNT + 1))
    else
        echo "[失败]   $lang_name ($lang) 下载失败"
        rm -f "$zip_file"
        FAIL_COUNT=$((FAIL_COUNT + 1))
    fi
done

echo ""
echo "========================================"
echo "  下载完成: 成功 $SUCCESS_COUNT, 失败 $FAIL_COUNT"
echo "========================================"
echo "已安装的模型:"
ls -d "$BASE_DIR"/model-* 2>/dev/null | while read dir; do
    lang=$(basename "$dir" | sed 's/model-//')
    lang_name=$(get_language_name "$lang")
    echo "  - $lang_name ($lang): $dir"
done
echo ""
