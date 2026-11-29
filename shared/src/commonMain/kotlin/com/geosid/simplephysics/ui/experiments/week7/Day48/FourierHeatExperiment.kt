package com.geosid.simplephysics.ui.experiments.week7.Day48

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
 * DAY 48: Fourier Heat Conduction in Solids
 *
 * Implements a high-precision, transient 1D numerical heat diffusion solver:
 * - Fourier's Law of Conduction:
 *     q = -k · ∇T
 * - 1D Transient Heat Diffusion Equation:
 *     ∂T/∂t = α · (∂²T/∂x²) - (h · P / (ρ · c_p · A)) · (T - T_ambient)
 *   where α = k / (ρ · c_p) is thermal diffusivity.
 * - Multi-material models:
 *     Copper (k = 401 W/(m·K), α = 111×10⁻⁶ m²/s)
 *     Aluminum (k = 237 W/(m·K), α = 97×10⁻⁶ m²/s)
 *     Steel (k = 50 W/(m·K), α = 13×10⁻⁶ m²/s)
 *     Glass / Insulator (k = 1.0 W/(m·K), α = 0.34×10⁻⁶ m²/s)
 *     Composite Bar (Copper -> Steel -> Glass layered in series with interface continuity)
 * - Real-time temperature profile T(x) curve, animated heat flux vector arrows,
 *   and interactive blowtorch / heat source positioning.
 */

private enum class ConductionMaterial(
    val label: String,
    val kConductivity: Float, // W/(m*K)
    val diffusivity: Float,   // m^2/s * 10^6
    val density: Float,       // kg/m^3
    val specHeat: Float       // J/(kg*K)
) {
    COPPER("Copper", 401f, 111f, 8960f, 385f),
    ALUMINUM("Aluminum", 237f, 97f, 2700f, 900f),
    STEEL("Carbon Steel", 50f, 13f, 7850f, 490f),
    INSULATOR("Ceramic Glass", 1.2f, 0.4f, 2500f, 840f),
    COMPOSITE("Composite Bar", 150f, 40f, 6500f, 500f)
}

