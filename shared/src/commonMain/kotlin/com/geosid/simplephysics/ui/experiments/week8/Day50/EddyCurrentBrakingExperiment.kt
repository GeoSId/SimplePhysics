package com.geosid.simplephysics.ui.experiments.week8.Day50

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
 * DAY 50: Eddy Current Magnetic Braking
 *
 * Implements exact axial dipole electromagnetic induction physics inside a conductive pipe:
 * - Faraday's Law & Lenz's Law:
 *     EMF = -dΦ_B / dt,   J_φ(z) = σ · v · B_r(z)
 * - Radial magnetic field of dipole moment m_d on cylinder wall of radius R:
 *     B_r(z) = (3·μ_0·m_d / 4π) · R·z / (R² + z²)^(5/2)
 * - Exact analytical eddy-current damping coefficient (thin-wall cylinder, thickness d):
 *     b = (45 / 1024) · (μ_0² · m_d² · σ · d) / R⁴
 * - Equation of motion inside conductive tube:
 *     m · dv/dt = m·g - b·v,   v_t = m·g / b
 * - Ohmic Joule dissipation power:
 *     P_Joule = F_eddy · v = b · v²
 */

private const val MU_0 = 4.0 * PI * 1e-7          // Vacuum permeability (T·m/A)
private const val GRAVITY = 9.81                  // m/s²
private const val MAGNET_MASS_KG = 0.035          // 35 g N52 cylindrical magnet
private const val PIPE_RADIUS_M = 0.011           // 11 mm inner pipe radius
private const val PIPE_LENGTH_M = 1.00            // 1.0 m vertical drop tube
private const val ENTRY_Y_M = -0.14               // Drop release height above tube top
private const val EXIT_Y_M = 1.16                 // Bottom catch pad below tube exit

private data class PipeMaterial(
    val label: String,
    val conductivitySm: Double,   // Electrical conductivity σ (S/m)
    val wallColorLight: Color,
    val wallColorDark: Color,
    val accentColor: Color
)

private val PIPE_MATERIALS = listOf(
    PipeMaterial(
        label = "Acrylic",
        conductivitySm = 0.0,
        wallColorLight = Color(0x55B3E5FC),
        wallColorDark = Color(0x2881D4FA),
        accentColor = Color(0xFF81D4FA)
    ),
    PipeMaterial(
        label = "Brass",
        conductivitySm = 1.59e7,
        wallColorLight = Color(0xFFE6C15A),
        wallColorDark = Color(0xFF7D6220),
        accentColor = AmberVibrant
    ),
    PipeMaterial(
        label = "Aluminum",
        conductivitySm = 3.77e7,
        wallColorLight = Color(0xFFCFD8DC),
        wallColorDark = Color(0xFF607D8B),
        accentColor = CyanNeon
    ),
    PipeMaterial(
        label = "Copper",
        conductivitySm = 5.96e7,
        wallColorLight = Color(0xFFE58A54),
        wallColorDark = Color(0xFF7C3819),
        accentColor = CoralNeon
    ),
    PipeMaterial(
        label = "Silver",
        conductivitySm = 6.30e7,
        wallColorLight = Color(0xFFF1F5F9),
        wallColorDark = Color(0xFF94A3B8),
        accentColor = EmeraldNeon
    )
)

/**
 * Exact analytical eddy current damping coefficient b (N·s/m) for a dipole magnet
 * falling coaxially through a conducting cylindrical pipe.
 */
private fun computeEddyDampingCoeff(
    dipoleMomentAm2: Double,
    conductivitySm: Double,
    wallThicknessMm: Double
): Double {
    if (conductivitySm <= 0.0) return 0.0
    val thicknessM = wallThicknessMm * 1e-3
    val numerator = 45.0 * MU_0 * MU_0 * dipoleMomentAm2 * dipoleMomentAm2 * conductivitySm * thicknessM
    val denominator = 1024.0 * PIPE_RADIUS_M.pow(4.0)
    return numerator / denominator
}

/**
 * Smooth spatial immersion factor [0, 1] as the magnet enters and exits the pipe.
 */
private fun pipeImmersionFactor(yM: Double): Double {
    val edgeBlend = 0.045
    val topSmooth = ((yM + edgeBlend) / (2.0 * edgeBlend)).coerceIn(0.0, 1.0)
    val botSmooth = ((PIPE_LENGTH_M + edgeBlend - yM) / (2.0 * edgeBlend)).coerceIn(0.0, 1.0)
    return topSmooth * botSmooth
}

