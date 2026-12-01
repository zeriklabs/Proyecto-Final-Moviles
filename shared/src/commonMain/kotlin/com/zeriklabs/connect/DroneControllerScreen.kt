package com.zeriklabs.connect

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.painterResource
import connect.shared.generated.resources.Res
import connect.shared.generated.resources.ic_logo

// --- Colors from the design ---
val BgColor = Color(0xFF090A0F)
val CardBg = Color(0xFF151720)
val CardBorder = Color(0xFF232635)
val PurpleGradient = Brush.horizontalGradient(listOf(Color(0xFF8B3CFF), Color(0xFF5120F0)))
val PurpleDarkGradient = Brush.verticalGradient(listOf(Color(0xFF382070), Color(0xFF1B1140)))
val GreenActive = Color(0xFF00F2FE)
val RedActive = Color(0xFFFF3B30)
val TextGray = Color(0xFFA0A5BD)

enum class Gear { DRIVE, PARK, REVERSE }
enum class DPadDir { NONE, UP, DOWN, LEFT, RIGHT, CENTER }
enum class DriveMode { ECO, NORMAL, SPORT }

data class AppSettings(
    val cameraIp: String = "192.168.4.1",
    val gyroSensitivity: Float = 0.7f,
    val minObstacleDistance: Float = 30f,
    val hapticFeedback: Boolean = true,
    val invertSteering: Boolean = false,
    val lastConnectedAddress: String = ""
)

@Composable
fun FullscreenFpvView(
    cameraIp: String = "192.168.4.1",
    isRecording: Boolean = false,
    recordTimeText: String = "REC 00:00",
    showShutterFlash: Boolean = false,
    connectionState: BluetoothConnectionState = BluetoothConnectionState.DISCONNECTED,
    gyroEnabled: Boolean = false,
    currentGear: Gear = Gear.PARK,
    rollAngle: Float = 0f,
    currentSpeed: Float = 0f,
    tripDistanceMeters: Float = 0f,
    signalLatencyMs: Int = 38,
    driveMode: DriveMode = DriveMode.SPORT,
    onDriveModeSelect: (DriveMode) -> Unit = {},
    onGyroToggle: (Boolean) -> Unit = {},
    onGearSelect: (Gear) -> Unit = {},
    onDirectionChange: (DPadDir) -> Unit = {},
    onEmergencyStop: () -> Unit = {},
    onRecordToggle: () -> Unit = {},
    onPhotoCapture: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onExitFpv: () -> Unit = {}
) {
    val isConnected = connectionState == BluetoothConnectionState.CONNECTED
    var retryTrigger by remember { mutableStateOf(0) }

    val cleanIp = cameraIp.trim()
    val fullStreamUrl = if (cleanIp.startsWith("http")) {
        val separator = if (cleanIp.contains("?")) "&" else "?"
        "$cleanIp${separator}retry=$retryTrigger"
    } else {
        "http://$cleanIp/?retry=$retryTrigger"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF06070B))
    ) {
        // 1. Capa de fondo: Stream de cámara a pantalla completa o estado desconectado
        if (isConnected) {
            CameraStreamPlayer(
                streamUrl = fullStreamUrl,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color(0xFF131524), Color(0xFF07080D))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xCC11131E))
                        .border(1.dp, CardBorder, RoundedCornerShape(20.dp))
                        .padding(horizontal = 28.dp, vertical = 22.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1B1E2E))
                            .border(1.dp, CardBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VideocamOff,
                            contentDescription = null,
                            tint = TextGray,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Text(
                        text = if (connectionState == BluetoothConnectionState.CONNECTING) {
                            "Conectando al vehículo..."
                        } else {
                            "Cámara FPV No Disponible"
                        },
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = "Conecta el vehículo y únete al Wi-Fi del ESP32 ($cameraIp)",
                        color = TextGray,
                        fontSize = 12.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(0xFF1D1633))
                            .border(1.dp, Color(0xFF8B3CFF).copy(alpha = 0.7f), RoundedCornerShape(20.dp))
                            .clickable {
                                retryTrigger++
                                onSettingsClick()
                            }
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = Color(0xFF9B65FF),
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Conectar / Reintentar",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // 2. Viñetas sutiles superior e inferior para legibilidad del HUD
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(88.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xCC06070B), Color.Transparent)
                    )
                )
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(120.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color(0xD906070B))
                    )
                )
        )

        // 3. Retícula FPV y Horizonte Artificial Táctico
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                .padding(horizontal = 22.dp, vertical = 62.dp)
        ) {
            val lineLen = 20.dp.toPx()
            val strokeW = 2.dp.toPx()
            val bracketColor = Color(0xFF8B3CFF).copy(alpha = if (isConnected) 0.65f else 0.35f)

            // Esquinas del visor FPV
            drawLine(bracketColor, Offset(0f, 0f), Offset(lineLen, 0f), strokeW)
            drawLine(bracketColor, Offset(0f, 0f), Offset(0f, lineLen), strokeW)

            drawLine(bracketColor, Offset(size.width, 0f), Offset(size.width - lineLen, 0f), strokeW)
            drawLine(bracketColor, Offset(size.width, 0f), Offset(size.width, lineLen), strokeW)

            drawLine(bracketColor, Offset(0f, size.height), Offset(lineLen, size.height), strokeW)
            drawLine(bracketColor, Offset(0f, size.height), Offset(0f, size.height - lineLen), strokeW)

            drawLine(bracketColor, Offset(size.width, size.height), Offset(size.width - lineLen, size.height), strokeW)
            drawLine(bracketColor, Offset(size.width, size.height), Offset(size.width, size.height - lineLen), strokeW)

            // Mira central y horizonte artificial cuando la cámara está en vivo
            if (isConnected) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val horizonColor = Color.White.copy(alpha = 0.38f)
                val accentColor = GreenActive.copy(alpha = 0.55f)
                val wingStart = 18.dp.toPx()
                val wingEnd = 52.dp.toPx()
                val tickLen = 6.dp.toPx()

                rotate(degrees = if (gyroEnabled) rollAngle.coerceIn(-45f, 45f) else 0f, pivot = center) {
                    // Ala izquierda del horizonte
                    drawLine(
                        color = horizonColor,
                        start = Offset(center.x - wingEnd, center.y),
                        end = Offset(center.x - wingStart, center.y),
                        strokeWidth = 1.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = horizonColor,
                        start = Offset(center.x - wingStart, center.y),
                        end = Offset(center.x - wingStart, center.y + tickLen),
                        strokeWidth = 1.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    // Ala derecha del horizonte
                    drawLine(
                        color = horizonColor,
                        start = Offset(center.x + wingStart, center.y),
                        end = Offset(center.x + wingEnd, center.y),
                        strokeWidth = 1.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = horizonColor,
                        start = Offset(center.x + wingStart, center.y),
                        end = Offset(center.x + wingStart, center.y + tickLen),
                        strokeWidth = 1.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Punto central fijo
                drawCircle(
                    color = accentColor,
                    radius = 2.5.dp.toPx(),
                    center = center
                )
            }
        }

        // 4. Capa HUD Interactiva (Top Bar + Controles Flotantes + Telemetría Flotante)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // --- BARRA SUPERIOR FLOTANTE ---
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Izquierda: Ajustes, Estado EN VIVO, Grabación y Estado BT
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Image(
                        painter = painterResource(Res.drawable.ic_logo),
                        contentDescription = "Ajustes",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.5.dp, Color(0xFF8B3CFF), RoundedCornerShape(10.dp))
                            .clickable { onSettingsClick() }
                    )

                    // Píldora EN VIVO / OFFLINE
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .background(Color(0xA60B0D16), RoundedCornerShape(10.dp))
                            .border(
                                1.dp,
                                (if (isConnected) RedActive else TextGray).copy(alpha = 0.55f),
                                RoundedCornerShape(10.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (isConnected) RedActive else TextGray)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isConnected) "FPV EN VIVO" else "FPV OFFLINE",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }

                    // Píldora 720p
                    Box(
                        modifier = Modifier
                            .background(Color(0xA60B0D16), RoundedCornerShape(10.dp))
                            .border(1.dp, CardBorder.copy(alpha = 0.8f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Text("720p", color = TextGray, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }

                    if (isRecording && isConnected) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .background(RedActive, RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = recordTimeText,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }
                    }

                    // Indicador compacto Bluetooth (abre ajustes)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isConnected) Color(0x990D1F17) else Color(0xA60B0D16))
                            .border(
                                1.dp,
                                if (isConnected) GreenActive.copy(alpha = 0.5f) else CardBorder,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable { onSettingsClick() }
                            .padding(horizontal = 9.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = if (isConnected) Icons.Rounded.Bluetooth else Icons.Rounded.BluetoothDisabled,
                            contentDescription = "Bluetooth",
                            tint = if (isConnected) GreenActive else TextGray,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                // Derecha: Modos de Potencia, Grabar, Foto y Salir de FPV
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Selector compacto ECO / NOR / SPORT
                    Row(
                        modifier = Modifier
                            .background(Color(0xA60B0D16), RoundedCornerShape(10.dp))
                            .border(1.dp, CardBorder.copy(alpha = 0.8f), RoundedCornerShape(10.dp))
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DriveModeChip("ECO", isSelected = driveMode == DriveMode.ECO, activeColor = GreenActive) {
                            onDriveModeSelect(DriveMode.ECO)
                        }
                        DriveModeChip("NOR", isSelected = driveMode == DriveMode.NORMAL, activeColor = Color(0xFF8B3CFF)) {
                            onDriveModeSelect(DriveMode.NORMAL)
                        }
                        DriveModeChip("SPORT", isSelected = driveMode == DriveMode.SPORT, activeColor = RedActive) {
                            onDriveModeSelect(DriveMode.SPORT)
                        }
                    }

                    // Botón Grabar
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                when {
                                    isRecording -> RedActive
                                    isConnected -> Color(0xA60B0D16)
                                    else -> Color(0x660B0D16)
                                }
                            )
                            .border(
                                1.dp,
                                if (isRecording) RedActive else CardBorder.copy(alpha = if (isConnected) 0.9f else 0.4f),
                                RoundedCornerShape(10.dp)
                            )
                            .clickable(enabled = isConnected) { onRecordToggle() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FiberManualRecord,
                            contentDescription = "Grabar",
                            tint = if (isRecording) Color.White else if (isConnected) RedActive else Color.Gray,
                            modifier = Modifier.size(17.dp)
                        )
                    }

                    // Botón Foto
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isConnected) Color(0xA60B0D16) else Color(0x660B0D16))
                            .border(1.dp, CardBorder.copy(alpha = if (isConnected) 0.9f else 0.4f), RoundedCornerShape(10.dp))
                            .clickable(enabled = isConnected) { onPhotoCapture() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoCamera,
                            contentDescription = "Foto",
                            tint = if (isConnected) Color.White else Color.Gray,
                            modifier = Modifier.size(17.dp)
                        )
                    }

                    // Botón Salir de FPV (Desactivar Cámara)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .height(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(PurpleGradient)
                            .clickable { onExitFpv() }
                            .padding(horizontal = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FullscreenExit,
                            contentDescription = "Salir de FPV",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Salir FPV",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // --- CONTROLES FLOTANTES INFERIOR IZQUIERDA ---
            if (isConnected) {
                Column(
                    modifier = Modifier.align(Alignment.BottomStart),
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Selector rápido Manual / Giroscopio
                    Row(
                        modifier = Modifier
                            .background(Color(0xA60B0D16), RoundedCornerShape(10.dp))
                            .border(1.dp, CardBorder.copy(alpha = 0.8f), RoundedCornerShape(10.dp))
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FpvControlModeChip(
                            icon = Icons.Rounded.VideogameAsset,
                            label = "Manual",
                            isSelected = !gyroEnabled,
                            onClick = { if (gyroEnabled) onGyroToggle(false) }
                        )
                        FpvControlModeChip(
                            icon = Icons.Rounded.ScreenRotation,
                            label = "Giro",
                            isSelected = gyroEnabled,
                            onClick = { if (!gyroEnabled) onGyroToggle(true) }
                        )
                    }

                    if (!gyroEnabled) {
                        JoystickDPad(
                            modifier = Modifier.size(168.dp),
                            isOverlay = true,
                            onDirectionChange = onDirectionChange
                        )
                    } else {
                        FpvGyroIndicator(
                            rollAngle = rollAngle,
                            modifier = Modifier.size(144.dp)
                        )
                    }
                }
            } else {
                // Insignia compacta cuando está desconectado para no tapar el centro
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xA60B0D16))
                        .border(1.dp, CardBorder.copy(alpha = 0.8f), RoundedCornerShape(12.dp))
                        .clickable { onSettingsClick() }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BluetoothDisabled,
                        contentDescription = null,
                        tint = TextGray,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Controles bloqueados • Conectar BT",
                        color = TextGray,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // --- TELEMETRÍA Y ACCIONES RÁPIDAS INFERIOR DERECHA ---
            Column(
                modifier = Modifier.align(Alignment.BottomEnd),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isConnected) {
                    if (gyroEnabled) {
                        // Palanca de cambios ergonómica (pulgar derecho) en modo Giroscopio FPV
                        Row(
                            modifier = Modifier
                                .background(Color(0xB30B0D16), RoundedCornerShape(16.dp))
                                .border(1.dp, CardBorder.copy(alpha = 0.85f), RoundedCornerShape(16.dp))
                                .padding(6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            GearButton("P", isSelected = currentGear == Gear.PARK, color = RedActive) {
                                onGearSelect(Gear.PARK)
                            }
                            GearButton("D", isSelected = currentGear == Gear.DRIVE, color = GreenActive) {
                                onGearSelect(Gear.DRIVE)
                            }
                            GearButton("R", isSelected = currentGear == Gear.REVERSE, color = Color(0xFFFF9800)) {
                                onGearSelect(Gear.REVERSE)
                            }
                        }
                    } else {
                        // Botón rápido STOP de emergencia (pulgar derecho) en modo Manual FPV
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xB32B0E14))
                                .border(1.5.dp, RedActive.copy(alpha = 0.85f), RoundedCornerShape(14.dp))
                                .clickable { onEmergencyStop() }
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Stop,
                                contentDescription = "Parada de emergencia",
                                tint = RedActive,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "STOP",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Tira translúcida de Telemetría (Velocidad, Distancia, Señal)
                FpvTelemetryStrip(
                    isConnected = isConnected,
                    currentSpeed = currentSpeed,
                    tripDistanceMeters = tripDistanceMeters,
                    signalLatencyMs = signalLatencyMs
                )
            }
        }

        // 5. Destello de obturador al capturar fotografía
        if (showShutterFlash) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = 0.8f))
            )
        }
    }
}