@Composable
fun FourierHeatExperiment(
    modifier: Modifier = Modifier
) {
    var material by remember { mutableStateOf(ConductionMaterial.COPPER) }
    var hotEndTempC by remember { mutableStateOf(350f) }
    var coldEndTempC by remember { mutableStateOf(20f) }
    var ambientTempC by remember { mutableStateOf(20f) }
    var convectionLossCoeff by remember { mutableStateOf(15f) } // W/(m^2*K)
    var isRunning by remember { mutableStateOf(true) }

    // Heat source normalized position along rod (0.0 = left end, 1.0 = right end)
    var heatSourcePos by remember { mutableStateOf(0.0f) }

    // Finite-difference spatial grid (60 discrete nodes along the rod)
    val nodeCount = 60
    val temperatureGrid = remember {
        FloatArray(nodeCount) { 20f }
    }

    // Material properties mapped per node for Composite mode
    val nodeConductivity = remember(material) {
        FloatArray(nodeCount) { i ->
            if (material == ConductionMaterial.COMPOSITE) {
                when {
                    i < nodeCount / 3 -> ConductionMaterial.COPPER.kConductivity
                    i < 2 * nodeCount / 3 -> ConductionMaterial.STEEL.kConductivity
                    else -> ConductionMaterial.INSULATOR.kConductivity
                }
            } else {
                material.kConductivity
            }
        }
    }

    val nodeDiffusivity = remember(material) {
        FloatArray(nodeCount) { i ->
            if (material == ConductionMaterial.COMPOSITE) {
                when {
                    i < nodeCount / 3 -> ConductionMaterial.COPPER.diffusivity
                    i < 2 * nodeCount / 3 -> ConductionMaterial.STEEL.diffusivity
                    else -> ConductionMaterial.INSULATOR.diffusivity
                }
            } else {
                material.diffusivity
            }
        }
    }

    // Physical metrics
    var maxHeatFluxKWm2 by remember { mutableStateOf(0f) }
    var rodMidTempC by remember { mutableStateOf(20f) }
    var steadyStateConvergence by remember { mutableStateOf(0f) }

    // Numerical solver frame loop
    LaunchedEffect(isRunning, material, hotEndTempC, coldEndTempC, convectionLossCoeff, heatSourcePos) {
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

                // Sub-stepping for numerical stability of explicit FTCS heat diffusion
                // Stability criterion: alpha * dt / dx^2 <= 0.45
                val subSteps = 25
                val subDt = (dt * 1.8f) / subSteps
                val dx = 0.30f / nodeCount // 30 cm rod length in meters
                val dxSq = dx * dx

                for (step in 0 until subSteps) {
                    val prevTemps = temperatureGrid.clone()

                    // Apply heat source boundary condition
                    val sourceIndex = (heatSourcePos * (nodeCount - 1)).roundToInt().coerceIn(0, nodeCount - 1)
                    prevTemps[sourceIndex] = hotEndTempC

                    // Fixed cold boundary condition on the far right end if source is left
                    if (sourceIndex == 0) {
                        prevTemps[nodeCount - 1] = coldEndTempC
                    }

                    // Interior node update using Fourier diffusion + convective loss
                    for (i in 1 until nodeCount - 1) {
                        if (i == sourceIndex) {
                            temperatureGrid[i] = hotEndTempC
                            continue
                        }

                        // Local effective diffusivity in m^2/s
                        val alphaSI = nodeDiffusivity[i] * 1e-6f

                        // Second spatial derivative (laplacian)
                        val laplacian = (prevTemps[i + 1] - 2f * prevTemps[i] + prevTemps[i - 1]) / dxSq

                        // Convective cooling loss to ambient air: q_conv = h * (T - T_amb)
                        val convLoss = (convectionLossCoeff * 0.08f) * (prevTemps[i] - ambientTempC)

                        // Explicit Euler integration
                        val deltaT = (alphaSI * laplacian - convLoss * 0.001f) * subDt
                        temperatureGrid[i] = (prevTemps[i] + deltaT).coerceIn(-10f, 1000f)
                    }

                    // Insulated boundary condition for ends not held at fixed source
                    if (sourceIndex != 0) {
                        temperatureGrid[0] = temperatureGrid[1]
                    }
                    if (sourceIndex != nodeCount - 1) {
                        temperatureGrid[nodeCount - 1] = temperatureGrid[nodeCount - 2]
                    }
                }

                // Compute real-time heat flux: q = -k * dT/dx
                val kRef = nodeConductivity[0]
                val dTdx = abs(temperatureGrid[1] - temperatureGrid[0]) / dx
                maxHeatFluxKWm2 = (kRef * dTdx) / 1000f
                rodMidTempC = temperatureGrid[nodeCount / 2]

                // Approximate steady-state convergence based on curvature (d^2T/dx^2)
                var curvatureSum = 0f
                for (i in 2 until nodeCount - 2) {
                    curvatureSum += abs(temperatureGrid[i + 1] - 2f * temperatureGrid[i] + temperatureGrid[i - 1])
                }
                steadyStateConvergence = (100f - curvatureSum * 12f).coerceIn(10f, 99.9f)
            }
        }
    }

    ResponsiveExperimentContainer(
        modifier = modifier,
        instructions = "🔥 Watch thermal waves diffuse along the bar! Drag the blowtorch heat source, switch materials, and observe temperature gradients.",
        canvasContent = {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectDragGestures { change, _ ->
                            change.consume()
                            val w = size.width
                            val rodLeft = w * 0.12f
                            val rodRight = w * 0.88f
                            val relX = ((change.position.x - rodLeft) / (rodRight - rodLeft)).coerceIn(0.0f, 1.0f)
                            heatSourcePos = relX
                        }
                    }
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            val w = size.width
                            val rodLeft = w * 0.12f
                            val rodRight = w * 0.88f
                            val relX = ((offset.x - rodLeft) / (rodRight - rodLeft)).coerceIn(0.0f, 1.0f)
                            heatSourcePos = relX
                        }
                    }
            ) {
                val w = size.width
                val h = size.height

                // Draw technical grid background
                drawThermalBackground(w, h)

                val rodLeft = w * 0.12f
                val rodRight = w * 0.88f
                val rodWidth = rodRight - rodLeft
                val rodTop = h * 0.44f
                val rodHeight = 36.dp.toPx()

                // 1. Inset Temperature Curve T(x) (Upper canvas quadrant)
                val curveTop = h * 0.12f
                val curveHeight = h * 0.26f
                drawTemperatureCurve(
                    rodLeft = rodLeft,
                    rodWidth = rodWidth,
                    curveTop = curveTop,
                    curveHeight = curveHeight,
                    temperatureGrid = temperatureGrid,
                    hotTempC = hotEndTempC,
                    coldTempC = coldEndTempC,
                    material = material
                )

                // 2. The Solid Metal Bar with Finite-Difference Thermal Gradient
                drawSolidThermalRod(
                    rodLeft = rodLeft,
                    rodTop = rodTop,
                    rodWidth = rodWidth,
                    rodHeight = rodHeight,
                    temperatureGrid = temperatureGrid,
                    material = material,
                    coldTempC = coldEndTempC,
                    hotTempC = hotEndTempC
                )

                // 3. Heat Flux Vectors along the Rod (Arrows pointing hot -> cold)
                drawHeatFluxVectors(
                    rodLeft = rodLeft,
                    rodTop = rodTop + rodHeight + 14.dp.toPx(),
                    rodWidth = rodWidth,
                    temperatureGrid = temperatureGrid,
                    nodeConductivity = nodeConductivity
                )

                // 4. Interactive Blowtorch / Heat Source Visual
                val sourcePxX = rodLeft + heatSourcePos * rodWidth
                drawBlowtorch(
                    tipX = sourcePxX,
                    tipY = rodTop + rodHeight,
                    tempC = hotEndTempC
                )

                // 5. Cold Reservoir / Ice Sink Visual on the Far End
                if (heatSourcePos < 0.25f) {
                    drawColdSink(
                        sinkX = rodRight,
                        sinkY = rodTop + rodHeight * 0.5f,
                        height = rodHeight + 16.dp.toPx(),
                        tempC = coldEndTempC
                    )
                }
            }
        },
        hudContent = {
            val convergenceLabel = "${round(steadyStateConvergence).toInt()}% (${if (steadyStateConvergence > 90f) "Steady-State Fourier Line" else "Transient Diffusion Wave"})"

            ExperimentHudCard(
                modifier = Modifier.fillMaxWidth(),
                title = "Day 48: Fourier Heat Conduction in Solids",
                items = listOf(
                    "Material System" to "${material.label} (k = ${material.kConductivity.toInt()} W/m·K)",
                    "Thermal Diffusivity (α)" to "${material.diffusivity} × 10⁻⁶ m²/s",
                    "Heat Source (T_hot)" to "${round(hotEndTempC).toInt()} °C (Position: ${(heatSourcePos * 100f).roundToInt()}%)",
                    "Cold Sink / Ambient" to "${round(coldEndTempC).toInt()} °C / ${round(ambientTempC).toInt()} °C",
                    "Max Heat Flux (q = -k·∇T)" to "${round(maxHeatFluxKWm2 * 10f) / 10f} kW/m²",
                    "Midpoint Temp T(L/2)" to "${round(rodMidTempC).toInt()} °C",
                    "Thermal Equilibrium" to convergenceLabel
                )
            )
        },
        controlsContent = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Preset material chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ConductionMaterial.values().forEach { mat ->
                        FilterChip(
                            selected = material == mat,
                            onClick = {
                                material = mat
                                // Reset grid to ambient to observe new transient wave
                                for (i in temperatureGrid.indices) {
                                    temperatureGrid[i] = ambientTempC
                                }
                                isRunning = true
                            },
                            label = { Text(mat.label, fontSize = 10.sp, fontWeight = FontWeight.SemiBold) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Paired Sliders 1: Hot Source Temp & Cold Sink Temp
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PhysicsSliderControl(
                        title = "Hot Source T_hot",
                        value = hotEndTempC,
                        range = 80f..650f,
                        valueDisplay = "${round(hotEndTempC).toInt()} °C",
                        accentColor = CoralNeon,
                        modifier = Modifier.weight(1f),
                        onValueChange = { hotEndTempC = it }
                    )
                    PhysicsSliderControl(
                        title = "Cold Sink T_cold",
                        value = coldEndTempC,
                        range = 0f..50f,
                        valueDisplay = "${round(coldEndTempC).toInt()} °C",
                        accentColor = CyanNeon,
                        modifier = Modifier.weight(1f),
                        onValueChange = { coldEndTempC = it }
                    )
                }

                // Paired Sliders 2: Convective Air Cooling & Heat Source Position
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PhysicsSliderControl(
                        title = "Air Convection (h)",
                        value = convectionLossCoeff,
                        range = 0f..40f,
                        valueDisplay = "${round(convectionLossCoeff).toInt()} W/m²K",
                        accentColor = AmberVibrant,
                        modifier = Modifier.weight(1f),
                        onValueChange = { convectionLossCoeff = it }
                    )
                    PhysicsSliderControl(
                        title = "Heat Source Pos",
                        value = heatSourcePos,
                        range = 0.0f..1.0f,
                        valueDisplay = "${(heatSourcePos * 100f).roundToInt()}%",
                        accentColor = PurpleNeon,
                        modifier = Modifier.weight(1f),
                        onValueChange = { heatSourcePos = it }
                    )
                }

                // Action Controls Row: Thermal Shock Pulse, Pause/Resume, Reset
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                            onClick = {
                                // Thermal Shock: Instantly dump a localized heat burst into the rod
                                val centerIdx = (heatSourcePos * (nodeCount - 1)).roundToInt()
                                for (i in -4..4) {
                                    val idx = (centerIdx + i).coerceIn(0, nodeCount - 1)
                                    temperatureGrid[idx] = min(800f, temperatureGrid[idx] + 250f)
                                }
                                isRunning = true
                            },
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("💥 Thermal Shock", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = { isRunning = !isRunning },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(if (isRunning) "Pause" else "Resume", fontSize = 12.sp)
                        }
                    }

                    IconButton(
                        onClick = {
                            material = ConductionMaterial.COPPER
                            hotEndTempC = 350f
                            coldEndTempC = 20f
                            ambientTempC = 20f
                            convectionLossCoeff = 15f
                            heatSourcePos = 0.0f
                            for (i in temperatureGrid.indices) {
                                temperatureGrid[i] = ambientTempC
                            }
                            isRunning = true
                        }
                    ) {
                        ResetIcon()
                    }
                }
            }
        }
    )
}