private fun formatSciConductivity(sigma: Double): String {
    return if (sigma <= 0.0) {
        "0 S/m"
    } else {
        val scaled = ((sigma / 1e7) * 100.0).roundToInt() / 100.0
        "$scaled×10⁷ S/m"
    }
}

private fun formatTwoDecimals(value: Double): String {
    val scaled = (value * 100.0).roundToInt() / 100.0
    return "$scaled"
}

@Composable
fun EddyCurrentBrakingExperiment(
    modifier: Modifier = Modifier
) {
    // Interactive physics controls
    var materialIndex by remember { mutableStateOf(3) } // Default: Copper
    var dipoleMoment by remember { mutableStateOf(2.0f) } // A·m²
    var wallThicknessMm by remember { mutableStateOf(2.5f) } // mm
    var isRunning by remember { mutableStateOf(true) }
    var isDraggingMagnet by remember { mutableStateOf(false) }

    // Dynamic physics state for main (conductive) magnet & reference (free-fall) magnet
    var magnetYM by remember { mutableStateOf(ENTRY_Y_M) }
    var magnetVMps by remember { mutableStateOf(0.0) }
    var refYM by remember { mutableStateOf(ENTRY_Y_M) }
    var refVMps by remember { mutableStateOf(0.0) }
    var elapsedSec by remember { mutableStateOf(0.0) }
    var totalJouleEnergyJ by remember { mutableStateOf(0.0) }
    var eddyAnimPhase by remember { mutableStateOf(0f) }

    // Velocity history for mini-oscilloscope (normalized 0..5 m/s)
    val velHistory = remember { mutableStateListOf<Pair<Float, Float>>() }
    // Thermal wall heat map (24 vertical bins along the pipe)
    val wallHeatBins = remember { mutableStateListOf<Float>().apply { repeat(24) { add(0f) } } }

    val material = PIPE_MATERIALS[materialIndex]
    val dampingB = remember(dipoleMoment, materialIndex, wallThicknessMm) {
        computeEddyDampingCoeff(
            dipoleMomentAm2 = dipoleMoment.toDouble(),
            conductivitySm = material.conductivitySm,
            wallThicknessMm = wallThicknessMm.toDouble()
        )
    }

    val weightN = MAGNET_MASS_KG * GRAVITY
    val terminalVelMps = if (dampingB > 1e-6) weightN / dampingB else Double.POSITIVE_INFINITY
    val currentImmersion = pipeImmersionFactor(magnetYM)
    val effectiveB = dampingB * currentImmersion
    val currentBrakingForceN = effectiveB * abs(magnetVMps)
    val currentJoulePowerW = effectiveB * magnetVMps * magnetVMps

    fun dropFromTop() {
        magnetYM = ENTRY_Y_M
        magnetVMps = 0.0
        refYM = ENTRY_Y_M
        refVMps = 0.0
        elapsedSec = 0.0
        totalJouleEnergyJ = 0.0
        velHistory.clear()
        for (i in wallHeatBins.indices) wallHeatBins[i] = 0f
    }

    // High-precision 60-120 FPS physics integration loop
    LaunchedEffect(isRunning, materialIndex, dipoleMoment, wallThicknessMm, isDraggingMagnet) {
        var lastFrameNanos = 0L
        var autoResetTimer = 0.0
        var sampleAccum = 0.0

        while (true) {
            withFrameNanos { frameNanos ->
                if (lastFrameNanos == 0L) {
                    lastFrameNanos = frameNanos
                    return@withFrameNanos
                }
                val dt = ((frameNanos - lastFrameNanos) * 1e-9).coerceIn(0.0, 0.033)
                lastFrameNanos = frameNanos

                // Cool down thermal wall glow gradually
                for (i in wallHeatBins.indices) {
                    if (wallHeatBins[i] > 0.001f) {
                        wallHeatBins[i] = (wallHeatBins[i] - (dt * 0.22).toFloat()).coerceAtLeast(0f)
                    }
                }

                if (!isRunning) return@withFrameNanos

                // Advance swirling eddy current visual phase proportional to speed & conductivity
                val swirlRate = if (material.conductivitySm > 0.0) {
                    (abs(magnetVMps) * 14.0 + 1.2).coerceAtMost(24.0)
                } else {
                    0.0
                }
                eddyAnimPhase = (eddyAnimPhase + (dt * swirlRate).toFloat()) % (2f * PI.toFloat())

                if (!isDraggingMagnet) {
                    // Substep RK2 / semi-implicit Euler for stiff magnetic damping stability
                    val substeps = 12
                    val subDt = dt / substeps
                    for (s in 0 until substeps) {
                        if (magnetYM < EXIT_Y_M) {
                            val immersion = pipeImmersionFactor(magnetYM)
                            val bEff = dampingB * immersion
                            // 1. Lenz's Law magnetic braking drag force F_eddy = b * v
                            val fEddy = bEff * magnetVMps
                            // 2. Newton's 2nd Law: m * dv/dt = m * g - b * v
                            val accel = (weightN - fEddy) / MAGNET_MASS_KG
                            magnetVMps += accel * subDt
                            magnetYM += magnetVMps * subDt
                            // 3. Ohmic Joule heating dissipation: dQ = b * v^2 * dt
                            val pJoule = bEff * magnetVMps * magnetVMps
                            totalJouleEnergyJ += pJoule * subDt

                            // Deposit local heat into pipe wall bin
                            if (magnetYM in 0.0..PIPE_LENGTH_M && pJoule > 0.002) {
                                val bin = ((magnetYM / PIPE_LENGTH_M) * wallHeatBins.size)
                                    .toInt()
                                    .coerceIn(0, wallHeatBins.lastIndex)
                                wallHeatBins[bin] = (wallHeatBins[bin] + (pJoule * subDt * 6.5).toFloat())
                                    .coerceAtMost(1f)
                            }
                        } else {
                            magnetYM = EXIT_Y_M
                            magnetVMps = 0.0
                        }

                        // Reference free-fall magnet (no eddy currents)
                        if (refYM < EXIT_Y_M) {
                            refVMps += GRAVITY * subDt
                            refYM += refVMps * subDt
                        } else {
                            refYM = EXIT_Y_M
                            refVMps = 0.0
                        }
                    }

                    if (magnetYM < EXIT_Y_M) {
                        elapsedSec += dt
                        autoResetTimer = 0.0
                        sampleAccum += dt
                        if (sampleAccum >= 0.04) {
                            sampleAccum = 0.0
                            velHistory.add(magnetVMps.toFloat() to refVMps.toFloat())
                            if (velHistory.size > 90) velHistory.removeAt(0)
                        }
                    } else {
                        autoResetTimer += dt
                        if (autoResetTimer > 1.8) {
                            autoResetTimer = 0.0
                            dropFromTop()
                        }
                    }
                }
            }
        }
    }

    ResponsiveExperimentContainer(
        modifier = modifier,
        instructions = "👉 Drag the magnet inside the pipe to feel Lenz's Law resistance, or tap to drop both magnets!",
        canvasContent = {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { isDraggingMagnet = true },
                            onDragEnd = { isDraggingMagnet = false },
                            onDragCancel = { isDraggingMagnet = false }
                        ) { change, dragAmount ->
                            change.consume()
                            val pipeTopPx = size.height * 0.14f
                            val pipeBotPx = size.height * 0.62f
                            val pipeSpanPx = (pipeBotPx - pipeTopPx).coerceAtLeast(1f)
                            val dyM = (dragAmount.y / pipeSpanPx) * PIPE_LENGTH_M
                            magnetYM = (magnetYM + dyM).coerceIn(ENTRY_Y_M, EXIT_Y_M)
                            magnetVMps = (dyM / 0.016).coerceIn(-4.5, 4.5)
                            if (magnetYM in 0.0..PIPE_LENGTH_M && dampingB > 0.0) {
                                val bin = ((magnetYM / PIPE_LENGTH_M) * wallHeatBins.size)
                                    .toInt()
                                    .coerceIn(0, wallHeatBins.lastIndex)
                                wallHeatBins[bin] = (wallHeatBins[bin] + (abs(magnetVMps) * 0.06).toFloat())
                                    .coerceAtMost(1f)
                            }
                        }
                    }
                    .pointerInput(Unit) {
                        detectTapGestures {
                            dropFromTop()
                        }
                    }
            ) {
                val w = size.width
                val h = size.height

                // Elevated canvas origin: keep bottom ~35% clear for controls deck
                val pipeTopY = h * 0.14f
                val pipeBotY = h * 0.61f
                val pipeHeightPx = pipeBotY - pipeTopY

                val mainPipeX = w * 0.30f
                val refPipeX = w * 0.56f
                val pipeInnerHalfW = (min(w * 0.065f, h * 0.055f)).coerceIn(18.dp.toPx(), 32.dp.toPx())
                val wallPx = (3.5f + wallThicknessMm * 2.2f).dp.toPx()

                fun yMetersToPx(yM: Double): Float {
                    return pipeTopY + (yM / PIPE_LENGTH_M).toFloat() * pipeHeightPx
                }

                // 1. Scientific subtle background grid
                drawLabGrid(w, h)

                // 2. Reference Free-Fall Tube (Non-conductive Glass / Acrylic)
                drawReferenceTube(
                    centerX = refPipeX,
                    topY = pipeTopY,
                    botY = pipeBotY,
                    innerHalfW = pipeInnerHalfW * 0.85f,
                    magnetY = yMetersToPx(refYM),
                    magnetHalfH = pipeInnerHalfW * 0.85f
                )

                // 3. Main Conductive Pipe Cutaway + Joule Thermal Wall Glow
                drawConductivePipe(
                    centerX = mainPipeX,
                    topY = pipeTopY,
                    botY = pipeBotY,
                    innerHalfW = pipeInnerHalfW,
                    wallPx = wallPx,
                    material = material,
                    wallHeatBins = wallHeatBins
                )

                val mainMagnetY = yMetersToPx(magnetYM)
                val magnetHalfH = pipeInnerHalfW * 0.92f
                val magnetHalfW = pipeInnerHalfW * 0.66f

                // 4. Magnetic Dipole Field Lines (B-field piercing the pipe walls)
                drawDipoleFieldLines(
                    center = Offset(mainPipeX, mainMagnetY),
                    dipoleMoment = dipoleMoment,
                    scale = pipeInnerHalfW * 1.15f
                )

                // 5. Induced Counter-Rotating Eddy Current Rings (Above & Below Magnet)
                val eddyStrength = if (material.conductivitySm > 0.0) {
                    ((currentBrakingForceN / weightN) * 0.85 + abs(magnetVMps) * 0.25).toFloat().coerceIn(0f, 1.35f)
                } else {
                    0f
                }
                if (eddyStrength > 0.04f && currentImmersion > 0.05) {
                    drawEddyCurrentRings(
                        centerX = mainPipeX,
                        magnetY = mainMagnetY,
                        pipeTopY = pipeTopY,
                        pipeBotY = pipeBotY,
                        ringRadiusX = pipeInnerHalfW + wallPx * 0.45f,
                        strength = eddyStrength * currentImmersion.toFloat(),
                        phase = eddyAnimPhase,
                        movingDown = magnetVMps >= 0.0
                    )
                }

                // 6. Falling Neodymium Dipole Magnet (N / S)
                drawNeodymiumMagnet(
                    center = Offset(mainPipeX, mainMagnetY),
                    halfW = magnetHalfW,
                    halfH = magnetHalfH
                )

                // 7. Live Force Vectors: Gravity (mg) vs Lenz Braking Force (F_eddy)
                drawForceVectors(
                    magnetCenter = Offset(mainPipeX, mainMagnetY),
                    magnetHalfW = magnetHalfW,
                    weightN = weightN,
                    brakingForceN = currentBrakingForceN,
                    movingDown = magnetVMps >= 0.0
                )

                // 8. Catch Pad at Bottom of Tubes
                val catchY = yMetersToPx(EXIT_Y_M) + magnetHalfH + 4.dp.toPx()
                drawRoundRect(
                    color = ScienceDarkSurfaceVariant.copy(alpha = 0.85f),
                    topLeft = Offset(mainPipeX - pipeInnerHalfW - wallPx - 8.dp.toPx(), catchY),
                    size = Size((refPipeX - mainPipeX) + (pipeInnerHalfW + wallPx) * 2f + 16.dp.toPx(), 6.dp.toPx()),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )

                // 9. Compact Live Velocity vs Time Mini-Plot (Upper Right)
                val plotLeft = w * 0.70f
                val plotRight = w * 0.95f
                val plotTop = h * 0.17f
                val plotBot = h * 0.43f
                if (plotRight - plotLeft > 56.dp.toPx()) {
                    drawVelocityPlot(
                        left = plotLeft,
                        top = plotTop,
                        right = plotRight,
                        bottom = plotBot,
                        history = velHistory,
                        terminalVelMps = terminalVelMps,
                        accentColor = material.accentColor
                    )
                }
            }
        },
        hudContent = {
            val vtLabel = if (terminalVelMps.isFinite()) {
                "${formatTwoDecimals(terminalVelMps)} m/s"
            } else {
                "∞ (Free Fall)"
            }
            ExperimentHudCard(
                modifier = Modifier.fillMaxWidth(),
                title = "Day 50: Eddy Current Braking",
                backgroundColor = Color.Transparent,
                items = listOf(
                    "Pipe σ" to "${material.label} (${formatSciConductivity(material.conductivitySm)})",
                    "Speed / v_t" to "${formatTwoDecimals(abs(magnetVMps))} / $vtLabel",
                    "F_eddy / mg" to "${formatTwoDecimals(currentBrakingForceN)} / ${formatTwoDecimals(weightN)} N",
                    "Joule Power" to "${formatTwoDecimals(currentJoulePowerW * 1000.0)} mW  (${formatTwoDecimals(totalJouleEnergyJ * 1000.0)} mJ)"
                )
            )
        },
        controlsContent = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Row 1: Compact Pipe Conductivity Material Presets
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    PIPE_MATERIALS.forEachIndexed { idx, mat ->
                        val isSelected = idx == materialIndex
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (isSelected) mat.accentColor.copy(alpha = 0.25f)
                                    else ScienceDarkSurfaceVariant.copy(alpha = 0.7f)
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (isSelected) mat.accentColor else ScienceBorder.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable {
                                    materialIndex = idx
                                    dropFromTop()
                                }
                                .padding(vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = mat.label,
                                fontSize = 9.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) Color.White else TextSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Row 2: Paired Dipole Moment & Pipe Wall Thickness Sliders
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PhysicsSliderControl(
                        modifier = Modifier.weight(1f),
                        title = "Magnet m_d",
                        value = dipoleMoment,
                        range = 0.5f..4.0f,
                        valueDisplay = "${((dipoleMoment * 10f).roundToInt() / 10f)} A·m²",
                        accentColor = CyanNeon,
                        onValueChange = { dipoleMoment = it }
                    )
                    PhysicsSliderControl(
                        modifier = Modifier.weight(1f),
                        title = "Wall d",
                        value = wallThicknessMm,
                        range = 0.5f..5.0f,
                        valueDisplay = "${((wallThicknessMm * 10f).roundToInt() / 10f)} mm",
                        accentColor = AmberVibrant,
                        onValueChange = { wallThicknessMm = it }
                    )
                }

                // Row 3: Compact Action Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { dropFromTop() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldNeon.copy(alpha = 0.22f),
                            contentColor = EmeraldNeon
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(1.05f)
                            .height(34.dp)
                    ) {
                        Text(
                            text = "⬇ Drop Race",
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
                            .weight(0.85f)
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
                            materialIndex = 3
                            dipoleMoment = 2.0f
                            wallThicknessMm = 2.5f
                            isRunning = true
                            dropFromTop()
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

private fun DrawScope.drawLabGrid(w: Float, h: Float) {
    val gridSpacing = 36.dp.toPx()
    var gx = 0f
    while (gx < w) {
        drawLine(
            color = ScienceBorder.copy(alpha = 0.18f),
            start = Offset(gx, 0f),
            end = Offset(gx, h),
            strokeWidth = 0.7f
        )
        gx += gridSpacing
    }
    var gy = 0f
    while (gy < h) {
        drawLine(
            color = ScienceBorder.copy(alpha = 0.18f),
            start = Offset(0f, gy),
            end = Offset(w, gy),
            strokeWidth = 0.7f
        )
        gy += gridSpacing
    }
}

private fun DrawScope.drawConductivePipe(
    centerX: Float,
    topY: Float,
    botY: Float,
    innerHalfW: Float,
    wallPx: Float,
    material: PipeMaterial,
    wallHeatBins: List<Float>
) {
    val pipeH = botY - topY

    // Inner bore translucent dark cylinder
    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                material.wallColorDark.copy(alpha = 0.25f),
                ScienceDarkBg.copy(alpha = 0.45f),
                material.wallColorDark.copy(alpha = 0.25f)
            ),
            startX = centerX - innerHalfW,
            endX = centerX + innerHalfW
        ),
        topLeft = Offset(centerX - innerHalfW, topY),
        size = Size(innerHalfW * 2f, pipeH)
    )

    // Left cutaway pipe wall
    val leftWallX = centerX - innerHalfW - wallPx
    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(material.wallColorDark, material.wallColorLight, material.wallColorDark),
            startX = leftWallX,
            endX = leftWallX + wallPx
        ),
        topLeft = Offset(leftWallX, topY),
        size = Size(wallPx, pipeH)
    )

    // Right cutaway pipe wall
    val rightWallX = centerX + innerHalfW
    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(material.wallColorDark, material.wallColorLight, material.wallColorDark),
            startX = rightWallX,
            endX = rightWallX + wallPx
        ),
        topLeft = Offset(rightWallX, topY),
        size = Size(wallPx, pipeH)
    )

    // Ohmic Joule heat glow deposited in pipe walls
    val binH = pipeH / wallHeatBins.size
    wallHeatBins.forEachIndexed { idx, heat ->
        if (heat > 0.02f) {
            val y = topY + idx * binH
            val heatColor = CoralNeon.copy(alpha = (heat * 0.55f).coerceIn(0f, 0.55f))
            drawRect(color = heatColor, topLeft = Offset(leftWallX, y), size = Size(wallPx, binH + 1f))
            drawRect(color = heatColor, topLeft = Offset(rightWallX, y), size = Size(wallPx, binH + 1f))
        }
    }

    // Crisp rim ellipses at top & bottom of pipe
    val outerHalfW = innerHalfW + wallPx
    drawOval(
        color = material.wallColorLight.copy(alpha = 0.85f),
        topLeft = Offset(centerX - outerHalfW, topY - 5.dp.toPx()),
        size = Size(outerHalfW * 2f, 10.dp.toPx()),
        style = Stroke(width = 1.6.dp.toPx())
    )
    drawOval(
        color = material.wallColorLight.copy(alpha = 0.55f),
        topLeft = Offset(centerX - outerHalfW, botY - 5.dp.toPx()),
        size = Size(outerHalfW * 2f, 10.dp.toPx()),
        style = Stroke(width = 1.4.dp.toPx())
    )
}

