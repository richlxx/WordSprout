# 单词小芽 WordSprout

面向小学生的离线英语单词学习 Android 应用。每天学少量新词、按间隔重复复习，配合内置发音、手写检查，帮助孩子把单词记得更牢。

## 截图

| 今日任务 | 闪卡学习 |
| :---: | :---: |
| <img src="docs/screenshots/home.png" width="440" alt="今日任务"> | <img src="docs/screenshots/study.png" width="440" alt="闪卡学习"> |
| **对话朗读** | **逐词点读 + 10 遍跟读** |
| <img src="docs/screenshots/dialogue.png" width="440" alt="对话朗读"> | <img src="docs/screenshots/dialogue-practice.png" width="440" alt="逐词点读与朗读计划"> |
| **词库** | **手写检查** |
| <img src="docs/screenshots/library.png" width="440" alt="词库"> | <img src="docs/screenshots/handwriting.png" width="440" alt="手写检查"> |

## 功能

- **闪卡看图记义**：正面显示表情/首字母与单词，点击翻面看中文释义，自动朗读。
- **间隔重复**：Leitner 5 级盒模型，按 1/2/4/7/15/30 天安排复习；每日新词数量可选 5–15 个，记录连续打卡。
- **完整词表**：外研版（三年级起点）3–6 年级共 8 册、982 个词条，含短语。
- **每课对话**：8 册 × 10 个 Module，每课一段 4 句左右的中英对照小对话（Sam、Amy、Lingling、Daming、Ms Smart 等角色，配角色头像）；以聊天气泡呈现，每句可点读，句中每个单词可点击高亮并单独发音。
- **对话朗读计划**：每句跟读 10 遍，圆点进度持久化，可中断续读；可在对话气泡间切换句子，模块完成后标记 ✓。
- **内置离线发音**：词、对话中的词与整句共 1356 条英式发音随包分发，不依赖系统 TTS；语速可在 50%–120% 间调整。个别缺失音频时自动回退系统 TTS。
- **手写检查**：看中文在画板上写单词，本地做逐字母模板比对，给出对/错与首字母提示；可撤销、清空、看答案。完全离线，不需要联网或通用 OCR。
- **完全离线**：无 `INTERNET` 权限、无广告，学习进度保存在本机 `SharedPreferences`。
- **平板适配**：宽屏侧边导航 + 双栏布局，横竖屏均可用。

## 技术栈

- Kotlin 2.2.20，Jetpack Compose（BOM 2025.06.01），Material 3
- Navigation Compose、Lifecycle ViewModel Compose
- AGP 8.13.0 / Gradle 8.13 / JDK 17+，minSdk 26，targetSdk 36
- 手写识别：栅格化 + 连通域聚类 + 字体骨架覆盖率匹配（无第三方模型）
- 音频播放：`MediaPlayer` 直接读取 assets 中未压缩 MP3

## 构建

需要 JDK 17–23（推荐 21，Gradle 8.13 不支持 JDK 24+）与 Android SDK 36（Build-Tools 36.0.0）。`settings.gradle.kts` 已配置阿里云/腾讯 Maven 镜像，便于国内网络环境。

```bash
./gradlew assembleRelease
```

产物在 `app/build/outputs/apk/release/app-release.apk`。已构建版本见 [Releases](https://github.com/richlxx/WordSprout/releases)。

## 发音与字体

- 发音由 `edge-tts`（`en-GB-LibbyNeural`）预生成，共 1356 条（词表、对话中的词与整句），存放在 `app/src/main/assets/audio/`，文件名为文本规范化后的 MD5。
- 对话数据在 `app/src/main/assets/sentences.json`，按 `book id + Module N` 与词表模块对应，每句含说话人、英文与中文。
- 重新生成发音见 `tools/synthesize_audio.py`（同时读取 `words.json` 与 `sentences.json`，已存在文件自动跳过，依赖与用法写在脚本头部）。
- 显示字体为 [Patrick Hand](https://github.com/google/fonts/tree/main/ofl/patrickhand)（SIL OFL），许可证随包附于 `app/src/main/assets/licenses/patrick_hand_OFL.txt`。

## 项目结构

```
app/src/main/java/com/wordsprout/app/
├── data/          词表与对话加载、进度存储
├── audio/         内置发音播放（系统 TTS 兜底）
├── handwriting/   离线字迹比对
├── ui/            Compose 页面与主题
├── viewmodel/     学习计划、记录与打卡
└── MainActivity.kt
```

## 说明

- 对话是配合各模块词汇编写的示范对话，并非教材原文；词表整理自外研版教材，仅用于学习交流，公开分发或商用前请自行确认版权边界。
- 手写检查是“判断写的是不是这个单词”的模板比对，并非通用 OCR；字母分开书写、印刷体时效果最好，连笔潦草会降低准确率。
- 预生成发音由 Microsoft Edge TTS 合成。