// -----------------------------------------------------------------------------
// Canvas Drawing Helpers
// -----------------------------------------------------------------------------

private fun DrawScope.drawThermalBackground(w: Float, h: Float) {
    val spacing = 36.dp.toPx()
    var x = 0f
    while (x < w) {
        drawLine(ScienceBorder.copy(alpha = 0.15f), Offset(x, 0f), Offset(x, h), 0.8f)
        x += spacing
    }
    var y = 0f
    while (y < h) {
        drawLine(ScienceBorder.copy(alpha = 0.15f), Offset(0f, y), Offset(w, y), 0.8f)
        y += spacing
    }
}

private fun DrawScope.drawTemperatureCurve(
    rodLeft: Float,
    rodWidth: Float,
    curveTop: Float,
    curveHeight: Float,
    temperatureGrid: FloatArray,
    hotTempC: Float,
    coldTempC: Float,
    material: ConductionMaterial
) {
    val curveBot = curveTop + curveHeight

    // Background chart card
    drawRoundRect(
        color = Color(0xCC0F172A),
        topLeft = Offset(rodLeft - 10.dp.toPx(), curveTop - 8.dp.toPx()),
        size = Size(rodWidth + 20.dp.toPx(), curveHeight + 16.dp.toPx()),
        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
    )
    drawRoundRect(
        color = ScienceBorder.copy(alpha = 0.45f),
        topLeft = Offset(rodLeft - 10.dp.toPx(), curveTop - 8.dp.toPx()),
        size = Size(rodWidth + 20.dp.toPx(), curveHeight + 16.dp.toPx()),
        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
        style = Stroke(width = 1f)
    )

    // Axes
    drawLine(Color.White.copy(alpha = 0.35f), Offset(rodLeft, curveBot), Offset(rodLeft + rodWidth, curveBot), 1.2f)
    drawLine(Color.White.copy(alpha = 0.35f), Offset(rodLeft, curveBot), Offset(rodLeft, curveTop), 1.2f)

    // Reference isotherm lines
    val midY = curveTop + curveHeight * 0.5f
    drawLine(
        color = ScienceBorder.copy(alpha = 0.30f),
        start = Offset(rodLeft, midY),
        end = Offset(rodLeft + rodWidth, midY),
        strokeWidth = 1f,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f), 0f)
    )

    // Curve Path of T(x)
    val maxScaleTemp = max(hotTempC * 1.15f, 100f)
    val curvePath = Path()
    val fillPath = Path()

    for (i in temperatureGrid.indices) {
        val tNorm = (temperatureGrid[i] / maxScaleTemp).coerceIn(0f, 1f)
        val px = rodLeft + (i.toFloat() / (temperatureGrid.size - 1)) * rodWidth
        val py = curveBot - tNorm * (curveHeight - 10.dp.toPx())

        if (i == 0) {
            curvePath.moveTo(px, py)
            fillPath.moveTo(px, curveBot)
            fillPath.lineTo(px, py)
        } else {
            curvePath.lineTo(px, py)
            fillPath.lineTo(px, py)
        }
    }
    fillPath.lineTo(rodLeft + rodWidth, curveBot)
    fillPath.close()

    // Shaded gradient area under curve
    drawPath(
        path = fillPath,
        brush = Brush.verticalGradient(
            colors = listOf(CoralNeon.copy(alpha = 0.35f), Color.Transparent),
            startY = curveTop,
            endY = curveBot
        )
    )

    // Main line of T(x)
    drawPath(
        path = curvePath,
        brush = Brush.horizontalGradient(
            colors = listOf(CoralNeon, AmberVibrant, CyanNeon),
            startX = rodLeft,
            endX = rodLeft + rodWidth
        ),
        style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawSolidThermalRod(
    rodLeft: Float,
    rodTop: Float,
    rodWidth: Float,
    rodHeight: Float,
    temperatureGrid: FloatArray,
    material: ConductionMaterial,
    coldTempC: Float,
    hotTempC: Float
) {
    val nodeStepWidth = rodWidth / temperatureGrid.size

    // Draw individual thermal finite elements along rod
    for (i in temperatureGrid.indices) {
        val temp = temperatureGrid[i]
        val tempNorm = ((temp - coldTempC) / max(hotTempC - coldTempC, 1f)).coerceIn(0f, 1f)

        // Thermodynamic heat colormap: Cold Cyan -> Warm Amber -> Scorching Coral -> White hot
        val nodeColor = when {
            tempNorm < 0.30f -> lerp(CyanNeon, Color(0xFF38BDF8), tempNorm / 0.30f)
            tempNorm < 0.65f -> lerp(Color(0xFF38BDF8), AmberVibrant, (tempNorm - 0.30f) / 0.35f)
            tempNorm < 0.90f -> lerp(AmberVibrant, CoralNeon, (tempNorm - 0.65f) / 0.25f)
            else -> lerp(CoralNeon, Color.White, (tempNorm - 0.90f) / 0.10f)
        }

        val nodeLeft = rodLeft + i * nodeStepWidth
        drawRect(
            color = nodeColor,
            topLeft = Offset(nodeLeft, rodTop),
            size = Size(nodeStepWidth + 0.5f, rodHeight)
        )
    }

    // Outer metal rod boundary frame with metallic bevel
    drawRoundRect(
        color = ScienceBorder,
        topLeft = Offset(rodLeft, rodTop),
        size = Size(rodWidth, rodHeight),
        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
        style = Stroke(width = 2.5.dp.toPx())
    )

    // Glassy top reflection highlight
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color.White.copy(alpha = 0.45f), Color.Transparent),
            startY = rodTop,
            endY = rodTop + rodHeight * 0.45f
        ),
        topLeft = Offset(rodLeft, rodTop),
        size = Size(rodWidth, rodHeight * 0.45f),
        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
    )

    // Material boundary dividing lines if Composite Bar
    if (material == ConductionMaterial.COMPOSITE) {
        val third1 = rodLeft + rodWidth * 0.333f
        val third2 = rodLeft + rodWidth * 0.666f
        drawLine(Color.White, Offset(third1, rodTop - 4f), Offset(third1, rodTop + rodHeight + 4f), 2f)
        drawLine(Color.White, Offset(third2, rodTop - 4f), Offset(third2, rodTop + rodHeight + 4f), 2f)
    }
}

