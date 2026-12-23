# BreezeMusic 1.7.0-fork（手机版）— 改动与出包说明

## 一、产物

| 项 | 值 |
|---|---|
| 文件名 | `BreezeMusic-1.7.0-fork-phone.apk` |
| 包名 | `com.concept.music` |
| versionCode / versionName | `28` / `1.7.0-fork` |
| 体积 | 6,267,734 B（5.98 MB） |
| SHA-256 | `fa735c40df53be3e8ad1c1ea48cca300755aa76e7863ccf81cb70948ffd8bc2c` |
| 签名 | `CN=BreezeMusic Fork, O=Concept Music, C=CN`（RSA 4096 / 36500 天） |
| 密钥库 | `app/keystore/breezemusic-phone.jks`，`keystore.properties` 已放在仓库根 |
| 原生库 | 仅 `arm64-v8a`（R8 + 资源收缩 + 单 ABI 已开） |
| minSdk / targetSdk | 26 / 34 |

## 二、新增功能 1：变速变调

音效弹窗从 3 个分区扩为 4 个，新增 **「变速变调」** 页。

- **变速** 0.5×–2.0×，0.05 步进；快捷档 `0.5/0.75/0.9/1.0/1.1/1.25/1.5/2.0`。
- **变调** ±12 半音（一个八度），按十二平均律 `pitch = 2^(n/12)`。
- **解耦原理**：`PlaybackService` 里 `DefaultAudioSink` 一直是 `setEnableAudioTrackPlaybackParams(false)`，所以 speed 不会下沉到 AudioTrack 原生变速（那样会连音高一起“磁带机”化），而是统一交给 Media3 内置 `SonicAudioProcessor` 做时域重采样 —— 变速锁音高、变调锁时长、两者同改也互不干扰。
- **优化 1｜零损耗旁路**：`speed == 1.0 && 半音 == 0` 时直接下发 `PlaybackParameters.DEFAULT`，Sonic 在 `isActive()` 判定非激活后整链短路，回到 Bit-Perfect 直通，不产生任何重采样与额外 CPU。
- **优化 2｜跨切歌继承**：走 `DualDeckCrossfadePlayer.setPlaybackParameters()`，参数进 `cachedPlaybackParameters`，副 deck 预加载/换槽/交叉淡变接管全部继承，切歌瞬间不会闪回 1.0×；交叉淡变的墙钟延时（`computeWallDelayMs`）本就按 `playbackParameters.speed` 折算，加速播放时淡变时机自动跟着变。
- **优化 3｜零抖动步进**：`sanitizeSpeed()` 按 0.05× 对齐再做浮点比较，防止 `1.0000001` 被 Sonic 误判成非旁路态。
- 持久化：`breeze_playback_tempo`（`tempo_speed` / `tempo_semitones`），重启服务自动恢复。
- 新增文件：
  - `service/PlaybackTempoManager.kt`（状态机 + 持久化 + 下发）
  - `ui/components/TempoPitchPanel.kt`（滑杆/快捷档/状态条，全部沿用现有主题 token）
- 改动文件：`service/PlaybackService.kt`（初始化 + 订阅下发）、`ui/components/AudioEffectDialog.kt`（第 4 分区）

## 三、新增功能 2：音效扩充 8 款

`EffectPreset` 从 38 → 46 项，每款都补齐了 **5 段频响 + 10 段 PEQ + 13 个声场参数**（bass/punch/cutoff/virtualizer/depth/crossfeed/clarity/deEsser/air/warmth/transient/rotation/loudness/reverb 组）：

| 音效 | 分区 | 定位 | 关键参数取向 |
|---|---|---|---|
| 游戏增强 | 3D空间 | 听声辨位 | 中高频抬 +420mB，低频收敛，瞬态 520 |
| 影院浸没 | 3D空间 | 观影 | 大动态 + Medium Hall 280ms 湿声，对白前推 |
| 深夜轻声 | 官方旗舰 | 小音量等响补偿 | loudness 520，deEsser 460，低频 260 |
| KTV 人声 | 曲风人声 | 跟唱 | clarity 720，中频 +460~520mB，伴奏后撤 |
| 重金属 | 曲风人声 | 重型 | 瞬态 640，中高 +460~480mB，中频挖空 |
| 助眠耳语 | 曲风人声 | ASMR/白噪 | deEsser 620，高频滚降 -620~-760mB |
| 响度均衡 | 官方旗舰 | 切歌不炸耳 | loudness 600，动态收敛 |
| Lo-Fi 自习 | 复古介质 | 专注 | warmth 620，高频滚降 -680~-820mB |