private fun DrawScope.drawReferenceTube(
    centerX: Float,
    topY: Float,
    botY: Float,
    innerHalfW: Float,
    magnetY: Float,
    magnetHalfH: Float
) {
    val pipeH = botY - topY
    val wallStroke = 1.4.dp.toPx()

    // Translucent glass/acrylic reference tube
    drawRect(
        color = Color(0x14FFFFFF),
        topLeft = Offset(centerX - innerHalfW, topY),
        size = Size(innerHalfW * 2f, pipeH)
    )
    drawLine(
        color = Color(0x55B3E5FC),
        start = Offset(centerX - innerHalfW, topY),
        end = Offset(centerX - innerHalfW, botY),
        strokeWidth = wallStroke,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
    )
    drawLine(
        color = Color(0x55B3E5FC),
        start = Offset(centerX + innerHalfW, topY),
        end = Offset(centerX + innerHalfW, botY),
        strokeWidth = wallStroke,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
    )

    // Ghost reference magnet falling in pure free-fall (g = 9.81 m/s²)
    val halfW = innerHalfW * 0.62f
    drawRoundRect(
        color = CoralNeon.copy(alpha = 0.45f),
        topLeft = Offset(centerX - halfW, magnetY - magnetHalfH),
        size = Size(halfW * 2f, magnetHalfH),
        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
    )
    drawRoundRect(
        color = CyanNeon.copy(alpha = 0.45f),
        topLeft = Offset(centerX - halfW, magnetY),
        size = Size(halfW * 2f, magnetHalfH),
        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
    )
    drawRoundRect(
        color = Color.White.copy(alpha = 0.4f),
        topLeft = Offset(centerX - halfW, magnetY - magnetHalfH),
        size = Size(halfW * 2f, magnetHalfH * 2f),
        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
        style = Stroke(width = 1.dp.toPx())
    )
}