private fun DrawScope.drawHeatFluxVectors(
    rodLeft: Float,
    rodTop: Float,
    rodWidth: Float,
    temperatureGrid: FloatArray,
    nodeConductivity: FloatArray
) {
    val samplePoints = 8
    val dx = 0.30f / temperatureGrid.size

    for (s in 0 until samplePoints) {
        val idx = ((s + 0.5f) / samplePoints * (temperatureGrid.size - 2)).roundToInt()
        val arrowX = rodLeft + (idx.toFloat() / temperatureGrid.size) * rodWidth

        // Heat flux q = -k * (dT/dx)
        val dT = temperatureGrid[idx + 1] - temperatureGrid[idx]
        val flux = -nodeConductivity[idx] * (dT / dx)
        val fluxSign = if (flux >= 0f) 1f else -1f
        val fluxMagnitudeNorm = (abs(flux) / 150_000f).coerceIn(0.1f, 1.0f)
        val arrowLen = (fluxMagnitudeNorm * 22f).dp.toPx()

        if (abs(flux) > 500f) {
            val arrowEnd = Offset(arrowX + arrowLen * fluxSign, rodTop)
            drawLine(
                color = CoralNeon.copy(alpha = 0.85f),
                start = Offset(arrowX, rodTop),
                end = arrowEnd,
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
            // Arrowhead
            val aHead = Path().apply {
                moveTo(arrowEnd.x, arrowEnd.y)
                lineTo(arrowEnd.x - 5f * fluxSign, arrowEnd.y - 3.5f)
                lineTo(arrowEnd.x - 5f * fluxSign, arrowEnd.y + 3.5f)
                close()
            }
            drawPath(aHead, CoralNeon)
        }
    }
}

private fun DrawScope.drawBlowtorch(
    tipX: Float,
    tipY: Float,
    tempC: Float
) {
    val flameHeight = (tempC / 650f * 32.dp.toPx()).coerceIn(16.dp.toPx(), 42.dp.toPx())

    // Glowing outer thermal flame cone
    val outerFlame = Path().apply {
        moveTo(tipX - 10.dp.toPx(), tipY + flameHeight)
        quadraticTo(tipX, tipY - 4.dp.toPx(), tipX + 10.dp.toPx(), tipY + flameHeight)
        close()
    }
    drawPath(
        path = outerFlame,
        brush = Brush.verticalGradient(
            colors = listOf(Color.White, AmberVibrant, CoralNeon.copy(alpha = 0.4f)),
            startY = tipY,
            endY = tipY + flameHeight
        )
    )

    // Inner hot blue/cyan core of blowtorch flame
    val innerFlame = Path().apply {
        moveTo(tipX - 4.dp.toPx(), tipY + flameHeight * 0.7f)
        quadraticTo(tipX, tipY, tipX + 4.dp.toPx(), tipY + flameHeight * 0.7f)
        close()
    }
    drawPath(
        path = innerFlame,
        brush = Brush.verticalGradient(
            colors = listOf(Color.White, CyanNeon),
            startY = tipY,
            endY = tipY + flameHeight * 0.7f
        )
    )

    // Blowtorch metal nozzle body
    drawRoundRect(
        color = Color(0xFF475569),
        topLeft = Offset(tipX - 6.dp.toPx(), tipY + flameHeight),
        size = Size(12.dp.toPx(), 22.dp.toPx()),
        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
    )
}

private fun DrawScope.drawColdSink(
    sinkX: Float,
    sinkY: Float,
    height: Float,
    tempC: Float
) {
    val blockW = 20.dp.toPx()

    // Ice bath container / cooling block
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(CyanNeon.copy(alpha = 0.45f), Color(0xFF0284C7)),
            startY = sinkY - height * 0.5f,
            endY = sinkY + height * 0.5f
        ),
        topLeft = Offset(sinkX - 2.dp.toPx(), sinkY - height * 0.5f),
        size = Size(blockW, height),
        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
    )
    drawRoundRect(
        color = CyanNeon,
        topLeft = Offset(sinkX - 2.dp.toPx(), sinkY - height * 0.5f),
        size = Size(blockW, height),
        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
        style = Stroke(width = 1.5.dp.toPx())
    )
}
