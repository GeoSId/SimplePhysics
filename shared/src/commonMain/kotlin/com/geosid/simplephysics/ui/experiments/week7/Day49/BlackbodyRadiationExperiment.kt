package com.geosid.simplephysics.ui.experiments.week7.Day49

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.geosid.simplephysics.ui.components.ExperimentHudCard
import com.geosid.simplephysics.ui.components.PhysicsSliderControl
import com.geosid.simplephysics.ui.components.ResetIcon
import com.geosid.simplephysics.ui.components.ResponsiveExperimentContainer
import com.geosid.simplephysics.ui.theme.*
import kotlin.math.*

/**
 * DAY 49: Blackbody Radiation & Planck Curves
 *
 * Implements exact SI quantum thermal radiation physics:
 * - Planck's Law of Blackbody Spectral Radiance:
 *     B(λ, T) = (2·h·c² / λ⁵) · 1 / (exp(h·c / (λ·k_B·T)) - 1)
 * - Wien's Displacement Law:
 *     λ_max = b / T,  where b = 2.89777×10⁻³ m·K
 * - Stefan-Boltzmann Total Radiated Flux:
 *     j* = ε · σ · T⁴,  where σ = 5.67037×10⁻⁸ W/(m²·K⁴)
 * - Classical Rayleigh-Jeans Approximation (Ultraviolet Catastrophe):
 *     B_RJ(λ, T) = (2·c·k_B·T) / λ⁴
 * - Photon Energy Quantization:
 *     E = h·c / λ
 */

private const val H_PLANCK = 6.62607015e-34       // J·s
private const val C_LIGHT = 2.99792458e8          // m/s
private const val K_BOLTZMANN = 1.380649e-23      // J/K
private const val WIEN_B = 2.897771955e-3         // m·K
private const val STEFAN_BOLTZMANN = 5.670374419e-8 // W/(m²·K⁴)
private const val HC_EV_NM = 1239.84198           // eV·nm

private const val MIN_LAMBDA_NM = 100f
private const val MAX_LAMBDA_NM = 3000f

private data class ThermalPreset(
    val label: String,
    val tempK: Float
)

private val THERMAL_PRESETS = listOf(
    ThermalPreset("Candle", 1900f),
    ThermalPreset("Bulb", 2800f),
    ThermalPreset("Sun", 5778f),
    ThermalPreset("Sirius", 9940f),
    ThermalPreset("Rigel", 12100f)
)

private data class EmittedPhoton(
    var angle: Float,
    var radiusNorm: Float,
    var speed: Float,
    var lambdaNm: Float
)

private fun planckSpectralRadiance(lambdaNm: Double, tempK: Double, emissivity: Double): Double {
    val lambdaM = lambdaNm * 1e-9
    val exponent = (H_PLANCK * C_LIGHT) / (lambdaM * K_BOLTZMANN * tempK)
    if (exponent > 700.0) return 0.0
    val numerator = 2.0 * H_PLANCK * C_LIGHT * C_LIGHT
    val denom = lambdaM.pow(5.0) * (exp(exponent) - 1.0)
    return emissivity * (numerator / denom)
}

private fun rayleighJeansRadiance(lambdaNm: Double, tempK: Double, emissivity: Double): Double {
    val lambdaM = lambdaNm * 1e-9
    return emissivity * (2.0 * C_LIGHT * K_BOLTZMANN * tempK) / lambdaM.pow(4.0)
}

/**
 * Accurate Planckian locus blackbody temperature (K) to perceived sRGB Color.
 */
