package io.github.zennmn.fluentplayer.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.zennmn.fluentplayer.core.dsp.ViperAnalogXMode
import io.github.zennmn.fluentplayer.core.dsp.ViperBassMode
import io.github.zennmn.fluentplayer.core.dsp.ViperClarityMode
import io.github.zennmn.fluentplayer.core.dsp.ViperCureLevel
import io.github.zennmn.fluentplayer.core.dsp.ViperDspConfig
import io.github.zennmn.fluentplayer.core.dsp.ViperDspPreset
import io.github.zennmn.fluentplayer.core.dsp.ViperEqBandCount
import io.github.zennmn.fluentplayer.core.dsp.ViperPresets
import io.github.zennmn.fluentplayer.core.dsp.resampleEqBands
import io.github.zennmn.fluentplayer.core.dsp.viperEqLabelsFor
import io.github.zennmn.fluentplayer.ui.components.FluentAccentButton
import io.github.zennmn.fluentplayer.ui.components.FluentBadge
import io.github.zennmn.fluentplayer.ui.components.FluentBottomSheet
import io.github.zennmn.fluentplayer.ui.components.FluentCard
import io.github.zennmn.fluentplayer.ui.components.FluentDivider
import io.github.zennmn.fluentplayer.ui.components.FluentIcon
import io.github.zennmn.fluentplayer.ui.components.FluentPivotTabs
import io.github.zennmn.fluentplayer.ui.components.FluentSlider
import io.github.zennmn.fluentplayer.ui.components.FluentStandardButton
import io.github.zennmn.fluentplayer.ui.components.FluentSubtleIconButton
import io.github.zennmn.fluentplayer.ui.components.FluentText
import io.github.zennmn.fluentplayer.ui.components.FluentToggleSwitch
import io.github.zennmn.fluentplayer.ui.components.LocalMotionCurvePreset
import io.github.zennmn.fluentplayer.ui.components.profile
import io.github.zennmn.fluentplayer.ui.theme.FluentIcons
import io.github.zennmn.fluentplayer.ui.theme.FluentTheme
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

enum class ViperEqLayoutOrientation(val label: String) {
    VERTICAL("竖条图"),
    HORIZONTAL("横条图"),
}

/**
 * Fluent 2 styled ViPER4Android DSP console aligned with `likelikeslike/ViPER4Android` / `ViPERDSP` v2.
 */