private fun DrawScope.drawDipoleFieldLines(
    center: Offset,
    dipoleMoment: Float,
    scale: Float
) {
    val alpha = (0.22f + dipoleMoment * 0.11f).coerceIn(0.22f, 0.62f)
    val loopScales = listOf(1.1f, 1.65f, 2.2f)

    loopScales.forEach { s ->
        val rx = scale * s
        val ry = scale * (0.75f + s * 0.55f)
        for (side in listOf(-1f, 1f)) {
            val path = Path().apply {
                moveTo(center.x, center.y - scale * 0.55f)
                cubicTo(
                    center.x + side * rx, center.y - ry,
                    center.x + side * rx, center.y + ry,
                    center.x, center.y + scale * 0.55f
                )
            }
            drawPath(
                path = path,
                color = CyanNeon.copy(alpha = alpha * (1.25f - s * 0.35f)),
                style = Stroke(
                    width = 1.2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f))
                )
            )
        }
    }
}

private fun DrawScope.drawEddyCurrentRings(
    centerX: Float,
    magnetY: Float,
    pipeTopY: Float,
    pipeBotY: Float,
    ringRadiusX: Float,
    strength: Float,
    phase: Float,
    movingDown: Boolean
) {
    val ringOffsets = listOf(-46f, -26f, 26f, 46f)
    val ringRy = 8.dp.toPx()

    ringOffsets.forEach { offsetPx ->
        val ryPos = magnetY + offsetPx
        if (ryPos in (pipeTopY + 6f)..(pipeBotY - 6f)) {
            val isBelow = offsetPx > 0f
            // Below magnet: opposing (repulsive) eddy current; Above magnet: attracting eddy current
            val ringColor = if (isBelow) EmeraldNeon else AmberVibrant
            val distFactor = if (abs(offsetPx) < 35f) 1.0f else 0.55f
            val alpha = (strength * distFactor).coerceIn(0.12f, 0.92f)
            val direction = if (isBelow == movingDown) 1f else -1f

            // Glowing swirl halo
            drawOval(
                color = ringColor.copy(alpha = alpha * 0.28f),
                topLeft = Offset(centerX - ringRadiusX, ryPos - ringRy),
                size = Size(ringRadiusX * 2f, ringRy * 2f),
                style = Stroke(width = 5.dp.toPx())
            )
            // Animated dashed eddy current loop
            drawOval(
                color = ringColor.copy(alpha = alpha),
                topLeft = Offset(centerX - ringRadiusX, ryPos - ringRy),
                size = Size(ringRadiusX * 2f, ringRy * 2f),
                style = Stroke(
                    width = 2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(
                        intervals = floatArrayOf(12f, 8f),
                        phase = direction * phase * 18f
                    )
                )
            )

            // Moving current charge carrier dots orbiting the eddy ring
            for (k in 0 until 3) {
                val theta = direction * phase + k * (2f * PI.toFloat() / 3f)
                val px = centerX + cos(theta) * ringRadiusX
                val py = ryPos + sin(theta) * ringRy
                drawCircle(
                    color = Color.White.copy(alpha = alpha),
                    radius = 2.4.dp.toPx(),
                    center = Offset(px, py)
                )
            }
        }
    }
}