private fun temperatureToColor(tempK: Float): Color {
    val t = (tempK.coerceIn(1000f, 15000f)) / 100.0
    val red: Double
    val green: Double
    val blue: Double

    if (t <= 66.0) {
        red = 255.0
        green = (99.4708025861 * ln(t) - 161.1195681661).coerceIn(0.0, 255.0)
        blue = if (t <= 19.0) {
            0.0
        } else {
            (138.5177312231 * ln(t - 10.0) - 305.0447927307).coerceIn(0.0, 255.0)
        }
    } else {
        red = (329.698727446 * (t - 60.0).pow(-0.1332047592)).coerceIn(0.0, 255.0)
        green = (288.1221695283 * (t - 60.0).pow(-0.0755148492)).coerceIn(0.0, 255.0)
        blue = 255.0
    }

    // Dim slightly below 1600 K so very cool bodies look deep glowing crimson
    val brightness = ((tempK - 700f) / 1400f).coerceIn(0.45f, 1.0f)
    return Color(
        red = ((red / 255.0).toFloat() * brightness).coerceIn(0f, 1f),
        green = ((green / 255.0).toFloat() * brightness).coerceIn(0f, 1f),
        blue = ((blue / 255.0).toFloat() * brightness).coerceIn(0f, 1f),
        alpha = 1f
    )
}

/**
 * Maps a spectral wavelength (nm) to its visible RGB color, with stylized UV & IR tints.
 */
private fun wavelengthToColor(lambdaNm: Float): Color {
    return when {
        lambdaNm < 380f -> Color(0xFF7C3AED) // Ultraviolet violet
        lambdaNm < 440f -> {
            val f = (440f - lambdaNm) / (440f - 380f)
            Color(red = (0.45f * f).coerceIn(0f, 1f), green = 0f, blue = 1f)
        }
        lambdaNm < 490f -> {
            val f = (lambdaNm - 440f) / (490f - 440f)
            Color(red = 0f, green = f.coerceIn(0f, 1f), blue = 1f)
        }
        lambdaNm < 510f -> {
            val f = (510f - lambdaNm) / (510f - 490f)
            Color(red = 0f, green = 1f, blue = f.coerceIn(0f, 1f))
        }
        lambdaNm < 580f -> {
            val f = (lambdaNm - 510f) / (580f - 510f)
            Color(red = f.coerceIn(0f, 1f), green = 1f, blue = 0f)
        }
        lambdaNm < 645f -> {
            val f = (645f - lambdaNm) / (645f - 580f)
            Color(red = 1f, green = f.coerceIn(0f, 1f), blue = 0f)
        }
        lambdaNm <= 750f -> {
            val f = 1f - 0.35f * ((lambdaNm - 645f) / (750f - 645f))
            Color(red = f.coerceIn(0.4f, 1f), green = 0f, blue = 0f)
        }
        else -> Color(0xFF991B1B) // Infrared deep crimson
    }
}

private fun spectralRegionLabel(lambdaNm: Double): String = when {
    lambdaNm < 380.0 -> "UV"
    lambdaNm <= 750.0 -> "Visible"
    else -> "IR"
}

private fun formatFlux(fluxWm2: Double): String {
    return when {
        fluxWm2 >= 1e9 -> "${(fluxWm2 / 1e9 * 100.0).roundToInt() / 100.0} GW/m²"
        fluxWm2 >= 1e6 -> "${(fluxWm2 / 1e6 * 10.0).roundToInt() / 10.0} MW/m²"
        fluxWm2 >= 1e3 -> "${(fluxWm2 / 1e3 * 10.0).roundToInt() / 10.0} kW/m²"
        else -> "${fluxWm2.roundToInt()} W/m²"
    }
}