@Composable
fun ViperDspContent(
    config: ViperDspConfig,
    onUpdateConfig: ((ViperDspConfig) -> ViperDspConfig) -> Unit,
    onApplyPreset: (ViperDspPreset) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FluentTheme.colors
    val motionProfile = LocalMotionCurvePreset.current.profile()
    val activeCount = config.activeModuleCount()
    val eqLabels = viperEqLabelsFor(config.eqBandCount.count)
    var showEqDrawer by remember { mutableStateOf(false) }
    var eqOrientation by remember { mutableStateOf(ViperEqLayoutOrientation.VERTICAL) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Master power + status + presets
        FluentCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FluentText(
                                text = "ViPER4Android 总开关",
                                style = FluentTheme.typography.bodyStrong,
                                color = colors.textPrimary,
                            )
                            FluentBadge(
                                text = if (config.masterEnabled) "已启用 · $activeCount 项" else "直通",
                                containerColor = if (config.masterEnabled) colors.accentContainer else colors.controlFill,
                                contentColor = if (config.masterEnabled) colors.accent else colors.textSecondary,
                            )
                        }
                        FluentText(
                            text = "ViPERDSP v2 (likelikeslike/ViPER4Android) · Float32 实时管线",
                            style = FluentTheme.typography.caption,
                            color = colors.textSecondary,
                        )
                    }
                    FluentToggleSwitch(
                        checked = config.masterEnabled,
                        onCheckedChange = { enabled -> onUpdateConfig { it.copy(masterEnabled = enabled) } },
                    )
                }
                FluentDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FluentText(
                            text = "调音预设",
                            style = FluentTheme.typography.bodyStrong,
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        FluentStandardButton(
                            onClick = onReset,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            FluentText(
                                text = "重置平坦",
                                style = FluentTheme.typography.badge,
                                color = colors.textPrimary,
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ViperPresets.forEach { preset ->
                            val selected = config.presetName == preset.name
                            val shape = RoundedCornerShape(FluentTheme.shapes.controlRadius)
                            Box(
                                modifier = Modifier
                                    .clip(shape)
                                    .background(if (selected) colors.accentContainer else colors.controlFill)
                                    .border(
                                        width = 1.dp,
                                        color = if (selected) colors.accent else colors.controlStroke,
                                        shape = shape,
                                    )
                                    .clickable { onApplyPreset(preset) }
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                FluentText(
                                    text = preset.name,
                                    style = if (selected) FluentTheme.typography.bodyStrong else FluentTheme.typography.caption,
                                    color = if (selected) colors.accent else colors.textPrimary,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Dynamic 10 / 15 / 25 / 31-band ISO IIR Equalizer
        FluentCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                ViperModuleHeader(
                    title = "${config.eqBandCount.count} 段均衡器 (ISO IIR EQ)",
                    subtitle = "支持 10 / 15 / 25 / 31 段无缝插值切换，±12 dB",
                    checked = config.eqEnabled,
                    onCheckedChange = { on -> onUpdateConfig { it.copy(eqEnabled = on) } },
                )
                AnimatedVisibility(
                    visible = config.eqEnabled,
                    enter = expandVertically(tween(motionProfile.enterDurationMs, easing = motionProfile.enterSpatial)) +
                        fadeIn(tween(motionProfile.enterDurationMs, easing = motionProfile.enterOpacity)),
                    exit = shrinkVertically(tween(motionProfile.exitDurationMs, easing = motionProfile.exit)) +
                        fadeOut(tween(motionProfile.exitDurationMs, easing = motionProfile.exit)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val bandCounts = ViperEqBandCount.entries
                        FluentPivotTabs(
                            tabs = bandCounts.map { it.label },
                            selectedIndex = bandCounts.indexOf(config.eqBandCount).coerceAtLeast(0),
                            onSelect = { idx ->
                                val target = bandCounts[idx]
                                onUpdateConfig { cfg ->
                                    cfg.copy(
                                        eqBandCount = target,
                                        eqBandsDb = resampleEqBands(cfg.eqBandsDb, target.count),
                                        presetName = "自定义",
                                    )
                                }
                            },
                        )
                        // Compact global horizontal curve overview (tap to expand drawer)
                        ViperEqGlobalCurveCard(
                            bandsDb = config.eqBandsDb,
                            labels = eqLabels,
                            onClick = { showEqDrawer = true },
                        )
                        val minDb = config.eqBandsDb.minOrNull() ?: 0f
                        val maxDb = config.eqBandsDb.maxOrNull() ?: 0f
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                FluentText(
                                    text = "当前预设：${config.presetName}",
                                    style = FluentTheme.typography.caption,
                                    color = colors.textPrimary,
                                )
                                FluentText(
                                    text = "增益 ${formatEqSignedShort(minDb)} ~ ${formatEqSignedShort(maxDb)} dB",
                                    style = FluentTheme.typography.badge,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                )
                            }
                            FluentAccentButton(
                                onClick = { showEqDrawer = true },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                            ) {
                                FluentText(
                                    text = "展开均衡器调节",
                                    style = FluentTheme.typography.caption,
                                    color = colors.onAccent,
                                )
                            }
                        }
                    }
                }
            }
        }

        // ViPER Bass (incl. Bass Mono)
        FluentCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                ViperModuleHeader(
                    title = "ViPER 低音增强 (Bass)",
                    subtitle = "自然 / 纯低音+ / 超重低音 / 单声道低音（相位收紧）",
                    checked = config.bassEnabled,
                    onCheckedChange = { on -> onUpdateConfig { it.copy(bassEnabled = on, presetName = "自定义") } },
                )
                AnimatedVisibility(visible = config.bassEnabled) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val modes = ViperBassMode.entries
                        FluentPivotTabs(
                            tabs = modes.map { it.label },
                            selectedIndex = modes.indexOf(config.bassMode).coerceAtLeast(0),
                            onSelect = { i -> onUpdateConfig { it.copy(bassMode = modes[i], presetName = "自定义") } },
                        )
                        ViperSliderRow(
                            label = "低音截止频率",
                            valueText = "${config.bassFreqHz} Hz",
                            value = config.bassFreqHz.toFloat(),
                            range = 40f..120f,
                            onChange = { v -> onUpdateConfig { it.copy(bassFreqHz = v.toInt(), presetName = "自定义") } },
                        )
                        ViperSliderRow(
                            label = "低音增益",
                            valueText = formatDb(config.bassGainDb),
                            value = config.bassGainDb,
                            range = 0f..18f,
                            onChange = { v -> onUpdateConfig { it.copy(bassGainDb = v, presetName = "自定义") } },
                        )
                    }
                }
            }
        }

        // ViPER Clarity & Spectrum Extension (VSE)
        FluentCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                ViperModuleHeader(
                    title = "ViPER 清晰度 (Clarity)",
                    subtitle = "自然 / 臭氧+ / XHiFi 高频解析与通透感",
                    checked = config.clarityEnabled,
                    onCheckedChange = { on -> onUpdateConfig { it.copy(clarityEnabled = on, presetName = "自定义") } },
                )
                AnimatedVisibility(visible = config.clarityEnabled) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val modes = ViperClarityMode.entries
                        FluentPivotTabs(
                            tabs = modes.map { it.label },
                            selectedIndex = modes.indexOf(config.clarityMode).coerceAtLeast(0),
                            onSelect = { i -> onUpdateConfig { it.copy(clarityMode = modes[i], presetName = "自定义") } },
                        )
                        ViperSliderRow(
                            label = "清晰度增强",
                            valueText = formatDb(config.clarityGainDb),
                            value = config.clarityGainDb,
                            range = 0f..14f,
                            onChange = { v -> onUpdateConfig { it.copy(clarityGainDb = v, presetName = "自定义") } },
                        )
                    }
                }
                FluentDivider()
                ViperModuleHeader(
                    title = "频谱扩展 (VSE)",
                    subtitle = "补充有损音源丢失的高频泛音与空气感",
                    checked = config.vseEnabled,
                    onCheckedChange = { on -> onUpdateConfig { it.copy(vseEnabled = on, presetName = "自定义") } },
                )
                AnimatedVisibility(visible = config.vseEnabled) {
                    Box(modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp)) {
                        ViperSliderRow(
                            label = "扩展强度",
                            valueText = "${(config.vseStrength * 100).toInt()}%",
                            value = config.vseStrength,
                            range = 0f..1f,
                            onChange = { v -> onUpdateConfig { it.copy(vseStrength = v, presetName = "自定义") } },
                        )
                    }
                }
            }
        }

        // 3-Band Stereo Imager + Field Surround + Differential Surround
        FluentCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                ViperModuleHeader(
                    title = "三段立体声成像 (Stereo Imager)",
                    subtitle = "独立调控低/中/高频段声场宽度（250 Hz / 3.2 kHz 分频）",
                    checked = config.stereoImagerEnabled,
                    onCheckedChange = { on -> onUpdateConfig { it.copy(stereoImagerEnabled = on, presetName = "自定义") } },
                )
                AnimatedVisibility(visible = config.stereoImagerEnabled) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ViperSliderRow(
                            label = "低频宽度 (<250 Hz)",
                            valueText = "${(config.stereoLowWidth * 200).toInt()}%",
                            value = config.stereoLowWidth,
                            range = 0f..1f,
                            onChange = { v -> onUpdateConfig { it.copy(stereoLowWidth = v, presetName = "自定义") } },
                        )
                        ViperSliderRow(
                            label = "中频宽度 (250–3.2k)",
                            valueText = "${(config.stereoMidWidth * 200).toInt()}%",
                            value = config.stereoMidWidth,
                            range = 0f..1f,
                            onChange = { v -> onUpdateConfig { it.copy(stereoMidWidth = v, presetName = "自定义") } },
                        )
                        ViperSliderRow(
                            label = "高频宽度 (>3.2 kHz)",
                            valueText = "${(config.stereoHighWidth * 200).toInt()}%",
                            value = config.stereoHighWidth,
                            range = 0f..1f,
                            onChange = { v -> onUpdateConfig { it.copy(stereoHighWidth = v, presetName = "自定义") } },
                        )
                    }
                }
                FluentDivider()
                ViperModuleHeader(
                    title = "声场环绕 (Field Surround)",
                    subtitle = "全局 M/S 立体声扩展与人声结像（未启用三段成像时生效）",
                    checked = config.surroundEnabled,
                    onCheckedChange = { on -> onUpdateConfig { it.copy(surroundEnabled = on, presetName = "自定义") } },
                )
                AnimatedVisibility(visible = config.surroundEnabled) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ViperSliderRow(
                            label = "声场宽度",
                            valueText = "${(config.fieldStrength * 100).toInt()}%",
                            value = config.fieldStrength,
                            range = 0f..1f,
                            onChange = { v -> onUpdateConfig { it.copy(fieldStrength = v, presetName = "自定义") } },
                        )
                        ViperSliderRow(
                            label = "中置人声",
                            valueText = "${(config.midImage * 100).toInt()}%",
                            value = config.midImage,
                            range = 0f..1f,
                            onChange = { v -> onUpdateConfig { it.copy(midImage = v, presetName = "自定义") } },
                        )
                    }
                }
                FluentDivider()
                ViperModuleHeader(
                    title = "差分环绕 (Differential Surround)",
                    subtitle = "Haas 微延迟打造耳机纵深感",
                    checked = config.diffSurroundEnabled,
                    onCheckedChange = { on -> onUpdateConfig { it.copy(diffSurroundEnabled = on, presetName = "自定义") } },
                )
                AnimatedVisibility(visible = config.diffSurroundEnabled) {
                    Box(modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp)) {
                        ViperSliderRow(
                            label = "延迟时间",
                            valueText = String.format(Locale.US, "%.1f ms", config.diffDelayMs),
                            value = config.diffDelayMs,
                            range = 1f..20f,
                            onChange = { v -> onUpdateConfig { it.copy(diffDelayMs = v, presetName = "自定义") } },
                        )
                    }
                }
            }
        }

        // QuadricTube, AnalogX & Reverb
        FluentCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                ViperModuleHeader(
                    title = "QuadricTube 电子管",
                    subtitle = "ViPERDSP v2 非对称二次谐波胆味饱和 + 直流隔断",
                    checked = config.tubeEnabled,
                    onCheckedChange = { on -> onUpdateConfig { it.copy(tubeEnabled = on, presetName = "自定义") } },
                )
                AnimatedVisibility(visible = config.tubeEnabled) {
                    Box(modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 10.dp)) {
                        ViperSliderRow(
                            label = "电子管暖度",
                            valueText = "${(config.tubeWarmth * 100).toInt()}%",
                            value = config.tubeWarmth,
                            range = 0f..1f,
                            onChange = { v -> onUpdateConfig { it.copy(tubeWarmth = v, presetName = "自定义") } },
                        )
                    }
                }
                FluentDivider()
                ViperModuleHeader(
                    title = "AnalogX 模拟音染",
                    subtitle = "甲类功放谐波模拟，柔化数码毛刺感",
                    checked = config.analogXEnabled,
                    onCheckedChange = { on -> onUpdateConfig { it.copy(analogXEnabled = on, presetName = "自定义") } },
                )
                AnimatedVisibility(visible = config.analogXEnabled) {
                    Box(modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 10.dp)) {
                        val modes = ViperAnalogXMode.entries
                        FluentPivotTabs(
                            tabs = modes.map { it.label },
                            selectedIndex = modes.indexOf(config.analogXMode).coerceAtLeast(0),
                            onSelect = { i -> onUpdateConfig { it.copy(analogXMode = modes[i], presetName = "自定义") } },
                        )
                    }
                }
                FluentDivider()
                ViperModuleHeader(
                    title = "混响空间 (Reverberation)",
                    subtitle = "立体声 Schroeder 梳状/全通厅堂混响",
                    checked = config.reverbEnabled,
                    onCheckedChange = { on -> onUpdateConfig { it.copy(reverbEnabled = on, presetName = "自定义") } },
                )
                AnimatedVisibility(visible = config.reverbEnabled) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ViperSliderRow(
                            label = "房间大小",
                            valueText = "${(config.reverbRoomSize * 100).toInt()}%",
                            value = config.reverbRoomSize,
                            range = 0f..1f,
                            onChange = { v -> onUpdateConfig { it.copy(reverbRoomSize = v, presetName = "自定义") } },
                        )
                        ViperSliderRow(
                            label = "高频阻尼",
                            valueText = "${(config.reverbDamping * 100).toInt()}%",
                            value = config.reverbDamping,
                            range = 0f..1f,
                            onChange = { v -> onUpdateConfig { it.copy(reverbDamping = v, presetName = "自定义") } },
                        )
                        ViperSliderRow(
                            label = "干湿比",
                            valueText = "${(config.reverbWet * 100).toInt()}%",
                            value = config.reverbWet,
                            range = 0f..0.8f,
                            onChange = { v -> onUpdateConfig { it.copy(reverbWet = v, presetName = "自定义") } },
                        )
                    }
                }
            }
        }

        // FET Compressor, LUFS AGC, Cure Tech+, Limiter & Master Output
        FluentCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                ViperModuleHeader(
                    title = "FET 压缩器 (Compressor)",
                    subtitle = "阈值 / 压缩比 / 启释包络与自动补偿增益",
                    checked = config.fetCompEnabled,
                    onCheckedChange = { on -> onUpdateConfig { it.copy(fetCompEnabled = on, presetName = "自定义") } },
                )
                AnimatedVisibility(visible = config.fetCompEnabled) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ViperSliderRow(
                            label = "门限 Threshold",
                            valueText = formatDb(config.fetThresholdDb),
                            value = config.fetThresholdDb,
                            range = -36f..-1f,
                            onChange = { v -> onUpdateConfig { it.copy(fetThresholdDb = v, presetName = "自定义") } },
                        )
                        ViperSliderRow(
                            label = "压缩比 Ratio",
                            valueText = String.format(Locale.US, "%.1f : 1", config.fetRatio),
                            value = config.fetRatio,
                            range = 1.5f..20f,
                            onChange = { v -> onUpdateConfig { it.copy(fetRatio = v, presetName = "自定义") } },
                        )
                        ViperSliderRow(
                            label = "启动 Attack",
                            valueText = "${config.fetAttackMs.toInt()} ms",
                            value = config.fetAttackMs,
                            range = 1f..60f,
                            onChange = { v -> onUpdateConfig { it.copy(fetAttackMs = v, presetName = "自定义") } },
                        )
                        ViperSliderRow(
                            label = "释放 Release",
                            valueText = "${config.fetReleaseMs.toInt()} ms",
                            value = config.fetReleaseMs,
                            range = 20f..500f,
                            onChange = { v -> onUpdateConfig { it.copy(fetReleaseMs = v, presetName = "自定义") } },
                        )
                    }
                }
                FluentDivider()
                ViperModuleHeader(
                    title = "听觉保护 (Cure Tech+)",
                    subtitle = "互馈混音与中高频柔化，降低久听疲劳",
                    checked = config.cureEnabled,
                    onCheckedChange = { on -> onUpdateConfig { it.copy(cureEnabled = on, presetName = "自定义") } },
                )
                AnimatedVisibility(visible = config.cureEnabled) {
                    Box(modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 10.dp)) {
                        val levels = ViperCureLevel.entries
                        FluentPivotTabs(
                            tabs = levels.map { it.label },
                            selectedIndex = levels.indexOf(config.cureLevel).coerceAtLeast(0),
                            onSelect = { i -> onUpdateConfig { it.copy(cureLevel = levels[i], presetName = "自定义") } },
                        )
                    }
                }
                FluentDivider()
                ViperModuleHeader(
                    title = "回放增益与 LUFS 目标 (AGC)",
                    subtitle = "动态拉平不同曲目的响度差异",
                    checked = config.agcEnabled,
                    onCheckedChange = { on -> onUpdateConfig { it.copy(agcEnabled = on, presetName = "自定义") } },
                )
                AnimatedVisibility(visible = config.agcEnabled) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ViperSliderRow(
                            label = "目标响度 (LUFS)",
                            valueText = String.format(Locale.US, "%.1f LUFS", config.lufsTargetDb),
                            value = config.lufsTargetDb,
                            range = -24f..-6f,
                            onChange = { v -> onUpdateConfig { it.copy(lufsTargetDb = v, presetName = "自定义") } },
                        )
                        ViperSliderRow(
                            label = "包络上限",
                            valueText = formatDb(config.agcTargetDb),
                            value = config.agcTargetDb,
                            range = -6f..0f,
                            onChange = { v -> onUpdateConfig { it.copy(agcTargetDb = v, presetName = "自定义") } },
                        )
                    }
                }
                FluentDivider()
                ViperModuleHeader(
                    title = "FET 软限幅器 (Limiter)",
                    subtitle = "防止重低音与高增益叠加引发破音削波",
                    checked = config.limiterEnabled,
                    onCheckedChange = { on -> onUpdateConfig { it.copy(limiterEnabled = on) } },
                )
                FluentDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ViperSliderRow(
                        label = "总输出增益",
                        valueText = formatDb(config.outputGainDb),
                        value = config.outputGainDb,
                        range = -12f..6f,
                        onChange = { v -> onUpdateConfig { it.copy(outputGainDb = v) } },
                    )
                    val panLabel = when {
                        config.channelPan < -0.05f -> "左 ${(-config.channelPan * 100).toInt()}%"
                        config.channelPan > 0.05f -> "右 ${(config.channelPan * 100).toInt()}%"
                        else -> "居中"
                    }
                    ViperSliderRow(
                        label = "左右声道平衡",
                        valueText = panLabel,
                        value = config.channelPan,
                        range = -1f..1f,
                        onChange = { v -> onUpdateConfig { it.copy(channelPan = v) } },
                    )
                }
            }
        }
    }

    FluentBottomSheet(
        visible = showEqDrawer,
        onDismiss = { showEqDrawer = false },
        title = "图形均衡器",
        subtitle = "顶部显示横板曲线全局概览 · 支持竖条图 / 横条图双布局切换",
        icon = FluentIcons.Equalizer,
    ) {
        ViperEqEditorContent(
            config = config,
            orientation = eqOrientation,
            onSelectOrientation = { eqOrientation = it },
            onUpdateBand = { idx, db ->
                onUpdateConfig { cfg ->
                    val next = cfg.eqBandsDb.toMutableList()
                    if (idx in next.indices) next[idx] = db
                    cfg.copy(eqBandsDb = next, presetName = "自定义")
                }
            },
            onSelectBandCount = { target ->
                onUpdateConfig { cfg ->
                    cfg.copy(
                        eqBandCount = target,
                        eqBandsDb = resampleEqBands(cfg.eqBandsDb, target.count),
                        presetName = "自定义",
                    )
                }
            },
            onResetBands = {
                onUpdateConfig { cfg ->
                    cfg.copy(
                        eqBandsDb = List(cfg.eqBandCount.count) { 0f },
                        presetName = "平坦",
                    )
                }
            },
            modifier = Modifier.padding(bottom = 12.dp),
        )
    }
}