private fun DrawScope.drawNeodymiumMagnet(
    center: Offset,
    halfW: Float,
    halfH: Float
) {
    // North pole (top half - CoralNeon)
    drawRoundRect(
        brush = Brush.horizontalGradient(
            colors = listOf(Color(0xFFB71C1C), CoralNeon, Color(0xFFFF8A80)),
            startX = center.x - halfW,
            endX = center.x + halfW
        ),
        topLeft = Offset(center.x - halfW, center.y - halfH),
        size = Size(halfW * 2f, halfH + 2f),
        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
    )

    // South pole (bottom half - CyanNeon)
    drawRoundRect(
        brush = Brush.horizontalGradient(
            colors = listOf(Color(0xFF006064), CyanNeon, Color(0xFF80DEEA)),
            startX = center.x - halfW,
            endX = center.x + halfW
        ),
        topLeft = Offset(center.x - halfW, center.y),
        size = Size(halfW * 2f, halfH),
        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
    )

    // Equatorial seam & metallic border
    drawLine(
        color = Color.White.copy(alpha = 0.85f),
        start = Offset(center.x - halfW, center.y),
        end = Offset(center.x + halfW, center.y),
        strokeWidth = 1.5.dp.toPx()
    )
    drawRoundRect(
        color = Color.White.copy(alpha = 0.75f),
        topLeft = Offset(center.x - halfW, center.y - halfH),
        size = Size(halfW * 2f, halfH * 2f),
        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
        style = Stroke(width = 1.3.dp.toPx())
    )
}

