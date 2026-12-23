# FORK_NOTES · v1.7.0-fork 改动清单

基线：上游 `reneryi7/BreezeMusic-Android` v1.6.3（commit `88b383e`，GPL-3.0）。
本分支 versionCode `28` / versionName `1.7.0-fork`，仅 `phone` flavor 出包（tablet / car 未构建）。

## 一、变速变调

| 文件 | 类型 | 说明 |
|---|---|---|
| `app/src/main/java/com/concept/music/service/PlaybackTempoManager.kt` | 新增 | 单例 + StateFlow，`speed` 0.5–2.0（步进 0.05，落盘前按 0.05 对齐做浮点消毒）、`semitones` −12…+12、`pitchRatioOf` = 2^(n/12)；持久化 `breeze_playback_tempo` / `tempo_speed` / `tempo_semitones` |
| `app/src/main/java/com/concept/music/ui/components/TempoPitchPanel.kt` | 新增 | 音效弹窗第 4 分区：状态条（Sonic 旁路 / 处理中）+ 变速滑杆与 8 快捷档 + 变调滑杆与 9 快捷档 + 重置 + 3 条说明 |
| `service/PlaybackService.kt` | 改 | 构建 `DualDeckCrossfadePlayer` 后立即恢复并下发档位，持续订阅用户调整，只作用于活动 deck |
| `ui/components/AudioEffectDialog.kt` | 改 | Tab 栏新增「变速变调」，内容分发接 `TempoPitchPanel`，标签 fontSize 13→12sp |

**关键机制**：`PlaybackService.buildAudioSink` 保持 `setEnableAudioTrackPlaybackParams(false)`，速度与音高交给 Media3 内置 `SonicAudioProcessor`（变速不变调、变调不变速）。`speed == 1.0 && 半音 == 0` 时下发 `PlaybackParameters.DEFAULT` → Sonic 判定非激活、整链短路 → 输出回到原生直通、零额外 CPU。参数写入 `DualDeckCrossfadePlayer.cachedPlaybackParameters`，副 deck 换槽与交叉淡变自动继承，切歌不闪回 1.0×。

## 二、音效预设 38 → 46

`service/AudioEffectPresetsAndModels.kt`：`EffectPreset` 新增 8 项，`modeId` 3101–3108，同时补齐 `defaultBandsForPresetImpl`（5 段频响）、`defaultTenBandsForPresetImpl`（10 段 PEQ）、`profileForPresetImpl`（13 项声场 + reverb 组）三张表。

| 枚举 | 名称 | modeId | 分区 |
|---|---|---|---|
| `VIPER_GAMING` | 游戏增强 | 3101 | 3D空间 |
| `VIPER_MOVIE` | 影院浸没 | 3102 | 3D空间 |
| `VIPER_NIGHT` | 深夜轻声 | 3103 | 官方旗舰 |
| `VIPER_KTV` | KTV 人声 | 3104 | 官方旗舰 |
| `VIPER_METAL` | 重金属 | 3105 | 曲风人声 |
| `VIPER_ASMR` | 助眠耳语 | 3106 | 曲风人声 |
| `VIPER_LOUDNESS` | 响度均衡 | 3107 | 复古介质 |
| `VIPER_LOFI_CHILL` | Lo-Fi 自习 | 3108 | 复古介质 |

## 三、第五款播放背景「全玻璃水波」

| 文件 | 类型 | 说明 |
|---|---|---|
| `ui/components/GlassRippleBackground.kt` | 新增 | 封面 1.18× + `Modifier.blur(46.dp)`（API 31+，26–30 退化纯渐变）+ 四段线性玻璃染色 + 左上径向冷光 + 暗幕 + 5 圈相位错开水波环 + 源心玻璃水滴高光 + 22° 倾斜柔光扫光（11.5s）+ 四边 1dp 倒角 |
| `ui/viewmodel/PlayerUiModels.kt` | 改 | `PlayerBackgroundStyle` 4 → 5，新增 `GLASS_RIPPLE("全玻璃水波", "磨砂玻璃涟漪扩散")` |
| `ui/components/NowPlayingAmbientBackgroundEngine.kt` | 改 | `simulation.step()` 的 `when(style)`、双槽色板触发 `when`、`when (activeStyle)` 渲染分支三处接入 |
| `ui/components/PlayerMoreControlSheet.kt`、`ui/settings/SettingsScreen.kt` | 改 | 英文标签兜底与背景选择列表补第 5 项 |

动画走 `withFrameNanos` + 普通 `Float` 状态，绘制期读取 → 0 次重组；水波亮度 `(1-phase)^2.2`，`AudioRhythmTelemetry` 节拍包络注入鼓动。

## 四、版本与日志

- `app/build.gradle.kts`：`versionCode 28` / `versionName "1.7.0-fork"`；`kotlinOptions.freeCompilerArgs` 增加 `-Xno-param-assertions`、`-Xno-call-assertions`、`-Xno-receiver-assertions`
- `ui/settings/ChangelogHistoryData.kt`：应用内「更新日志」新增 `v1.7.0-fork` 条目（共 27 个版本，从新到旧）
- 测试：`PlayerBackgroundStyle.entries.size` 4→5；`PROJECT_CHANGELOG_HISTORY` 26→27 与版本列表前置；`extractVersionFromGradleText` 期望值 → `1.7.0-fork`

## 五、构建与签名

```bash
# 依赖：JDK 17、Android SDK platform-34、build-tools 34.0.0、Gradle 8.7
export JAVA_HOME=/path/to/jdk17
export ANDROID_HOME=/path/to/android-sdk
./build-release.sh          # 自动生成 keystore（首次）、出包、验签、打哈希
```

内存参数必须显式给（`-Xmx3g` + kotlin daemon `-Xmx2g`），否则 Gradle daemon 会被 OOM 杀掉。
实测：全量 20m21s / 6m41s（增量）、单测 477 项全通过（2 skipped）。

签名：`keystore.properties` 与 `*.jks` 已 gitignore，随包 APK 用 `CN=BreezeMusic Fork, O=Concept Music, C=CN`（RSA 4096 / 36500 天）签发，SHA-256 `606b753ad40bfcc302733736494dd4b1e2aa9e10decec2c4a535052089d7a545`。
与官方 `Android Debug` 证书不兼容，平级覆盖安装需先卸载官方版。

## 六、未验证项（NOT RUN）

- 变速变调听感、Sonic 旁路时是否真的一路直通（代码路径已确认）
- 8 款新音效的声压/频响匹配、5 种背景观感与滑动帧率
- API 26–30 机型磨砂虚化的退化表现
- tablet / car 两个 flavor 未构建

## 七、许可

上游 GPL-3.0，本分支按同许可分发；`LICENSE` 保持原文件未改。