@Composable
private fun FpvControlModeChip(
    icon: ImageVector,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (isSelected) Color(0xFF8B3CFF) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isSelected) Color.White else TextGray,
            modifier = Modifier.size(13.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            color = if (isSelected) Color.White else TextGray,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun FpvGyroIndicator(
    rollAngle: Float,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.aspectRatio(1f),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0x8025293A), Color(0x8C0E1019))
                    ),
                    CircleShape
                )
                .border(1.5.dp, CardBorder.copy(alpha = 0.85f), CircleShape)
        )

        Canvas(
            modifier = Modifier
                .fillMaxSize(0.84f)
                .graphicsLayer { rotationZ = rollAngle }
        ) {
            drawCircle(
                color = Color(0xFF8B3CFF).copy(alpha = 0.85f),
                style = Stroke(width = 5.dp.toPx())
            )
            drawLine(
                color = Color.White,
                start = Offset(size.width / 2, 0f),
                end = Offset(size.width / 2, 16.dp.toPx()),
                strokeWidth = 5.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = when {
                    rollAngle < -12f -> "◄ IZQ"
                    rollAngle > 12f -> "DER ►"
                    else -> "RECTO"
                },
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
            Text(
                text = "${rollAngle.toInt()}°",
                color = TextGray,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun FpvTelemetryStrip(
    isConnected: Boolean,
    currentSpeed: Float,
    tripDistanceMeters: Float,
    signalLatencyMs: Int
) {
    val speedDisplay = if (currentSpeed <= 0.05f || !isConnected) "0.0" else "${(currentSpeed * 10).toInt() / 10f}"
    val distDisplay = if (tripDistanceMeters < 1000f) {
        "${tripDistanceMeters.toInt()} m"
    } else {
        "${((tripDistanceMeters / 1000f) * 10).toInt() / 10f} km"
    }
    val signalText = if (isConnected) "$signalLatencyMs ms" else "---"

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .background(Color(0xB30B0D16), RoundedCornerShape(14.dp))
            .border(1.dp, CardBorder.copy(alpha = 0.85f), RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 9.dp)
    ) {
        // Velocidad
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.Speed,
                contentDescription = null,
                tint = Color(0xFF9B65FF),
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = "$speedDisplay m/s",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Box(modifier = Modifier.width(1.dp).height(16.dp).background(CardBorder))

        // Distancia
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.Navigation,
                contentDescription = null,
                tint = Color(0xFF9B65FF),
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = distDisplay,
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Box(modifier = Modifier.width(1.dp).height(16.dp).background(CardBorder))

        // Señal
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.SignalCellularAlt,
                contentDescription = null,
                tint = if (isConnected) GreenActive else TextGray,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = signalText,
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun ConnectionBadgeSwitch(
    connectionState: BluetoothConnectionState,
    onConnectClick: () -> Unit = {},
    onDisconnectClick: () -> Unit = {}
) {
    val isConnected = connectionState == BluetoothConnectionState.CONNECTED
    val isConnecting = connectionState == BluetoothConnectionState.CONNECTING

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .border(
                1.dp,
                if (isConnected) GreenActive.copy(alpha = 0.5f) else Color(0xFF33374A),
                CircleShape
            )
            .background(
                if (isConnected) Color(0xFF0D1F17) else Color(0xFF161823),
                CircleShape
            )
            .padding(start = 10.dp, end = 4.dp, top = 2.dp, bottom = 2.dp)
    ) {
        Icon(
            imageVector = if (isConnected) Icons.Rounded.Bluetooth else Icons.Rounded.BluetoothDisabled,
            contentDescription = null,
            tint = if (isConnected) GreenActive else TextGray,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = when (connectionState) {
                BluetoothConnectionState.CONNECTED -> "Conectado"
                BluetoothConnectionState.CONNECTING -> "Conectando..."
                BluetoothConnectionState.ERROR -> "Error BT"
                BluetoothConnectionState.DISCONNECTED -> "Desconectado"
            },
            color = if (isConnected) Color.White else TextGray,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.width(6.dp))
        Switch(
            checked = isConnected,
            enabled = !isConnecting,
            onCheckedChange = { checked ->
                if (checked) {
                    onConnectClick()
                } else {
                    onDisconnectClick()
                }
            },
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = GreenActive,
                uncheckedThumbColor = Color.Gray,
                uncheckedTrackColor = Color(0xFF232635)
            ),
            modifier = Modifier.scale(0.7f)
        )
    }
}

@Composable
fun DriveModeChip(
    text: String,
    isSelected: Boolean,
    activeColor: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (isSelected) activeColor else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (isSelected) Color.White else TextGray,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun TelemetryPanel(
    modifier: Modifier = Modifier,
    connectionState: BluetoothConnectionState = BluetoothConnectionState.DISCONNECTED,
    gyroEnabled: Boolean = false,
    rollAngle: Float = 0f,
    currentSpeed: Float = 0f,
    tripDistanceMeters: Float = 0f,
    signalLatencyMs: Int = 38,
    driveMode: DriveMode = DriveMode.SPORT,
    onDriveModeSelect: (DriveMode) -> Unit = {}
) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .background(CardBg, RoundedCornerShape(24.dp))
            .border(1.dp, CardBorder, RoundedCornerShape(24.dp))
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.TrendingUp, contentDescription = null, tint = Color(0xFF9B65FF))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Telemetría", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (gyroEnabled) {
                    val gyroDirectionText = when {
                        rollAngle < -12f -> "◄ IZQ"
                        rollAngle > 12f -> "DER ►"
                        else -> "▲ RECTO"
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .border(1.dp, Color(0xFF8B3CFF).copy(alpha = 0.5f), CircleShape)
                            .background(Color(0xFF1D1630), CircleShape)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Rounded.ScreenRotation, contentDescription = null, tint = Color(0xFF8B3CFF), modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(gyroDirectionText, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Selector de Modos de Potencia (ECO / NOR / SPORT)
                Row(
                    modifier = Modifier
                        .background(Color(0xFF0F111A), RoundedCornerShape(10.dp))
                        .border(1.dp, CardBorder, RoundedCornerShape(10.dp))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DriveModeChip("ECO", isSelected = driveMode == DriveMode.ECO, activeColor = GreenActive) {
                        onDriveModeSelect(DriveMode.ECO)
                    }
                    DriveModeChip("NOR", isSelected = driveMode == DriveMode.NORMAL, activeColor = Color(0xFF8B3CFF)) {
                        onDriveModeSelect(DriveMode.NORMAL)
                    }
                    DriveModeChip("SPORT", isSelected = driveMode == DriveMode.SPORT, activeColor = RedActive) {
                        onDriveModeSelect(DriveMode.SPORT)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1.3f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(16.dp))
                    .background(PurpleDarkGradient)
                    .border(1.dp, Color(0xFF4C2A99), RoundedCornerShape(16.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val path = androidx.compose.ui.graphics.Path().apply {
                        moveTo(0f, size.height * 0.7f)
                        quadraticTo(size.width * 0.25f, size.height * 0.6f, size.width * 0.5f, size.height * 0.8f)
                        quadraticTo(size.width * 0.75f, size.height * 1.0f, size.width, size.height * 0.7f)
                        lineTo(size.width, size.height)
                        lineTo(0f, size.height)
                        close()
                    }
                    drawPath(
                        path = path,
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0x808B3CFF), Color(0x008B3CFF)),
                            startY = size.height * 0.5f,
                            endY = size.height
                        )
                    )

                    val linePath = androidx.compose.ui.graphics.Path().apply {
                        moveTo(0f, size.height * 0.7f)
                        quadraticTo(size.width * 0.25f, size.height * 0.6f, size.width * 0.5f, size.height * 0.8f)
                        quadraticTo(size.width * 0.75f, size.height * 1.0f, size.width, size.height * 0.7f)
                    }
                    drawPath(
                        path = linePath,
                        color = Color(0xFF9B65FF),
                        style = Stroke(width = 3.dp.toPx())
                    )
                }

                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Speed, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Velocidad actual", color = Color.White, fontSize = 14.sp)
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        val speedDisplay = if (currentSpeed <= 0.05f) "0.0" else "${(currentSpeed * 10).toInt() / 10f}"
                        Text(speedDisplay, color = Color.White, fontSize = 56.sp, fontWeight = FontWeight.Bold)
                        Text(" m/s", color = TextGray, fontSize = 24.sp, modifier = Modifier.padding(bottom = 10.dp))
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(Color(0xFF101C1A), RoundedCornerShape(16.dp))
                        .border(1.dp, Color(0xFF1A382A), RoundedCornerShape(16.dp))
                        .padding(16.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.Bottom, modifier = Modifier.height(24.dp)) {
                            Box(modifier = Modifier.width(4.dp).height(10.dp).background(Color.Green, RoundedCornerShape(2.dp)))
                            Box(modifier = Modifier.width(4.dp).height(16.dp).background(Color.Green, RoundedCornerShape(2.dp)))
                            Box(modifier = Modifier.width(4.dp).height(20.dp).background(Color.Green, RoundedCornerShape(2.dp)))
                            Box(modifier = Modifier.width(4.dp).height(24.dp).background(Color.Green, RoundedCornerShape(2.dp)))
                        }
                        Spacer(modifier = Modifier.width(20.dp))
                        Column {
                            Text("Señal", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            val signalText = if (connectionState == BluetoothConnectionState.CONNECTED) "$signalLatencyMs ms" else "---"
                            Text(signalText, color = TextGray, fontSize = 13.sp)
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1.3f)
                        .fillMaxWidth()
                        .background(Color(0xFF131522), RoundedCornerShape(16.dp))
                        .border(1.dp, Color(0xFF262940), RoundedCornerShape(16.dp))
                        .padding(12.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Header
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Navigation,
                                contentDescription = null,
                                tint = Color(0xFF9B65FF),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Distancia",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // Valor Grande en una sola línea
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            modifier = Modifier.padding(vertical = 2.dp)
                        ) {
                            val numStr = if (tripDistanceMeters < 1000f) "${tripDistanceMeters.toInt()}" else "${((tripDistanceMeters / 1000f) * 10).toInt() / 10f}"
                            val unitStr = if (tripDistanceMeters < 1000f) "m" else "km"

                            Text(
                                text = numStr,
                                color = Color.White,
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = unitStr,
                                color = TextGray,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(bottom = 3.dp)
                            )
                        }

                        // Pie de tarjeta
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Sesión actual",
                                color = TextGray,
                                fontSize = 11.sp
                            )
                            val avgSpeed = if (tripDistanceMeters > 0) "1.8 m/s" else "0.0 m/s"
                            Text(
                                text = avgSpeed,
                                color = Color(0xFF9B65FF),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

enum class SettingsSection(val title: String, val icon: ImageVector) {
    BLUETOOTH("Bluetooth", Icons.Rounded.Bluetooth),
    CAMERA("Cámara & Stream", Icons.Rounded.Videocam),
    SENSORS("Sensores", Icons.Rounded.Tune),
    SYSTEM("Sistema", Icons.Rounded.Info)
}

@Composable
fun SettingsDialog(
    appSettings: AppSettings = AppSettings(),
    bluetoothController: BluetoothController = remember { DummyBluetoothController() },
    onSaveSettings: (AppSettings) -> Unit = {},
    onDismiss: () -> Unit
) {
    var activeSection by remember { mutableStateOf(SettingsSection.BLUETOOTH) }

    var ipAddress by remember(appSettings) { mutableStateOf(appSettings.cameraIp) }
    val pairedDevices by bluetoothController.pairedDevices.collectAsState()
    val discoveredDevices by bluetoothController.discoveredDevices.collectAsState()
    val isScanning by bluetoothController.isScanning.collectAsState()
    val connectionState by bluetoothController.connectionState.collectAsState()

    var selectedAddress by remember(appSettings) { mutableStateOf(appSettings.lastConnectedAddress) }
    var gyroSensitivity by remember(appSettings) { mutableStateOf(appSettings.gyroSensitivity) }
    var minObstacleDistance by remember(appSettings) { mutableStateOf(appSettings.minObstacleDistance) }
    var hapticFeedback by remember(appSettings) { mutableStateOf(appSettings.hapticFeedback) }
    var invertSteering by remember(appSettings) { mutableStateOf(appSettings.invertSteering) }

    val allDevices = remember(pairedDevices, discoveredDevices) {
        (pairedDevices + discoveredDevices)
            .distinctBy { it.address }
            .sortedWith(
                compareByDescending<BluetoothDeviceDomain> { it.isTargetDevice }
                    .thenByDescending { it.isBonded }
                    .thenBy { it.name ?: "" }
            )
    }

    LaunchedEffect(Unit) {
        bluetoothController.getPairedDevices()
        bluetoothController.startDiscovery()
    }

    LaunchedEffect(allDevices) {
        if (selectedAddress.isEmpty()) {
            val savedDevice = allDevices.firstOrNull { it.address == appSettings.lastConnectedAddress }
                ?: allDevices.firstOrNull { it.isTargetDevice }
            if (savedDevice != null) {
                selectedAddress = savedDevice.address
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = CardBg,
            border = BorderStroke(1.dp, CardBorder),
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .fillMaxHeight(0.92f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp)
            ) {
                // Top Header with Save action (No Cancel button)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Settings, contentDescription = null, tint = Color(0xFF9B65FF))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Ajustes del Sistema",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(PurpleGradient)
                                .clickable {
                                    onSaveSettings(
                                        AppSettings(
                                            cameraIp = ipAddress,
                                            gyroSensitivity = gyroSensitivity,
                                            minObstacleDistance = minObstacleDistance,
                                            hapticFeedback = hapticFeedback,
                                            invertSteering = invertSteering,
                                            lastConnectedAddress = selectedAddress.ifEmpty { appSettings.lastConnectedAddress }
                                        )
                                    )
                                    onDismiss()
                                }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Guardar Ajustes",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }

                        IconButton(onClick = onDismiss, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = "Cerrar", tint = TextGray, modifier = Modifier.size(20.dp))
                        }
                    }
                }

                HorizontalDivider(color = CardBorder, modifier = Modifier.padding(vertical = 12.dp))

                // Main Area: Icon-Only Sidebar + Content Panel
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // LEFT ICON-ONLY SIDEBAR
                    Column(
                        modifier = Modifier
                            .width(64.dp)
                            .fillMaxHeight()
                            .background(Color(0xFF0F111A), RoundedCornerShape(16.dp))
                            .border(1.dp, CardBorder, RoundedCornerShape(16.dp))
                            .padding(vertical = 10.dp, horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SettingsSection.entries.forEach { section ->
                            val isSelected = activeSection == section
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSelected) Color(0xFF261845) else Color.Transparent)
                                    .border(1.dp, if (isSelected) Color(0xFF8B3CFF) else Color.Transparent, RoundedCornerShape(12.dp))
                                    .clickable { activeSection = section },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = section.icon,
                                    contentDescription = section.title,
                                    tint = if (isSelected) Color(0xFF9B65FF) else TextGray,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }

                    // RIGHT CONTENT PANEL
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(Color(0xFF0F111A), RoundedCornerShape(16.dp))
                            .border(1.dp, CardBorder, RoundedCornerShape(16.dp))
                            .padding(20.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            when (activeSection) {
                                SettingsSection.BLUETOOTH -> {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text("CONEXIÓN BLUETOOTH", color = Color(0xFF9B65FF), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                            Text("Dispositivos prioritarios ESP32 y cercanos", color = TextGray, fontSize = 11.sp)
                                        }
                                        if (isScanning) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(12.dp),
                                                    color = Color(0xFF8B3CFF),
                                                    strokeWidth = 2.dp
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Escaneando...", color = Color(0xFF8B3CFF), fontSize = 11.sp)
                                            }
                                        }
                                    }

                                    if (connectionState == BluetoothConnectionState.CONNECTED || connectionState == BluetoothConnectionState.CONNECTING) {
                                        Button(
                                            onClick = { bluetoothController.disconnect() },
                                            colors = ButtonDefaults.buttonColors(containerColor = RedActive.copy(alpha = 0.2f)),
                                            border = BorderStroke(1.dp, RedActive),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.fillMaxWidth().height(38.dp),
                                            contentPadding = PaddingValues(0.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Rounded.BluetoothDisabled, contentDescription = null, tint = RedActive, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text("Desconectar Bluetooth Activo", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }

                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (allDevices.isEmpty()) {
                                            Text(
                                                text = if (isScanning) "Buscando dispositivos Bluetooth cercanos..." else "No se encontraron dispositivos cercanos ni vinculados.",
                                                color = TextGray,
                                                fontSize = 12.sp,
                                                modifier = Modifier.padding(vertical = 12.dp)
                                            )
                                        } else {
                                            allDevices.forEach { device ->
                                                val isCurrent = selectedAddress == device.address || (connectionState == BluetoothConnectionState.CONNECTED && (selectedAddress == device.address || device.address == appSettings.lastConnectedAddress))
                                                val isTarget = device.isTargetDevice

                                                val cardBg = when {
                                                    isCurrent && connectionState == BluetoothConnectionState.CONNECTED -> Color(0xFF122C20)
                                                    isTarget -> Color(0xFF1E1433)
                                                    isCurrent -> Color(0xFF1E2640)
                                                    else -> Color(0xFF151722)
                                                }

                                                val cardBorder = when {
                                                    isCurrent && connectionState == BluetoothConnectionState.CONNECTED -> GreenActive
                                                    isTarget -> Color(0xFF8B3CFF)
                                                    isCurrent -> Color(0xFF8B3CFF)
                                                    else -> CardBorder
                                                }

                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .background(cardBg, RoundedCornerShape(10.dp))
                                                        .border(1.dp, cardBorder, RoundedCornerShape(10.dp))
                                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .padding(end = 8.dp)
                                                    ) {
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            Text(
                                                                text = device.name ?: "Dispositivo Bluetooth",
                                                                color = Color.White,
                                                                fontSize = 13.sp,
                                                                fontWeight = if (isTarget) FontWeight.Bold else FontWeight.Medium,
                                                                maxLines = 1,
                                                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                                            )
                                                            if (isTarget) {
                                                                Spacer(modifier = Modifier.width(8.dp))
                                                                Box(
                                                                    modifier = Modifier
                                                                        .border(1.dp, Color(0xFF8B3CFF).copy(alpha = 0.6f), CircleShape)
                                                                        .background(Color(0xFF261845), CircleShape)
                                                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                                                ) {
                                                                    Text(
                                                                        text = "Recomendado",
                                                                        color = Color(0xFFC49BFF),
                                                                        fontSize = 10.sp,
                                                                        fontWeight = FontWeight.Bold
                                                                    )
                                                                }
                                                            }
                                                        }
                                                        Spacer(modifier = Modifier.height(2.dp))
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            Text(
                                                                text = if (device.isBonded) "Vinculado" else "Cercano",
                                                                color = TextGray,
                                                                fontSize = 11.sp,
                                                                fontWeight = FontWeight.Normal,
                                                                maxLines = 1
                                                            )
                                                            Text(
                                                                text = " • ${device.address}",
                                                                color = TextGray,
                                                                fontSize = 11.sp,
                                                                maxLines = 1,
                                                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                                            )
                                                        }
                                                    }

                                                    Button(
                                                        onClick = {
                                                            selectedAddress = device.address
                                                            onSaveSettings(
                                                                appSettings.copy(
                                                                    cameraIp = ipAddress,
                                                                    gyroSensitivity = gyroSensitivity,
                                                                    minObstacleDistance = minObstacleDistance,
                                                                    hapticFeedback = hapticFeedback,
                                                                    invertSteering = invertSteering,
                                                                    lastConnectedAddress = device.address
                                                                )
                                                            )
                                                            if (connectionState == BluetoothConnectionState.CONNECTED && isCurrent) {
                                                                bluetoothController.disconnect()
                                                            } else {
                                                                bluetoothController.connect(device)
                                                            }
                                                        },
                                                        colors = ButtonDefaults.buttonColors(
                                                            containerColor = if (isCurrent && connectionState == BluetoothConnectionState.CONNECTED) RedActive else if (isTarget) Color(0xFF8B3CFF) else Color(0xFF23253A)
                                                        ),
                                                        shape = RoundedCornerShape(6.dp),
                                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                                        modifier = Modifier.height(32.dp)
                                                    ) {
                                                        Text(
                                                            text = when {
                                                                isCurrent && connectionState == BluetoothConnectionState.CONNECTED -> "Desconectar"
                                                                isCurrent && connectionState == BluetoothConnectionState.CONNECTING -> "Conectando..."
                                                                else -> "Conectar"
                                                            },
                                                            fontSize = 11.sp,
                                                            color = Color.White
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    OutlinedButton(
                                        onClick = { bluetoothController.startDiscovery() },
                                        modifier = Modifier.fillMaxWidth().height(36.dp),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(0.dp),
                                        border = BorderStroke(1.dp, CardBorder)
                                    ) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Re-escanear Dispositivos Cercanos", color = Color.White, fontSize = 12.sp)
                                    }
                                }

                                SettingsSection.CAMERA -> {
                                    Text("CÁMARA & STREAMING DE VIDEO", color = Color(0xFF9B65FF), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    
                                    OutlinedTextField(
                                        value = ipAddress,
                                        onValueChange = { ipAddress = it },
                                        label = { Text("IP de la Cámara ESP32") },
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = Color(0xFF8B3CFF),
                                            unfocusedBorderColor = CardBorder,
                                            focusedLabelColor = Color(0xFF8B3CFF),
                                            unfocusedLabelColor = TextGray,
                                            focusedTextColor = Color.White,
                                            unfocusedTextColor = Color.White
                                        ),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    val cleanIp = ipAddress.trim()
                                    val fullStreamUrl = if (cleanIp.startsWith("http")) cleanIp else "http://$cleanIp/"
                                    
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(Color(0xFF151722), RoundedCornerShape(10.dp))
                                            .border(1.dp, CardBorder, RoundedCornerShape(10.dp))
                                            .padding(12.dp)
                                    ) {
                                        Column {
                                            Text("URL del Stream:", color = TextGray, fontSize = 11.sp)
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(fullStreamUrl, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }

                                SettingsSection.SENSORS -> {
                                    Text("CALIBRACIÓN Y SENSORES", color = Color(0xFF9B65FF), fontSize = 13.sp, fontWeight = FontWeight.Bold)

                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("Sensibilidad del Giroscopio", color = Color.White, fontSize = 13.sp)
                                            Text("${(gyroSensitivity * 100).toInt()}%", color = Color(0xFF9B65FF), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Slider(
                                            value = gyroSensitivity,
                                            onValueChange = { gyroSensitivity = it },
                                            colors = SliderDefaults.colors(
                                                thumbColor = Color(0xFF8B3CFF),
                                                activeTrackColor = Color(0xFF8B3CFF),
                                                inactiveTrackColor = CardBorder
                                            )
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(4.dp))

                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("Distancia Alerta Obstáculos", color = Color.White, fontSize = 13.sp)
                                            Text("${minObstacleDistance.toInt()} cm", color = GreenActive, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Slider(
                                            value = minObstacleDistance,
                                            onValueChange = { minObstacleDistance = it },
                                            valueRange = 10f..100f,
                                            colors = SliderDefaults.colors(
                                                thumbColor = GreenActive,
                                                activeTrackColor = GreenActive,
                                                inactiveTrackColor = CardBorder
                                            )
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text("Respuesta Háptica", color = Color.White, fontSize = 13.sp)
                                            Text("Vibración en mandos D-Pad y cambios", color = TextGray, fontSize = 11.sp)
                                        }
                                        Switch(
                                            checked = hapticFeedback,
                                            onCheckedChange = { hapticFeedback = it },
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = Color.White,
                                                checkedTrackColor = Color(0xFF8B3CFF),
                                                uncheckedThumbColor = Color.Gray,
                                                uncheckedTrackColor = CardBorder
                                            ),
                                            modifier = Modifier.scale(0.8f)
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text("Invertir Dirección (L/R)", color = Color.White, fontSize = 13.sp)
                                            Text("Corrige polaridad invertida de motores", color = TextGray, fontSize = 11.sp)
                                        }
                                        Switch(
                                            checked = invertSteering,
                                            onCheckedChange = { invertSteering = it },
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = Color.White,
                                                checkedTrackColor = Color(0xFF8B3CFF),
                                                uncheckedThumbColor = Color.Gray,
                                                uncheckedTrackColor = CardBorder
                                            ),
                                            modifier = Modifier.scale(0.8f)
                                        )
                                    }
                                }

                                SettingsSection.SYSTEM -> {
                                    Text("INFORMACIÓN DEL SISTEMA", color = Color(0xFF9B65FF), fontSize = 13.sp, fontWeight = FontWeight.Bold)

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(Color(0xFF151722), RoundedCornerShape(12.dp))
                                            .border(1.dp, CardBorder, RoundedCornerShape(12.dp))
                                            .padding(16.dp)
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text("Modelo:", color = TextGray, fontSize = 12.sp)
                                                Text("Connect / Carrito ESP32", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }
                                            HorizontalDivider(color = CardBorder)
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text("Aplicación:", color = TextGray, fontSize = 12.sp)
                                                Text("Connect Multiplatform v1.0.0", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }
                                            HorizontalDivider(color = CardBorder)
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text("Plataforma:", color = TextGray, fontSize = 12.sp)
                                                Text("Android / Compose Multiplatform", color = Color.White, fontSize = 12.sp)
                                            }
                                            HorizontalDivider(color = CardBorder)
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text("Desarrollo:", color = TextGray, fontSize = 12.sp)
                                                Text("ZerikLabs", color = Color(0xFF8B3CFF), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DroneControllerScreen(
    bluetoothController: BluetoothController = remember { DummyBluetoothController() },
    sensorController: SensorController = remember { DummySensorController() }
) {
    var showSettingsDialog by remember { mutableStateOf(false) }
    var appSettings by remember { mutableStateOf(AppSettings()) }

    var isCameraOn by remember { mutableStateOf(false) }
    var isRecording by remember { mutableStateOf(false) }
    var recordSeconds by remember { mutableStateOf(0) }
    var showShutterFlash by remember { mutableStateOf(false) }
    var userNotificationMessage by remember { mutableStateOf<String?>(null) }

    // Cronómetro de Grabación de Video
    LaunchedEffect(isRecording) {
        if (isRecording) {
            recordSeconds = 0
            while (isRecording) {
                kotlinx.coroutines.delay(1000)
                recordSeconds++
            }
        }
    }

    // Destello de obturador al tomar foto
    LaunchedEffect(showShutterFlash) {
        if (showShutterFlash) {
            kotlinx.coroutines.delay(120)
            showShutterFlash = false
        }
    }

    // Ocultar notificación emergente
    LaunchedEffect(userNotificationMessage) {
        if (userNotificationMessage != null) {
            kotlinx.coroutines.delay(3500)
            userNotificationMessage = null
        }
    }

    val recordTimeText = remember(recordSeconds) {
        val m = recordSeconds / 60
        val s = recordSeconds % 60
        val mStr = if (m < 10) "0$m" else "$m"
        val sStr = if (s < 10) "0$s" else "$s"
        "REC $mStr:$sStr"
    }

    val connectionState by bluetoothController.connectionState.collectAsState()
    val sensorData by sensorController.sensorData.collectAsState()

    var gyroEnabled by remember { mutableStateOf(false) }
    var currentGear by remember { mutableStateOf(Gear.PARK) }

    var currentSpeed by remember { mutableStateOf(0f) }
    var activeCmd by remember { mutableStateOf("S") }

    var tripDistanceMeters by remember { mutableStateOf(0f) }
    var signalLatencyMs by remember { mutableStateOf(34) }

    var driveMode by remember { mutableStateOf(DriveMode.SPORT) }

    val powerMultiplier = when (driveMode) {
        DriveMode.ECO -> 0.5f
        DriveMode.NORMAL -> 0.75f
        DriveMode.SPORT -> 1.0f
    }

    // Acumulador de distancia recorrida en la sesión actual
    LaunchedEffect(currentSpeed) {
        while (true) {
            if (currentSpeed > 0.05f) {
                tripDistanceMeters += currentSpeed * 0.1f
            }
            kotlinx.coroutines.delay(100)
        }
    }

    // Simulación dinámica de latencia de señal (ping)
    LaunchedEffect(connectionState) {
        if (connectionState == BluetoothConnectionState.CONNECTED) {
            while (true) {
                signalLatencyMs = (26..44).random()
                kotlinx.coroutines.delay(1200)
            }
        } else {
            signalLatencyMs = 0
        }
    }

    // Simulación de física e inercia dinámica basada en el modo de potencia (ECO / NOR / SPORT)
    LaunchedEffect(activeCmd, gyroEnabled, currentGear, driveMode) {
        while (true) {
            val maxTarget = when {
                activeCmd == "S" -> 0.0f
                currentGear == Gear.PARK && gyroEnabled -> 0.0f
                currentGear == Gear.REVERSE && gyroEnabled -> 1.4f * powerMultiplier
                activeCmd == "B" -> 1.4f * powerMultiplier
                activeCmd == "F" -> 2.6f * powerMultiplier
                activeCmd == "L" || activeCmd == "R" -> 1.8f * powerMultiplier
                else -> 0.0f
            }

            val speedDiff = maxTarget - currentSpeed
            if (kotlin.math.abs(speedDiff) > 0.02f) {
                val step = if (speedDiff > 0) 0.15f else -0.22f
                currentSpeed = (currentSpeed + step).coerceIn(0f, 3.0f)
                if ((speedDiff > 0 && currentSpeed > maxTarget) || (speedDiff < 0 && currentSpeed < maxTarget)) {
                    currentSpeed = maxTarget
                }
            } else if (maxTarget > 0f) {
                val noise = ((-4..4).random() / 100f)
                currentSpeed = (maxTarget + noise).coerceIn(0.1f, 3.0f)
            } else {
                currentSpeed = 0f
            }
            kotlinx.coroutines.delay(60)
        }
    }

    // Calcular comandos lógicos y físicos reactivamente para evitar re-ejecutar lógica innecesaria
    val logicalGyroCmd = remember(gyroEnabled, currentGear, sensorData.roll, appSettings.gyroSensitivity) {
        val adjustedRoll = sensorData.roll * appSettings.gyroSensitivity
        val threshold = 12f
        when {
            !gyroEnabled -> "S"
            currentGear == Gear.PARK -> "S"
            currentGear == Gear.DRIVE -> {
                when {
                    // Combinaciones clásicas de RC: G (Adelante-Izquierda), I (Adelante-Derecha)
                    adjustedRoll < -threshold -> "G"
                    adjustedRoll > threshold -> "I"
                    else -> "F"
                }
            }
            currentGear == Gear.REVERSE -> {
                when {
                    // Combinaciones clásicas de RC: H (Atrás-Izquierda), J (Atrás-Derecha)
                    adjustedRoll < -threshold -> "H"
                    adjustedRoll > threshold -> "J"
                    else -> "B"
                }
            }
            else -> "S"
        }
    }

    val physicalGyroCmd = remember(logicalGyroCmd, appSettings.invertSteering) {
        if (appSettings.invertSteering) {
            when (logicalGyroCmd) {
                "L" -> "R"
                "R" -> "L"
                "G" -> "I" // F-L -> F-R
                "I" -> "G" // F-R -> F-L
                "H" -> "J" // B-L -> B-R
                "J" -> "H" // B-R -> B-L
                else -> logicalGyroCmd
            }
        } else logicalGyroCmd
    }

    // Enviar comandos por bluetooth automáticamente en modo giroscopio solo cuando el comando físico final cambie
    LaunchedEffect(physicalGyroCmd, connectionState, gyroEnabled) {
        if (gyroEnabled && connectionState == BluetoothConnectionState.CONNECTED) {
            if (activeCmd != logicalGyroCmd) {
                activeCmd = logicalGyroCmd
            }
            bluetoothController.sendCommand(physicalGyroCmd)
        }
    }

    val handleGyroToggle: (Boolean) -> Unit = { enabled ->
        gyroEnabled = enabled
        currentGear = Gear.PARK
        activeCmd = "S"
        if (connectionState == BluetoothConnectionState.CONNECTED) {
            bluetoothController.sendCommand("S")
        }
    }

    val handleGearSelect: (Gear) -> Unit = { gear ->
        currentGear = gear
        if (gear == Gear.PARK) {
            activeCmd = "S"
            if (connectionState == BluetoothConnectionState.CONNECTED) {
                bluetoothController.sendCommand("S")
            }
        }
    }

    val handleDirectionChange: (DPadDir) -> Unit = { dir ->
        if (!gyroEnabled && connectionState == BluetoothConnectionState.CONNECTED) {
            val cmd = when (dir) {
                DPadDir.UP -> "F"
                DPadDir.DOWN -> "B"
                DPadDir.LEFT -> "L"
                DPadDir.RIGHT -> "R"
                DPadDir.CENTER -> "S"
                DPadDir.NONE -> "S"
            }
            activeCmd = cmd
            // Invertimos el comando antes de enviarlo si la configuración lo indica
            val finalCmd = if (appSettings.invertSteering) {
                when (cmd) {
                    "L" -> "R"
                    "R" -> "L"
                    else -> cmd
                }
            } else cmd
            bluetoothController.sendCommand(finalCmd)
        }
    }

    val handleEmergencyStop: () -> Unit = {
        activeCmd = "S"
        currentGear = Gear.PARK
        currentSpeed = 0f
        if (connectionState == BluetoothConnectionState.CONNECTED) {
            bluetoothController.sendCommand("S")
        }
    }

    val handleRecordToggle: () -> Unit = {
        if (isCameraOn && connectionState == BluetoothConnectionState.CONNECTED) {
            isRecording = !isRecording
            if (!isRecording) {
                userNotificationMessage = "🎥 Video guardado en Galería (Movies/Car)"
            } else {
                userNotificationMessage = "🔴 Grabación de video iniciada"
            }
        }
    }

    val handlePhotoCapture: () -> Unit = {
        if (isCameraOn && connectionState == BluetoothConnectionState.CONNECTED) {
            showShutterFlash = true
            userNotificationMessage = "📸 Fotografía guardada en Galería (Pictures/Car)"
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (isCameraOn) {
            FullscreenFpvView(
                cameraIp = appSettings.cameraIp,
                isRecording = isRecording,
                recordTimeText = recordTimeText,
                showShutterFlash = showShutterFlash,
                connectionState = connectionState,
                gyroEnabled = gyroEnabled,
                currentGear = currentGear,
                rollAngle = sensorData.roll * appSettings.gyroSensitivity,
                currentSpeed = currentSpeed,
                tripDistanceMeters = tripDistanceMeters,
                signalLatencyMs = signalLatencyMs,
                driveMode = driveMode,
                onDriveModeSelect = { driveMode = it },
                onGyroToggle = handleGyroToggle,
                onGearSelect = handleGearSelect,
                onDirectionChange = handleDirectionChange,
                onEmergencyStop = handleEmergencyStop,
                onRecordToggle = handleRecordToggle,
                onPhotoCapture = handlePhotoCapture,
                onSettingsClick = { showSettingsDialog = true },
                onExitFpv = {
                    isCameraOn = false
                    isRecording = false
                }
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(BgColor)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                    .padding(top = 16.dp, start = 16.dp, end = 16.dp, bottom = 16.dp)
            ) {
                TopHeader(
                    isCameraOn = isCameraOn,
                    isRecording = isRecording,
                    connectionState = connectionState,
                    onCameraToggle = {
                        isCameraOn = !isCameraOn
                        if (!isCameraOn) isRecording = false
                    },
                    onRecordToggle = handleRecordToggle,
                    onPhotoCapture = handlePhotoCapture,
                    onSettingsClick = { showSettingsDialog = true },
                    onDisconnectClick = {
                        gyroEnabled = false
                        currentGear = Gear.PARK
                        activeCmd = "S"
                        bluetoothController.disconnect()
                    }
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    MovementPanel(
                        modifier = Modifier.weight(1f),
                        connectionState = connectionState,
                        gyroEnabled = gyroEnabled,
                        onGyroToggle = handleGyroToggle,
                        currentGear = currentGear,
                        onGearSelect = handleGearSelect,
                        rollAngle = sensorData.roll * appSettings.gyroSensitivity,
                        onDirectionChange = handleDirectionChange,
                        onConnectClick = { showSettingsDialog = true }
                    )

                    TelemetryPanel(
                        modifier = Modifier.weight(1.3f),
                        connectionState = connectionState,
                        gyroEnabled = gyroEnabled,
                        rollAngle = sensorData.roll * appSettings.gyroSensitivity,
                        currentSpeed = currentSpeed,
                        tripDistanceMeters = tripDistanceMeters,
                        signalLatencyMs = signalLatencyMs,
                        driveMode = driveMode,
                        onDriveModeSelect = { driveMode = it }
                    )
                }
            }
        }

        if (showSettingsDialog) {
            SettingsDialog(
                appSettings = appSettings,
                bluetoothController = bluetoothController,
                onSaveSettings = { updatedSettings ->
                    appSettings = updatedSettings
                },
                onDismiss = { showSettingsDialog = false }
            )
        }

        // Notificación emergente Toast cibernética
        userNotificationMessage?.let { msg ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 20.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .background(Color(0xF2161826), RoundedCornerShape(14.dp))
                        .border(1.dp, Color(0xFF8B3CFF), RoundedCornerShape(14.dp))
                        .padding(horizontal = 18.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = GreenActive, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(msg, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
fun TopHeader(
    isCameraOn: Boolean = false,
    isRecording: Boolean = false,
    connectionState: BluetoothConnectionState = BluetoothConnectionState.DISCONNECTED,
    onCameraToggle: () -> Unit = {},
    onRecordToggle: () -> Unit = {},
    onPhotoCapture: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onDisconnectClick: () -> Unit = {}
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Botón de Acción Logo Cuadrado Redondeado (Panel de Control / Ajustes)
            Image(
                painter = painterResource(Res.drawable.ic_logo),
                contentDescription = "Panel de Control / Ajustes",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.5.dp, Color(0xFF8B3CFF), RoundedCornerShape(10.dp))
                    .clickable { onSettingsClick() }
            )

            Spacer(modifier = Modifier.width(16.dp))

            Box(modifier = Modifier.width(1.dp).height(24.dp).background(CardBorder))

            Spacer(modifier = Modifier.width(16.dp))

            ConnectionBadgeSwitch(
                connectionState = connectionState,
                onConnectClick = onSettingsClick,
                onDisconnectClick = onDisconnectClick
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            TopActionButtons(
                isCameraOn = isCameraOn,
                isRecording = isRecording,
                onCameraToggle = onCameraToggle,
                onRecordToggle = onRecordToggle,
                onPhotoCapture = onPhotoCapture
            )
        }
    }
}

@Composable
fun TopActionButtons(
    isCameraOn: Boolean = false,
    isRecording: Boolean = false,
    onCameraToggle: () -> Unit = {},
    onRecordToggle: () -> Unit = {},
    onPhotoCapture: () -> Unit = {}
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Button(
            onClick = onCameraToggle,
            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
            contentPadding = PaddingValues(horizontal = 14.dp),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .height(40.dp)
                .then(
                    if (isCameraOn) Modifier.background(PurpleGradient, RoundedCornerShape(12.dp))
                    else Modifier
                        .background(CardBg, RoundedCornerShape(12.dp))
                        .border(1.dp, CardBorder, RoundedCornerShape(12.dp))
                )
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.CameraAlt,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Cámara",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = if (isCameraOn) FontWeight.Bold else FontWeight.Normal
                )
            }
        }

        Button(
            onClick = onRecordToggle,
            enabled = isCameraOn,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.Transparent,
                disabledContainerColor = Color.Transparent
            ),
            contentPadding = PaddingValues(horizontal = 14.dp),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .height(40.dp)
                .then(
                    if (isRecording) Modifier.background(Color(0xFFD32F2F), RoundedCornerShape(12.dp))
                    else Modifier
                        .background(if (isCameraOn) CardBg else Color(0xFF151720).copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        .border(1.dp, if (isCameraOn) CardBorder else CardBorder.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                )
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.FiberManualRecord,
                    contentDescription = null,
                    tint = if (isRecording) Color.White else if (isCameraOn) RedActive else Color.Gray,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Grabar",
                    color = if (isCameraOn) Color.White else Color.Gray,
                    fontSize = 13.sp,
                    fontWeight = if (isRecording) FontWeight.Bold else FontWeight.Normal
                )
            }
        }

        Button(
            onClick = onPhotoCapture,
            enabled = isCameraOn,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.Transparent,
                disabledContainerColor = Color.Transparent
            ),
            contentPadding = PaddingValues(horizontal = 14.dp),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .height(40.dp)
                .background(if (isCameraOn) CardBg else Color(0xFF151720).copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                .border(1.dp, if (isCameraOn) CardBorder else CardBorder.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.PhotoCamera,
                    contentDescription = null,
                    tint = if (isCameraOn) Color.White else Color.Gray,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Foto",
                    color = if (isCameraOn) Color.White else Color.Gray,
                    fontSize = 13.sp
                )
            }
        }
    }
}

@Composable
fun MovementPanel(
    modifier: Modifier = Modifier,
    connectionState: BluetoothConnectionState = BluetoothConnectionState.DISCONNECTED,
    gyroEnabled: Boolean = false,
    onGyroToggle: (Boolean) -> Unit = {},
    currentGear: Gear = Gear.PARK,
    onGearSelect: (Gear) -> Unit = {},
    rollAngle: Float = 0f,
    onDirectionChange: (DPadDir) -> Unit = {},
    onConnectClick: () -> Unit = {}
) {
    val isConnected = connectionState == BluetoothConnectionState.CONNECTED

    Column(
        modifier = modifier
            .fillMaxHeight()
            .background(CardBg, RoundedCornerShape(24.dp))
            .border(1.dp, CardBorder, RoundedCornerShape(24.dp))
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.VideogameAsset, contentDescription = null, tint = if (isConnected) Color.White else Color.Gray, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Movimiento", color = if (isConnected) Color.White else Color.Gray, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(if (isConnected) (if (gyroEnabled) "Giroscopio" else "Control manual") else "Bloqueado", color = TextGray, fontSize = 12.sp)
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.ScreenRotation, contentDescription = null, tint = if (gyroEnabled && isConnected) Color(0xFF8B3CFF) else TextGray, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = gyroEnabled && isConnected,
                    enabled = isConnected,
                    onCheckedChange = onGyroToggle,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = Color(0xFF8B3CFF),
                        uncheckedThumbColor = Color.Gray,
                        uncheckedTrackColor = Color(0xFF232635)
                    ),
                    modifier = Modifier.scale(0.8f)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = if (isConnected) 1f else 0.3f },
                contentAlignment = Alignment.Center
            ) {
                if (!gyroEnabled) {
                    JoystickDPad(
                        modifier = Modifier.fillMaxHeight(0.85f),
                        onDirectionChange = { dir -> if (isConnected) onDirectionChange(dir) }
                    )
                } else {
                    GyroControlView(
                        rollAngle = rollAngle,
                        currentGear = currentGear,
                        onGearSelect = { gear -> if (isConnected) onGearSelect(gear) }
                    )
                }
            }

            // Capa de Bloqueo al estar desconectado
            if (!isConnected) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xE60D0E15)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF1B1E2E))
                                .border(1.dp, CardBorder, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BluetoothDisabled,
                                contentDescription = null,
                                tint = TextGray,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        Text(
                            text = if (connectionState == BluetoothConnectionState.CONNECTING) "Conectando al ESP32..." else "Vehículo no conectado",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            text = "Conecta el Bluetooth para activar los controles",
                            color = TextGray,
                            fontSize = 11.sp
                        )

                        Spacer(modifier = Modifier.height(2.dp))

                        OutlinedButton(
                            onClick = onConnectClick,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, Color(0xFF8B3CFF)),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Rounded.Bluetooth, contentDescription = null, tint = Color(0xFF8B3CFF), modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Conectar en Ajustes", color = Color.White, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GyroControlView(
    rollAngle: Float,
    currentGear: Gear,
    onGearSelect: (Gear) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier
                .background(Color(0xFF0F111A), RoundedCornerShape(16.dp))
                .border(1.dp, CardBorder, RoundedCornerShape(16.dp))
                .padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GearButton("P", isSelected = currentGear == Gear.PARK, color = RedActive) {
                onGearSelect(Gear.PARK)
            }
            GearButton("D", isSelected = currentGear == Gear.DRIVE, color = GreenActive) {
                onGearSelect(Gear.DRIVE)
            }
            GearButton("R", isSelected = currentGear == Gear.REVERSE, color = Color(0xFFFF9800)) {
                onGearSelect(Gear.REVERSE)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxHeight(0.85f)
                .aspectRatio(1f),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color(0xFF2C3140), Color(0xFF161821))
                        ),
                        CircleShape
                    )
                    .border(2.dp, CardBorder, CircleShape)
            )

            Canvas(
                modifier = Modifier
                    .fillMaxSize(0.85f)
                    .graphicsLayer { rotationZ = rollAngle }
            ) {
                drawCircle(
                    color = Color(0xFF8B3CFF),
                    style = Stroke(width = 6.dp.toPx())
                )
                drawLine(
                    color = Color.White,
                    start = Offset(size.width / 2, 0f),
                    end = Offset(size.width / 2, 20.dp.toPx()),
                    strokeWidth = 6.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = when {
                        rollAngle < -12f -> "IZQUIERDA"
                        rollAngle > 12f -> "DERECHA"
                        else -> "RECTO"
                    },
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${rollAngle.toInt()}°",
                    color = TextGray,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
fun GearButton(
    text: String,
    isSelected: Boolean,
    color: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) color else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (isSelected) Color.White else TextGray,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp
        )
    }
}

@Composable
fun JoystickDPad(
    modifier: Modifier = Modifier,
    isOverlay: Boolean = false,
    onDirectionChange: (DPadDir) -> Unit = {}
) {
    var pressedDir by remember { mutableStateOf(DPadDir.NONE) }
    val currentOnDirectionChange by rememberUpdatedState(onDirectionChange)
    
    LaunchedEffect(pressedDir) {
        currentOnDirectionChange(pressedDir)
    }
    
    BoxWithConstraints(
        modifier = modifier.aspectRatio(1f)
    ) {
        val outerSize = maxWidth
        val innerSize = outerSize * 0.35f
        val centerDeadzone = innerSize / 2

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull()
                        if (change != null && change.pressed) {
                            val x = change.position.x
                            val y = change.position.y
                            val w = size.width.toFloat()
                            val h = size.height.toFloat()
                            val cx = w / 2f
                            val cy = h / 2f
                            val dx = x - cx
                            val dy = y - cy
                            
                            val distance = kotlin.math.sqrt((dx * dx + dy * dy).toDouble()).toFloat()
                            
                            pressedDir = if (distance < centerDeadzone.toPx()) {
                                DPadDir.CENTER
                            } else {
                                val angle = kotlin.math.atan2(dy.toDouble(), dx.toDouble()) * 180 / kotlin.math.PI
                                when {
                                    angle > -45 && angle <= 45 -> DPadDir.RIGHT
                                    angle > 45 && angle <= 135 -> DPadDir.DOWN
                                    angle > -135 && angle <= -45 -> DPadDir.UP
                                    else -> DPadDir.LEFT
                                }
                            }
                        } else {
                            pressedDir = DPadDir.NONE
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = if (isOverlay) {
                            listOf(Color(0x6625293A), Color(0x800B0D16))
                        } else {
                            listOf(Color(0xFF2C3140), Color(0xFF161821))
                        }
                    ),
                    RoundedCornerShape(32.dp)
                )
                .border(
                    1.dp,
                    if (isOverlay) Color(0xFF8B3CFF).copy(alpha = 0.45f) else Color(0xFF232635),
                    RoundedCornerShape(32.dp)
                )
        )

        Canvas(modifier = Modifier.fillMaxSize(0.8f)) {
            drawCircle(
                color = Color.White.copy(alpha = if (isOverlay) 0.25f else 0.2f),
                style = Stroke(
                    width = 2f,
                    pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                )
            )
        }

        val highlightColor = if (isOverlay) GreenActive else Color(0xFF3B82F6)
        val defaultArrowColor = if (isOverlay) Color.White.copy(alpha = 0.85f) else Color.White
        val arrowSize = 18.dp
        
        Icon(
            imageVector = Icons.Rounded.PlayArrow,
            contentDescription = null,
            tint = if (pressedDir == DPadDir.UP) highlightColor else defaultArrowColor,
            modifier = Modifier.align(Alignment.TopCenter).offset(y = 14.dp).size(arrowSize).rotate(-90f)
        )
        Icon(
            imageVector = Icons.Rounded.PlayArrow,
            contentDescription = null,
            tint = if (pressedDir == DPadDir.DOWN) highlightColor else defaultArrowColor,
            modifier = Modifier.align(Alignment.BottomCenter).offset(y = (-14).dp).size(arrowSize).rotate(90f)
        )
        Icon(
            imageVector = Icons.Rounded.PlayArrow,
            contentDescription = null,
            tint = if (pressedDir == DPadDir.LEFT) highlightColor else defaultArrowColor,
            modifier = Modifier.align(Alignment.CenterStart).offset(x = 14.dp).size(arrowSize).rotate(180f)
        )
        Icon(
            imageVector = Icons.Rounded.PlayArrow,
            contentDescription = null,
            tint = if (pressedDir == DPadDir.RIGHT) highlightColor else defaultArrowColor,
            modifier = Modifier.align(Alignment.CenterEnd).offset(x = (-14).dp).size(arrowSize)
        )

        Box(
            modifier = Modifier
                .size(innerSize)
                .background(
                    Brush.radialGradient(
                        colors = if (isOverlay) {
                            listOf(Color(0x99353B4D), Color(0xB3151824))
                        } else {
                            listOf(Color(0xFF353B4D), Color(0xFF1D212E))
                        }
                    ),
                    CircleShape
                )
                .border(
                    2.dp,
                    if (pressedDir == DPadDir.CENTER) highlightColor else if (isOverlay) Color(0xFF8B3CFF).copy(alpha = 0.5f) else Color(0xFF161821),
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(modifier = Modifier.size(16.dp), contentAlignment = Alignment.Center) {
                Box(modifier = Modifier.width(16.dp).height(2.dp).background(Color.White.copy(alpha = 0.5f)))
                Box(modifier = Modifier.width(2.dp).height(16.dp).background(Color.White.copy(alpha = 0.5f)))
                Box(modifier = Modifier.size(6.dp).background(Color.White, CircleShape))
            }
        }
    }
}
}