private fun DrawScope.drawForceVectors(
    magnetCenter: Offset,
    magnetHalfW: Float,
    weightN: Double,
    brakingForceN: Double,
    movingDown: Boolean
) {
    val maxVecLen = 42.dp.toPx()
    val vecX = magnetCenter.x - magnetHalfW - 22.dp.toPx()

    // Downward Gravity vector (mg) in AmberVibrant
    drawVerticalArrow(
        start = Offset(vecX, magnetCenter.y),
        end = Offset(vecX, magnetCenter.y + maxVecLen * 0.78f),
        color = AmberVibrant
    )

    // Opposing Lenz Braking Force vector (F_eddy) in EmeraldNeon
    val ratio = (brakingForceN / weightN).toFloat().coerceIn(0f, 1.35f)
    if (ratio > 0.04f) {
        val len = maxVecLen * 0.78f * ratio
        val dir = if (movingDown) -1f else 1f
        drawVerticalArrow(
            start = Offset(vecX, magnetCenter.y),
            end = Offset(vecX, magnetCenter.y + dir * len),
            color = EmeraldNeon
        )
    }
}

private fun DrawScope.drawVerticalArrow(
    start: Offset,
    end: Offset,
    color: Color
) {
    drawLine(
        color = color,
        start = start,
        end = end,
        strokeWidth = 2.4.dp.toPx(),
        cap = StrokeCap.Round
    )
    val dir = if (end.y >= start.y) 1f else -1f
    val head = 5.5.dp.toPx()
    val path = Path().apply {
        moveTo(end.x, end.y)
        lineTo(end.x - head * 0.7f, end.y - dir * head)
        lineTo(end.x + head * 0.7f, end.y - dir * head)
        close()
    }
    drawPath(path, color)
}