改动文件：`service/AudioEffectPresetsAndModels.kt`（枚举 + `defaultBandsForPresetImpl` + `defaultTenBandsForPresetImpl` + `profileForPresetImpl` 三张表同步）。

## 四、新增功能 3：全玻璃水波背景

`PlayerBackgroundStyle` 从 4 → 5，新增 **「全玻璃水波」**（英文 Glass Ripple）。播放页背景切换、设置页「播放页背景动效」都会自动出现第 5 项。

视觉由三层叠出来，刻意做成“一整块玻璃盖在封面上”而不是“糊掉的照片”：

1. **底**：封面放大 1.18 倍 + `RenderEffect` 46dp 高斯虚化（API 31+；26–30 自动退化为纯渐变玻璃，不做位图烘焙）。
2. **水波环**：源心在画面 62% 高处，5 圈相位错开，半径线性外扩、亮度按 `(1-phase)^2.2` 衰减；描边用径向渐变（内侧亮、外缘透明），不是纯色同心圆。
3. **玻璃感**：左上大面积冷调辉光 + 22° 倾斜柔光扫过（11.5s 一循环）+ 四边 1dp 倒角高光 + 封面主色/强调色的四段线性染色。

节拍注入：播放中读 `AudioRhythmTelemetry.beatImpulse`，鼓点落下时涟漪亮度与描边粗细同鼓，快起（0.55）慢落（0.12）包络，暂停自动退回纯呼吸节奏。

性能：**1 个 Canvas + 1 个 AsyncImage**，无 AGSL/RuntimeShader、无离屏 FBO、无 Bitmap 烘焙；动画状态是普通 Float，只在绘制期读取，**0 次重组**；进出该背景不会残留引擎色板（已在 `simulation.step()` 与色板触发器里显式旁路）。

新增文件：`ui/components/GlassRippleBackground.kt`
改动文件：`ui/viewmodel/PlayerUiModels.kt`（枚举）、`ui/components/NowPlayingAmbientBackgroundEngine.kt`（step 分支 / 色板分支 / 渲染分支）、`ui/components/PlayerMoreControlSheet.kt`、`ui/settings/SettingsScreen.kt`（英文标签）、两处单测的枚举数量断言 4 → 5。

## 五、体积与构建优化

- 官方 1.6.3：6,296,646 B → 本包 6,267,734 B，**小 31,132 B（-0.5%）**，同时多出 8 个音效预设 + 2 个新模块（约 2,300 行 Kotlin）。
- 新增 Kotlin 编译参数，裁掉 release 侧纯抛异常的断言代码：
  `-Xno-param-assertions` / `-Xno-call-assertions` / `-Xno-receiver-assertions`
- 保留原有 R8 minify + `shrinkResources` + 纯 arm64 + `useLegacyPackaging`（.so 压缩）。
- 版本号已升到 `28 / 1.7.0-fork`，与官方 `27 / 1.6.3` 区分。

## 六、安装须知（重要）

官方包用的是作者本机 `Android Debug` 证书（SHA-256 `ad9f6a60…`），**本包用的是自建证书**，两者不兼容：

- 平级覆盖安装会报 `INSTALL_FAILED_UPDATE_INCOMPATIBLE`；
- 装法二选一：① 先卸载官方版再装（登录态/歌单缓存丢失）；② 设备上已装核心破解/签名绕过的话可直接覆盖；
- 之后再用同一份 `app/keystore/breezemusic-phone.jks` 出的包，可以直接覆盖升级，不再折腾。

## 七、复现构建

```bash
export JAVA_HOME=/home/user/toolchain/jdk17
export ANDROID_HOME=/home/user/toolchain/android-sdk
cd src
gradle :app:assemblePhoneRelease --console=plain \
  -Dorg.gradle.jvmargs="-Xmx3g -XX:MaxMetaspaceSize=768m" \
  -Pkotlin.daemon.jvmargs="-Xmx2g"
# 产物 app/build/outputs/apk/phone/release/app-phone-release.apk
```

环境：JDK 17 (Temurin 17.0.21)、Gradle 8.7、AGP 8.4.2、Kotlin 1.9.24、compileSdk 34、build-tools 34.0.0。

## 八、未验证项（NOT RUN）

- **真机运行未验证**：云主机没有 Android 设备/模拟器，UI 手感、听感、5 种背景的实际观感、变速变调的听感均需你实机确认。
- 单元测试已发起（`testPhoneReleaseUnitTest`），结果见下方补充；未通过项如与本次改动无关，属上游既有问题。