@Composable
private fun ViperModuleHeader(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = FluentTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            FluentText(
                text = title,
                style = FluentTheme.typography.bodyStrong,
                color = colors.textPrimary,
            )
            FluentText(
                text = subtitle,
                style = FluentTheme.typography.caption,
                color = colors.textSecondary,
            )
        }
        FluentToggleSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ViperSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
) {
    val colors = FluentTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            FluentText(
                text = label,
                style = FluentTheme.typography.caption,
                color = colors.textSecondary,
            )
            FluentText(
                text = valueText,
                style = FluentTheme.typography.badge,
                color = colors.accent,
            )
        }
        FluentSlider(
            value = value.coerceIn(range.start, range.endInclusive),
            valueRange = range,
            onValueChange = onChange,
            onValueChangeFinished = {},
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp),
        )
    }
}

@Composable
private fun ViperEqCurveCanvas(
    bandsDb: List<Float>,
    accentColor: Color,
    gridColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val midY = size.height / 2f
        val padX = 12.dp.toPx()
        val padY = 10.dp.toPx()
        val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
        val usableH = (size.height - padY * 2f).coerceAtLeast(1f)

        drawLine(
            color = gridColor,
            start = Offset(0f, midY),
            end = Offset(size.width, midY),
            strokeWidth = 1.dp.toPx(),
        )
        drawLine(
            color = gridColor.copy(alpha = 0.5f),
            start = Offset(0f, padY + usableH * 0.25f),
            end = Offset(size.width, padY + usableH * 0.25f),
            strokeWidth = 0.8.dp.toPx(),
        )
        drawLine(
            color = gridColor.copy(alpha = 0.5f),
            start = Offset(0f, padY + usableH * 0.75f),
            end = Offset(size.width, padY + usableH * 0.75f),
            strokeWidth = 0.8.dp.toPx(),
        )

        val count = bandsDb.size.coerceAtLeast(2)
        val denom = (count - 1).toFloat()
        val points = List(count) { idx ->
            val db = bandsDb.getOrElse(idx) { 0f }.coerceIn(-12f, 12f)
            val x = padX + usableW * (idx / denom)
            val y = midY - (db / 12f) * (usableH * 0.48f)
            Offset(x, y)
        }

        val curvePath = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (i in 0 until points.lastIndex) {
                val p0 = points[i]
                val p1 = points[i + 1]
                val cx = (p0.x + p1.x) / 2f
                cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
            }
        }
        val fillPath = Path().apply {
            addPath(curvePath)
            lineTo(points.last().x, midY)
            lineTo(points.first().x, midY)
            close()
        }
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(accentColor.copy(alpha = 0.28f), accentColor.copy(alpha = 0.04f)),
            ),
        )
        drawPath(
            path = curvePath,
            color = accentColor,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        val dotRadius = if (count > 20) 2.dp.toPx() else 3.dp.toPx()
        for (pt in points) {
            drawCircle(color = accentColor, radius = dotRadius, center = pt)
        }
    }
}