private fun DrawScope.drawVelocityPlot(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    history: List<Pair<Float, Float>>,
    terminalVelMps: Double,
    accentColor: Color
) {
    val plotW = right - left
    val plotH = bottom - top

    // Subtle transparent frame
    drawRoundRect(
        color = ScienceDarkSurface.copy(alpha = 0.35f),
        topLeft = Offset(left, top),
        size = Size(plotW, plotH),
        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
    )
    drawRoundRect(
        color = ScienceBorder.copy(alpha = 0.45f),
        topLeft = Offset(left, top),
        size = Size(plotW, plotH),
        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
        style = Stroke(width = 1.dp.toPx())
    )

    val maxV = 4.5f

    // Terminal velocity dashed reference line
    if (terminalVelMps.isFinite() && terminalVelMps in 0.02..maxV.toDouble()) {
        val vtY = bottom - (terminalVelMps.toFloat() / maxV) * (plotH - 8.dp.toPx()) - 4.dp.toPx()
        drawLine(
            color = EmeraldNeon.copy(alpha = 0.7f),
            start = Offset(left + 4f, vtY),
            end = Offset(right - 4f, vtY),
            strokeWidth = 1.2.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f))
        )
    }

    if (history.size < 2) return

    val mainPath = Path()
    val refPath = Path()
    history.forEachIndexed { i, (vMain, vRef) ->
        val x = left + 4f + (i.toFloat() / (history.size - 1)) * (plotW - 8f)
        val yMain = bottom - 4f - (abs(vMain) / maxV).coerceIn(0f, 1f) * (plotH - 8f)
        val yRef = bottom - 4f - (abs(vRef) / maxV).coerceIn(0f, 1f) * (plotH - 8f)
        if (i == 0) {
            mainPath.moveTo(x, yMain)
            refPath.moveTo(x, yRef)
        } else {
            mainPath.lineTo(x, yMain)
            refPath.lineTo(x, yRef)
        }
    }

    // Free-fall reference curve (dashed light blue)
    drawPath(
        path = refPath,
        color = Color(0x8881D4FA),
        style = Stroke(
            width = 1.4.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f))
        )
    )
    // Eddy-braked velocity curve (solid neon)
    drawPath(
        path = mainPath,
        color = accentColor,
        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}