@Composable
fun BlackbodyRadiationExperiment(
    modifier: Modifier = Modifier
) {
    var tempK by remember { mutableStateOf(5778f) }
    var emissivity by remember { mutableStateOf(1.0f) }
    var showRayleighJeans by remember { mutableStateOf(true) }
    var isRunning by remember { mutableStateOf(true) }
    var probeLambdaNm by remember { mutableStateOf(502f) }

    // Animated emitted photons around the blackbody radiator sphere
    val photons = remember {
        mutableStateListOf<EmittedPhoton>().apply {
            for (i in 0 until 22) {
                val angle = (i.toFloat() / 22f) * (2f * PI.toFloat())
                add(
                    EmittedPhoton(
                        angle = angle,
                        radiusNorm = (i * 0.13f) % 1.0f,
                        speed = 0.45f + (i % 5) * 0.08f,
                        lambdaNm = 500f
                    )
                )
            }
        }
    }
    var animTick by remember { mutableStateOf(0f) }

    // Exact physical calculations
    val lambdaMaxNm = (WIEN_B / tempK.toDouble()) * 1e9
    val totalFluxWm2 = emissivity.toDouble() * STEFAN_BOLTZMANN * tempK.toDouble().pow(4.0)
    val probeEnergyEv = ((HC_EV_NM / probeLambdaNm.toDouble()) * 100.0).roundToInt() / 100.0
    val peakRadiance = planckSpectralRadiance(lambdaMaxNm, tempK.toDouble(), emissivity.toDouble()).coerceAtLeast(1e-6)
    val blackbodyColor = temperatureToColor(tempK)

    // Frame-rate independent photon emission loop
    LaunchedEffect(isRunning, tempK) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nowNanos ->
                if (lastNanos == 0L) {
                    lastNanos = nowNanos
                    return@withFrameNanos
                }
                val dt = ((nowNanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.033f)
                lastNanos = nowNanos

                if (!isRunning) return@withFrameNanos

                animTick += dt
                val tempFactor = (tempK / 5778f).coerceIn(0.45f, 2.2f)
                for (i in photons.indices) {
                    val p = photons[i]
                    p.radiusNorm += p.speed * tempFactor * dt * 0.65f
                    if (p.radiusNorm > 1.0f) {
                        p.radiusNorm -= 1.0f
                        // Sample photon wavelength around Wien peak (0.65x to 1.8x lambda_max)
                        val spread = 0.65f + ((i * 37 + (animTick * 19f).toInt()) % 100) / 100f * 1.15f
                        p.lambdaNm = (lambdaMaxNm.toFloat() * spread).coerceIn(150f, 2600f)
                        p.angle = (p.angle + 0.37f) % (2f * PI.toFloat())
                    }
                }
            }
        }
    }

    ResponsiveExperimentContainer(
        modifier = modifier,
        instructions = "👉 Drag across the spectrum to probe photon energy E = hc/λ, or heat the blackbody from 1,000 K to 15,000 K!",
        canvasContent = {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectDragGestures { change, _ ->
                            change.consume()
                            val plotLeft = size.width * 0.10f
                            val plotRight = size.width * 0.94f
                            val normX = ((change.position.x - plotLeft) / (plotRight - plotLeft)).coerceIn(0f, 1f)
                            probeLambdaNm = MIN_LAMBDA_NM + normX * (MAX_LAMBDA_NM - MIN_LAMBDA_NM)
                        }
                    }
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            val plotLeft = size.width * 0.10f
                            val plotRight = size.width * 0.94f
                            val normX = ((offset.x - plotLeft) / (plotRight - plotLeft)).coerceIn(0f, 1f)
                            probeLambdaNm = MIN_LAMBDA_NM + normX * (MAX_LAMBDA_NM - MIN_LAMBDA_NM)
                        }
                    }
            ) {
                // Force recomposition on animTick
                val phase = animTick
                val w = size.width
                val h = size.height

                // Elevated layout: keep simulation strictly within top 63% of viewport
                val plotLeft = w * 0.10f
                val plotRight = w * 0.94f
                val plotTop = h * 0.11f
                val plotBottom = h * 0.59f
                val plotW = plotRight - plotLeft
                val plotH = plotBottom - plotTop

                // 1. Subtle coordinate grid
                drawSpectralGrid(plotLeft, plotTop, plotW, plotH)

                // 2. Visible Spectrum Rainbow Band (380 nm - 750 nm)
                drawVisibleSpectrumBand(plotLeft, plotTop, plotW, plotH)

                // 3. Classical Rayleigh-Jeans Curve (Ultraviolet Catastrophe)
                if (showRayleighJeans) {
                    drawRayleighJeansCurve(
                        plotLeft = plotLeft,
                        plotTop = plotTop,
                        plotW = plotW,
                        plotH = plotH,
                        tempK = tempK.toDouble(),
                        emissivity = emissivity.toDouble(),
                        peakRadiance = peakRadiance
                    )
                }

                // 4. Exact Planck Spectral Radiance Curve B(λ, T)
                drawPlanckCurve(
                    plotLeft = plotLeft,
                    plotTop = plotTop,
                    plotW = plotW,
                    plotH = plotH,
                    tempK = tempK.toDouble(),
                    emissivity = emissivity.toDouble(),
                    peakRadiance = peakRadiance,
                    bodyColor = blackbodyColor
                )

                // 5. Wien's Displacement Peak Marker (λ_max = b / T)
                if (lambdaMaxNm in MIN_LAMBDA_NM.toDouble()..MAX_LAMBDA_NM.toDouble()) {
                    val peakNormX = ((lambdaMaxNm.toFloat() - MIN_LAMBDA_NM) / (MAX_LAMBDA_NM - MIN_LAMBDA_NM))
                    val peakX = plotLeft + peakNormX * plotW
                    val peakY = plotBottom - plotH * 0.84f

                    drawLine(
                        color = AmberVibrant.copy(alpha = 0.75f),
                        start = Offset(peakX, peakY),
                        end = Offset(peakX, plotBottom),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f))
                    )
                    drawCircle(
                        color = AmberVibrant.copy(alpha = 0.28f),
                        radius = 12.dp.toPx(),
                        center = Offset(peakX, peakY)
                    )
                    drawCircle(
                        color = AmberVibrant,
                        radius = 4.5.dp.toPx(),
                        center = Offset(peakX, peakY)
                    )
                }

                // 6. Interactive Wavelength Probe Line & Photon Point
                val probeNormX = ((probeLambdaNm - MIN_LAMBDA_NM) / (MAX_LAMBDA_NM - MIN_LAMBDA_NM)).coerceIn(0f, 1f)
                val probeX = plotLeft + probeNormX * plotW
                val probeRad = planckSpectralRadiance(probeLambdaNm.toDouble(), tempK.toDouble(), emissivity.toDouble())
                val probeNormY = (probeRad / peakRadiance).toFloat().coerceIn(0f, 1.05f)
                val probeY = plotBottom - probeNormY * plotH * 0.84f
                val probeColor = wavelengthToColor(probeLambdaNm)

                drawLine(
                    color = CyanNeon.copy(alpha = 0.85f),
                    start = Offset(probeX, plotTop),
                    end = Offset(probeX, plotBottom),
                    strokeWidth = 1.6.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 4f))
                )
                drawCircle(
                    color = probeColor.copy(alpha = 0.35f),
                    radius = 11.dp.toPx(),
                    center = Offset(probeX, probeY)
                )
                drawCircle(
                    color = Color.White,
                    radius = 4.dp.toPx(),
                    center = Offset(probeX, probeY)
                )

                // 7. Glowing Blackbody Cavity / Star Radiator in upper-right of chart
                val starRadius = min(w * 0.085f, h * 0.072f).coerceIn(20.dp.toPx(), 42.dp.toPx())
                val starCenter = Offset(plotRight - starRadius * 1.9f, plotTop + starRadius * 1.6f)
                drawBlackbodyRadiator(
                    center = starCenter,
                    radius = starRadius,
                    bodyColor = blackbodyColor,
                    emissivity = emissivity,
                    tempK = tempK,
                    photons = photons,
                    phase = phase
                )
            }
        },
        hudContent = {
            ExperimentHudCard(
                modifier = Modifier.fillMaxWidth(),
                title = "Blackbody Radiation • Planck & Wien",
                items = listOf(
                    "Temp / ε" to "${tempK.roundToInt()} K  (ε=${(emissivity * 100).roundToInt()}%)",
                    "Wien λ_max" to "${lambdaMaxNm.roundToInt()} nm (${spectralRegionLabel(lambdaMaxNm)})",
                    "Flux σT⁴" to formatFlux(totalFluxWm2),
                    "Probe E=hc/λ" to "${probeLambdaNm.roundToInt()} nm • $probeEnergyEv eV"
                )
            )
        },
        controlsContent = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Row 1: Compact Blackbody Temperature Presets
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    THERMAL_PRESETS.forEach { preset ->
                        val isSelected = abs(tempK - preset.tempK) < 120f
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (isSelected) temperatureToColor(preset.tempK).copy(alpha = 0.28f)
                                    else ScienceDarkSurfaceVariant.copy(alpha = 0.7f)
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (isSelected) temperatureToColor(preset.tempK)
                                    else ScienceBorder.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable { tempK = preset.tempK }
                                .padding(vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = preset.label,
                                fontSize = 9.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) Color.White else TextSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Row 2: Paired Temperature & Emissivity Sliders
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PhysicsSliderControl(
                        modifier = Modifier.weight(1.35f),
                        title = "Temperature T",
                        value = tempK,
                        range = 1000f..15000f,
                        valueDisplay = "${tempK.roundToInt()} K",
                        accentColor = blackbodyColor,
                        onValueChange = { tempK = it }
                    )
                    PhysicsSliderControl(
                        modifier = Modifier.weight(0.95f),
                        title = "Emissivity ε",
                        value = emissivity,
                        range = 0.1f..1.0f,
                        valueDisplay = "${(emissivity * 100).roundToInt()}%",
                        accentColor = AmberVibrant,
                        onValueChange = { emissivity = it }
                    )
                }

                // Row 3: Compact Action Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { showRayleighJeans = !showRayleighJeans },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (showRayleighJeans) CoralNeon.copy(alpha = 0.25f) else ScienceDarkSurfaceVariant,
                            contentColor = if (showRayleighJeans) CoralNeon else TextSecondary
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(1.1f)
                            .height(34.dp)
                    ) {
                        Text(
                            text = if (showRayleighJeans) "UV Catastrophe: ON" else "UV Catastrophe: OFF",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }

                    Button(
                        onClick = { isRunning = !isRunning },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isRunning) AmberVibrant else CyanNeon,
                            contentColor = ScienceDarkBg
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(0.75f)
                            .height(34.dp)
                    ) {
                        Text(
                            text = if (isRunning) "⏸ Pause" else "▶ Run",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }

                    IconButton(
                        onClick = {
                            tempK = 5778f
                            emissivity = 1.0f
                            showRayleighJeans = true
                            probeLambdaNm = 502f
                            isRunning = true
                        },
                        modifier = Modifier
                            .size(34.dp)
                            .background(ScienceDarkSurfaceVariant, RoundedCornerShape(8.dp))
                    ) {
                        ResetIcon(tint = CyanNeon, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    )
}

private fun DrawScope.drawSpectralGrid(
    plotLeft: Float,
    plotTop: Float,
    plotW: Float,
    plotH: Float
) {
    val plotBottom = plotTop + plotH
    val plotRight = plotLeft + plotW

    // Plot frame background
    drawRoundRect(
        color = ScienceDarkSurface.copy(alpha = 0.45f),
        topLeft = Offset(plotLeft, plotTop),
        size = Size(plotW, plotH),
        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
    )

    // Horizontal grid lines
    for (i in 1..4) {
        val y = plotBottom - (i / 5f) * plotH
        drawLine(
            color = ScienceBorder.copy(alpha = 0.25f),
            start = Offset(plotLeft, y),
            end = Offset(plotRight, y),
            strokeWidth = 0.8f
        )
    }

    // Vertical grid lines every 500 nm
    var lambda = 500f
    while (lambda < MAX_LAMBDA_NM) {
        val nx = (lambda - MIN_LAMBDA_NM) / (MAX_LAMBDA_NM - MIN_LAMBDA_NM)
        val x = plotLeft + nx * plotW
        drawLine(
            color = ScienceBorder.copy(alpha = 0.25f),
            start = Offset(x, plotTop),
            end = Offset(x, plotBottom),
            strokeWidth = 0.8f
        )
        lambda += 500f
    }

    // X and Y Axes
    drawLine(ScienceBorder, Offset(plotLeft, plotBottom), Offset(plotRight, plotBottom), 1.8.dp.toPx())
    drawLine(ScienceBorder, Offset(plotLeft, plotTop), Offset(plotLeft, plotBottom), 1.8.dp.toPx())
}

private fun DrawScope.drawVisibleSpectrumBand(
    plotLeft: Float,
    plotTop: Float,
    plotW: Float,
    plotH: Float
) {
    val visStartNorm = (380f - MIN_LAMBDA_NM) / (MAX_LAMBDA_NM - MIN_LAMBDA_NM)
    val visEndNorm = (750f - MIN_LAMBDA_NM) / (MAX_LAMBDA_NM - MIN_LAMBDA_NM)
    val xStart = plotLeft + visStartNorm * plotW
    val xEnd = plotLeft + visEndNorm * plotW

    val rainbowColors = listOf(
        Color(0xFF7C3AED), // 380 nm Violet
        Color(0xFF2563EB), // 450 nm Blue
        Color(0xFF06B6D4), // 490 nm Cyan
        Color(0xFF22C55E), // 530 nm Green
        Color(0xFFEAB308), // 580 nm Yellow
        Color(0xFFF97316), // 615 nm Orange
        Color(0xFFEF4444)  // 700-750 nm Red
    )

    // Translucent visible spectrum vertical column
    drawRect(
        brush = Brush.horizontalGradient(
            colors = rainbowColors.map { it.copy(alpha = 0.18f) },
            startX = xStart,
            endX = xEnd
        ),
        topLeft = Offset(xStart, plotTop),
        size = Size(xEnd - xStart, plotH)
    )

    // Crisp rainbow footer strip along the X-axis
    drawRect(
        brush = Brush.horizontalGradient(
            colors = rainbowColors.map { it.copy(alpha = 0.85f) },
            startX = xStart,
            endX = xEnd
        ),
        topLeft = Offset(xStart, plotTop + plotH - 4.dp.toPx()),
        size = Size(xEnd - xStart, 4.dp.toPx())
    )
}

private fun DrawScope.drawPlanckCurve(
    plotLeft: Float,
    plotTop: Float,
    plotW: Float,
    plotH: Float,
    tempK: Double,
    emissivity: Double,
    peakRadiance: Double,
    bodyColor: Color
) {
    val plotBottom = plotTop + plotH
    val steps = 140
    val curvePath = Path()
    val fillPath = Path()

    for (i in 0..steps) {
        val t = i.toFloat() / steps
        val lambdaNm = MIN_LAMBDA_NM + t * (MAX_LAMBDA_NM - MIN_LAMBDA_NM)
        val rad = planckSpectralRadiance(lambdaNm.toDouble(), tempK, emissivity)
        val normY = (rad / peakRadiance).toFloat().coerceIn(0f, 1.0f)
        val x = plotLeft + t * plotW
        val y = plotBottom - normY * plotH * 0.84f

        if (i == 0) {
            curvePath.moveTo(x, y)
            fillPath.moveTo(x, plotBottom)
            fillPath.lineTo(x, y)
        } else {
            curvePath.lineTo(x, y)
            fillPath.lineTo(x, y)
        }
    }
    fillPath.lineTo(plotLeft + plotW, plotBottom)
    fillPath.close()

    // Radiant fill under the Planck curve
    drawPath(
        path = fillPath,
        brush = Brush.verticalGradient(
            colors = listOf(
                bodyColor.copy(alpha = 0.42f * emissivity.toFloat()),
                bodyColor.copy(alpha = 0.04f)
            ),
            startY = plotTop,
            endY = plotBottom
        )
    )

    // Outer glow stroke
    drawPath(
        path = curvePath,
        color = bodyColor.copy(alpha = 0.4f),
        style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Sharp Planck curve stroke
    drawPath(
        path = curvePath,
        color = Color.White.copy(alpha = 0.92f),
        style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawRayleighJeansCurve(
    plotLeft: Float,
    plotTop: Float,
    plotW: Float,
    plotH: Float,
    tempK: Double,
    emissivity: Double,
    peakRadiance: Double
) {
    val plotBottom = plotTop + plotH
    val steps = 120
    val rjPath = Path()
    var started = false

    for (i in 0..steps) {
        val t = i.toFloat() / steps
        val lambdaNm = MIN_LAMBDA_NM + t * (MAX_LAMBDA_NM - MIN_LAMBDA_NM)
        val rjRad = rayleighJeansRadiance(lambdaNm.toDouble(), tempK, emissivity)
        val normY = (rjRad / peakRadiance).toFloat()

        if (normY <= 1.18f) {
            val x = plotLeft + t * plotW
            val y = (plotBottom - normY * plotH * 0.84f).coerceAtLeast(plotTop)
            if (!started) {
                rjPath.moveTo(x, y)
                started = true
            } else {
                rjPath.lineTo(x, y)
            }
        }
    }

    if (started) {
        drawPath(
            path = rjPath,
            color = CoralNeon.copy(alpha = 0.85f),
            style = Stroke(
                width = 1.8.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(9f, 6f))
            )
        )
    }
}

private fun DrawScope.drawBlackbodyRadiator(
    center: Offset,
    radius: Float,
    bodyColor: Color,
    emissivity: Float,
    tempK: Float,
    photons: List<EmittedPhoton>,
    phase: Float
) {
    val glowScale = (1.6f + (tempK / 15000f) * 1.1f) * (0.5f + 0.5f * emissivity)

    // 1. Outer thermal corona glow
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                bodyColor.copy(alpha = 0.55f * emissivity),
                bodyColor.copy(alpha = 0.16f * emissivity),
                Color.Transparent
            ),
            center = center,
            radius = radius * glowScale
        ),
        radius = radius * glowScale,
        center = center
    )

    // 2. Emitted quantized photon wavepackets streaming outward
    photons.forEach { p ->
        val dist = radius * (1.05f + p.radiusNorm * 1.45f)
        val px = center.x + cos(p.angle) * dist
        val py = center.y + sin(p.angle) * dist
        val alpha = (1f - p.radiusNorm).coerceIn(0f, 1f) * emissivity
        val photonColor = wavelengthToColor(p.lambdaNm)

        drawCircle(
            color = photonColor.copy(alpha = alpha * 0.45f),
            radius = 5.dp.toPx(),
            center = Offset(px, py)
        )
        drawCircle(
            color = Color.White.copy(alpha = alpha * 0.9f),
            radius = 2.dp.toPx(),
            center = Offset(px, py)
        )
    }

    // 3. Glowing spherical blackbody radiator core
    val pulse = 1f + 0.025f * sin(phase * 3.5f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White,
                bodyColor,
                bodyColor.copy(alpha = 0.85f)
            ),
            center = Offset(center.x - radius * 0.25f, center.y - radius * 0.25f),
            radius = radius * 1.3f
        ),
        radius = radius * pulse,
        center = center
    )

    // Crisp rim highlight
    drawCircle(
        color = Color.White.copy(alpha = 0.45f),
        radius = radius * pulse,
        center = center,
        style = Stroke(width = 1.2.dp.toPx())
    )
}