private fun formatDb(db: Float): String =
    String.format(Locale.US, "%+.1f dB", if (abs(db) < 0.05f) 0f else db)

private fun formatEqValueShort(db: Float): String {
    val clean = if (abs(db) < 0.05f) 0f else db
    return String.format(Locale.US, "%.1f", clean)
}

private fun formatEqSignedShort(db: Float): String {
    val clean = if (abs(db) < 0.05f) 0f else db
    return String.format(Locale.US, "%+.1f", clean)
}

private fun snapHalfDb(raw: Float): Float =
    ((raw * 2f).roundToInt() / 2f).coerceIn(-12f, 12f)

@Composable
private fun ViperEqGlobalCurveCard(
    bandsDb: List<Float>,
    labels: List<String>,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = FluentTheme.colors
    val barColor = colors.accent
    val panelBg = colors.layerFill
    val shape = RoundedCornerShape(8.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(panelBg)
            .border(1.dp, colors.controlStroke, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Column(
                modifier = Modifier.height(74.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End,
            ) {
                FluentText("+12dB", style = FluentTheme.typography.badge.copy(fontSize = 9.sp), color = colors.textTertiary)
                FluentText("0dB", style = FluentTheme.typography.badge.copy(fontSize = 9.sp), color = colors.textTertiary)
                FluentText("-12dB", style = FluentTheme.typography.badge.copy(fontSize = 9.sp), color = colors.textTertiary)
            }
            ViperEqCurveCanvas(
                bandsDb = bandsDb,
                accentColor = barColor,
                gridColor = if (colors.isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.10f),
                modifier = Modifier
                    .weight(1f)
                    .height(78.dp),
            )
        }
        if (labels.isNotEmpty()) {
            val step = when {
                labels.size <= 10 -> 2
                labels.size <= 15 -> 3
                else -> 6
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 34.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                labels.forEachIndexed { idx, label ->
                    if (idx == 0 || idx == labels.lastIndex || idx % step == 0) {
                        FluentText(
                            text = label,
                            style = FluentTheme.typography.badge.copy(fontSize = 9.sp),
                            color = colors.textTertiary,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Full graphic equalizer editor rendered inside the bottom sheet drawer (and directly previewable 1:1).
 * Matches the Figure 1 dark grid + vivid green vertical bar graphic equalizer, plus a horizontal bar layout
 * and a live global horizontal frequency curve overview pinned at the top.
 */
@Composable
fun ViperEqEditorContent(
    config: ViperDspConfig,
    orientation: ViperEqLayoutOrientation,
    onSelectOrientation: (ViperEqLayoutOrientation) -> Unit,
    onUpdateBand: (index: Int, db: Float) -> Unit,
    onSelectBandCount: (ViperEqBandCount) -> Unit,
    onResetBands: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FluentTheme.colors
    val labels = viperEqLabelsFor(config.eqBandCount.count)
    val panelBg = colors.cardFill
    val trackBg = colors.controlFill
    val barFill = colors.accent
    val barCap = lerp(colors.accent, Color.White, if (colors.isDark) 0.45f else 0.52f)
    val labelTextColor = colors.textPrimary
    val axisTextColor = colors.textSecondary

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Figure 1 header row: EQ icon + preset name + orientation toggle + reset button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            FluentIcon(
                imageVector = FluentIcons.Equalizer,
                contentDescription = null,
                tint = labelTextColor,
                modifier = Modifier.size(20.dp),
            )
            FluentText(
                text = config.presetName.ifBlank { "自定义" },
                style = FluentTheme.typography.subtitle.copy(fontSize = 18.sp, fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            val orientEntries = ViperEqLayoutOrientation.entries
            FluentPivotTabs(
                tabs = orientEntries.map { it.label },
                selectedIndex = orientEntries.indexOf(orientation).coerceAtLeast(0),
                onSelect = { onSelectOrientation(orientEntries[it]) },
                modifier = Modifier.width(132.dp),
            )
            FluentSubtleIconButton(
                onClick = onResetBands,
                imageVector = FluentIcons.Refresh,
                contentDescription = "重置均衡器",
                tint = colors.textSecondary,
                size = 34.dp,
                iconSize = 18.dp,
            )
        }

        // Top global horizontal frequency curve overview
        ViperEqGlobalCurveCard(
            bandsDb = config.eqBandsDb,
            labels = labels,
        )

        // Band count switcher (10 / 15 / 25 / 31)
        val bandCounts = ViperEqBandCount.entries
        FluentPivotTabs(
            tabs = bandCounts.map { it.label },
            selectedIndex = bandCounts.indexOf(config.eqBandCount).coerceAtLeast(0),
            onSelect = { onSelectBandCount(bandCounts[it]) },
        )

        // Graphic equalizer surface (Vertical Figure 1 bars or Horizontal bars)
        val eqShape = RoundedCornerShape(10.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(eqShape)
                .background(panelBg)
                .border(1.dp, colors.controlStroke, eqShape)
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FluentText(
                    text = if (orientation == ViperEqLayoutOrientation.VERTICAL) "图形均衡器（竖条图）" else "图形均衡器（横条图）",
                    style = FluentTheme.typography.caption.copy(fontWeight = FontWeight.Medium),
                    color = colors.textPrimary,
                )
                FluentText(
                    text = "${config.eqBandCount.count} 段 · 点击/拖拽调节（±12 dB）",
                    style = FluentTheme.typography.badge,
                    color = axisTextColor,
                )
            }

            if (orientation == ViperEqLayoutOrientation.VERTICAL) {
                val barHeightDp = 216.dp
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    // Fixed Y-axis labels matching Figure 1 (+12dB / 0dB / -12dB)
                    Column(
                        modifier = Modifier
                            .height(barHeightDp)
                            .width(38.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.End,
                    ) {
                        FluentText("+12dB", style = FluentTheme.typography.badge.copy(fontSize = 11.sp), color = axisTextColor)
                        FluentText("0dB", style = FluentTheme.typography.badge.copy(fontSize = 11.sp), color = axisTextColor)
                        FluentText("-12dB", style = FluentTheme.typography.badge.copy(fontSize = 11.sp), color = axisTextColor)
                    }

                    val scrollable = config.eqBandsDb.size > 10
                    val barsRowModifier = if (scrollable) {
                        Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState())
                    } else {
                        Modifier.weight(1f)
                    }
                    Row(
                        modifier = barsRowModifier,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        config.eqBandsDb.forEachIndexed { idx, gainDb ->
                            val colModifier = if (scrollable) Modifier.width(34.dp) else Modifier.weight(1f)
                            VerticalEqBarColumn(
                                gainDb = gainDb,
                                freqLabel = labels.getOrElse(idx) { "${idx + 1}" },
                                trackBg = trackBg,
                                barFill = barFill,
                                barCap = barCap,
                                valueTextColor = labelTextColor,
                                freqTextColor = axisTextColor,
                                barHeight = barHeightDp,
                                onChangeDb = { onUpdateBand(idx, it) },
                                modifier = colModifier,
                            )
                        }
                    }
                }
            } else {
                val listModifier = if (config.eqBandsDb.size > 10) {
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState())
                } else {
                    Modifier.fillMaxWidth()
                }
                Column(
                    modifier = listModifier,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    config.eqBandsDb.forEachIndexed { idx, gainDb ->
                        HorizontalEqBarRow(
                            gainDb = gainDb,
                            freqLabel = labels.getOrElse(idx) { "${idx + 1}" },
                            trackBg = trackBg,
                            barFill = barFill,
                            barCap = barCap,
                            valueTextColor = labelTextColor,
                            freqTextColor = axisTextColor,
                            onChangeDb = { onUpdateBand(idx, it) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VerticalEqBarColumn(
    gainDb: Float,
    freqLabel: String,
    trackBg: Color,
    barFill: Color,
    barCap: Color,
    valueTextColor: Color,
    freqTextColor: Color,
    barHeight: androidx.compose.ui.unit.Dp,
    onChangeDb: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val latestOnChange by rememberUpdatedState(onChangeDb)
    var heightPx by remember { mutableStateOf(1f) }
    val clamped = gainDb.coerceIn(-12f, 12f)
    val fraction = ((clamped + 12f) / 24f).coerceIn(0f, 1f)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
                .clip(RoundedCornerShape(2.dp))
                .background(trackBg)
                .onSizeChanged { if (it.height > 0) heightPx = it.height.toFloat() }
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val ratio = 1f - (offset.y / heightPx).coerceIn(0f, 1f)
                        latestOnChange(snapHalfDb(ratio * 24f - 12f))
                    }
                }
                .pointerInput(Unit) {
                    detectVerticalDragGestures { change, _ ->
                        change.consume()
                        val ratio = 1f - (change.position.y / heightPx).coerceIn(0f, 1f)
                        latestOnChange(snapHalfDb(ratio * 24f - 12f))
                    }
                },
        ) {
            val totalH = maxHeight
            val filledH = totalH * fraction
            // 0dB center reference line
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color.White.copy(alpha = 0.14f)),
            )
            // Green bar rising from bottom (-12dB)
            if (filledH > 0.dp) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(filledH)
                        .background(barFill),
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .height(2.dp)
                            .background(barCap),
                    )
                }
            }
            // Bold numeric dB label floating right above the bar top (Figure 1 style)
            val labelOffsetFromBottom = (filledH + 2.dp).coerceIn(2.dp, (totalH - 18.dp).coerceAtLeast(2.dp))
            FluentText(
                text = formatEqValueShort(clamped),
                style = FluentTheme.typography.badge.copy(
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                ),
                color = valueTextColor,
                maxLines = 1,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = labelOffsetFromBottom)
                    .fillMaxWidth(),
            )
        }
        FluentText(
            text = freqLabel,
            style = FluentTheme.typography.badge.copy(fontSize = 9.5.sp),
            color = freqTextColor,
            maxLines = 1,
        )
    }
}

@Composable
private fun HorizontalEqBarRow(
    gainDb: Float,
    freqLabel: String,
    trackBg: Color,
    barFill: Color,
    barCap: Color,
    valueTextColor: Color,
    freqTextColor: Color,
    onChangeDb: (Float) -> Unit,
) {
    val latestOnChange by rememberUpdatedState(onChangeDb)
    var widthPx by remember { mutableStateOf(1f) }
    val clamped = gainDb.coerceIn(-12f, 12f)
    val fraction = ((clamped + 12f) / 24f).coerceIn(0f, 1f)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FluentText(
            text = freqLabel,
            style = FluentTheme.typography.badge.copy(fontSize = 11.sp, fontWeight = FontWeight.Medium),
            color = freqTextColor,
            maxLines = 1,
            modifier = Modifier.width(34.dp),
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(22.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(trackBg)
                .onSizeChanged { if (it.width > 0) widthPx = it.width.toFloat() }
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val ratio = (offset.x / widthPx).coerceIn(0f, 1f)
                        latestOnChange(snapHalfDb(ratio * 24f - 12f))
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        val ratio = (change.position.x / widthPx).coerceIn(0f, 1f)
                        latestOnChange(snapHalfDb(ratio * 24f - 12f))
                    }
                },
        ) {
            // 0dB center divider line
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(Color.White.copy(alpha = 0.20f)),
            )
            // Horizontal bar fill from left (-12dB)
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .background(barFill),
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(2.5.dp)
                        .fillMaxHeight()
                        .background(barCap),
                )
            }
        }
        FluentText(
            text = formatEqSignedShort(clamped),
            style = FluentTheme.typography.badge.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.End,
            ),
            color = valueTextColor,
            maxLines = 1,
            modifier = Modifier.width(38.dp),
        )
    }
}
