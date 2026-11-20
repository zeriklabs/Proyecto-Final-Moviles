package com.zeriklabs.connect

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// --- Colors from the design ---
val BgColor = Color(0xFF090A0F)
val CardBg = Color(0xFF151720)
val CardBorder = Color(0xFF232635)
val PurpleGradient = Brush.horizontalGradient(listOf(Color(0xFF8B3CFF), Color(0xFF5120F0)))
val PurpleDarkGradient = Brush.verticalGradient(listOf(Color(0xFF382070), Color(0xFF1B1140)))
val GreenActive = Color(0xFF2EED85)
val RedActive = Color(0xFFFF3B30)
val TextGray = Color(0xFFA0A5BD)

@Composable
fun DroneControllerScreen() {
    var showSettingsDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgColor)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
            .padding(top = 16.dp, start = 16.dp, end = 16.dp, bottom = 16.dp)
    ) {
        TopHeader(onSettingsClick = { showSettingsDialog = true })
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            MovementPanel(modifier = Modifier.weight(1f))
            TelemetryPanel(modifier = Modifier.weight(1.3f))
        }
    }

    if (showSettingsDialog) {
        SettingsDialog(onDismiss = { showSettingsDialog = false })
    }
}

@Composable
fun TopHeader(onSettingsClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Z-G7 PRO",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.width(24.dp))

            // Vertical Divider
            Box(modifier = Modifier.width(1.dp).height(24.dp).background(CardBorder))

            Spacer(modifier = Modifier.width(24.dp))
        }

        // Actions & Settings
        Row(verticalAlignment = Alignment.CenterVertically) {
            TopActionButtons()
            Spacer(modifier = Modifier.width(12.dp))
            // Settings Button
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(Color(0xFF23253A), RoundedCornerShape(8.dp))
                    .border(1.dp, CardBorder, RoundedCornerShape(8.dp))
                    .clickable { onSettingsClick() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = Color.White, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
fun TopActionButtons() {
    var selectedIndex by remember { mutableStateOf(0) }
    val tabs = listOf(
        Triple("Cámara", Icons.Rounded.CameraAlt, true),
        Triple("Grabar", Icons.Rounded.FiberManualRecord, false),
        Triple("Foto", Icons.Rounded.PhotoCamera, false)
    )

    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        tabs.forEachIndexed { index, (text, icon, _) ->
            val isSelected = selectedIndex == index
            Button(
                onClick = { selectedIndex = index },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Transparent
                ),
                contentPadding = PaddingValues(horizontal = 16.dp),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .height(40.dp)
                    .then(
                        if (isSelected) Modifier.background(PurpleGradient, RoundedCornerShape(12.dp))
                        else Modifier
                            .background(CardBg, RoundedCornerShape(12.dp))
                            .border(1.dp, CardBorder, RoundedCornerShape(12.dp))
                    )
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (text == "Grabar" && !isSelected) RedActive else Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text, color = Color.White, fontSize = 13.sp, fontWeight = if(isSelected) FontWeight.Bold else FontWeight.Normal)
                }
            }
        }
    }
}

@Composable
fun MovementPanel(modifier: Modifier = Modifier) {
    var gyroEnabled by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxHeight()
            .background(CardBg, RoundedCornerShape(24.dp))
            .border(1.dp, CardBorder, RoundedCornerShape(24.dp))
            .padding(20.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.VideogameAsset, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Movimiento", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text("Control manual", color = TextGray, fontSize = 12.sp)
            }

            // Switch Giroscopio
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.ScreenRotation, contentDescription = null, tint = TextGray, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = gyroEnabled,
                    onCheckedChange = { gyroEnabled = it },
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

        // D-PAD Joystick Style
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center
        ) {
            JoystickDPad(modifier = Modifier.fillMaxHeight(0.85f))
        }
    }
}

enum class DPadDir { NONE, UP, DOWN, LEFT, RIGHT, CENTER }

@Composable
fun JoystickDPad(modifier: Modifier = Modifier) {
    var pressedDir by remember { mutableStateOf(DPadDir.NONE) }
    
    // Usamos BoxWithConstraints para adaptarnos al contenedor padre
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
                                // Determine angle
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
        // Outer Base
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0xFF2C3140), Color(0xFF161821))
                    ),
                    RoundedCornerShape(32.dp)
                )
                .border(1.dp, Color(0xFF232635), RoundedCornerShape(32.dp))
        )

        // Inner Circle Dashed Guide
        Canvas(modifier = Modifier.fillMaxSize(0.8f)) {
            drawCircle(
                color = Color.White.copy(alpha = 0.2f),
                style = Stroke(
                    width = 2f,
                    pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                )
            )
        }

        val highlightColor = Color(0xFF3B82F6)
        val defaultArrowColor = Color.White
        val arrowSize = 18.dp
        
        // Arrows (Flechas triangulares uniformes en los 4 lados)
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

        // Center Thumbstick
        Box(
            modifier = Modifier
                .size(innerSize)
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0xFF353B4D), Color(0xFF1D212E))
                    ),
                    CircleShape
                )
                .border(2.dp, if(pressedDir == DPadDir.CENTER) highlightColor else Color(0xFF161821), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            // Little cross in the center
            Box(modifier = Modifier.size(16.dp), contentAlignment = Alignment.Center) {
                Box(modifier = Modifier.width(16.dp).height(2.dp).background(Color.White.copy(alpha = 0.5f)))
                Box(modifier = Modifier.width(2.dp).height(16.dp).background(Color.White.copy(alpha = 0.5f)))
                Box(modifier = Modifier.size(6.dp).background(Color.White, CircleShape))
            }
        }
    }
}
}

@Composable
fun TelemetryPanel(modifier: Modifier = Modifier) {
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
                Spacer(modifier = Modifier.width(12.dp))
                Text("Telemetría", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
            
            // Connected Badge (Moved here)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .border(1.dp, Color(0xFF1A382A), CircleShape)
                    .background(Color(0xFF0D1F17), CircleShape)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(GreenActive)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Conectado", color = Color.White, fontSize = 12.sp)
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Velocidad actual box
            Box(
                modifier = Modifier
                    .weight(1.3f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(16.dp))
                    .background(PurpleDarkGradient)
                    .border(1.dp, Color(0xFF4C2A99), RoundedCornerShape(16.dp))
            ) {
                // Background wave simulation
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

                    // Wave line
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
                        Text("1.2", color = Color.White, fontSize = 56.sp, fontWeight = FontWeight.Bold)
                        Text(" m/s", color = TextGray, fontSize = 24.sp, modifier = Modifier.padding(bottom = 10.dp))
                    }
                }
            }

            // Señal y Batería Column
            Column(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Señal Box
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
                        // Custom Signal Icon (bars)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.Bottom, modifier = Modifier.height(24.dp)) {
                            Box(modifier = Modifier.width(4.dp).height(10.dp).background(GreenActive, RoundedCornerShape(2.dp)))
                            Box(modifier = Modifier.width(4.dp).height(16.dp).background(GreenActive, RoundedCornerShape(2.dp)))
                            Box(modifier = Modifier.width(4.dp).height(20.dp).background(GreenActive, RoundedCornerShape(2.dp)))
                            Box(modifier = Modifier.width(4.dp).height(24.dp).background(GreenActive, RoundedCornerShape(2.dp)))
                        }
                        Spacer(modifier = Modifier.width(20.dp))
                        Column {
                            Text("Señal", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text("38 ms", color = TextGray, fontSize = 13.sp)
                        }
                    }
                }

                // Batería Box
                Box(
                    modifier = Modifier
                        .weight(1.3f)
                        .fillMaxWidth()
                        .background(Color(0xFF101C1A), RoundedCornerShape(16.dp))
                        .border(1.dp, Color(0xFF1A382A), RoundedCornerShape(16.dp))
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.Center, modifier = Modifier.fillMaxSize()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.BatteryFull, contentDescription = null, tint = GreenActive, modifier = Modifier.size(28.dp))
                                Spacer(modifier = Modifier.width(12.dp))
                                Text("Batería", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            }
                            Text("82%", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            repeat(5) { i ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(6.dp)
                                        .background(if (i < 4) GreenActive else Color(0xFF1A382A), RoundedCornerShape(3.dp))
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsDialog(
    onDismiss: () -> Unit
) {
    var ipAddress by remember { mutableStateOf("192.168.4.1") }
    var bluetoothDevice by remember { mutableStateOf("ESP32-CAM-CAR") }
    var gyroSensitivity by remember { mutableStateOf(0.7f) }
    var minObstacleDistance by remember { mutableStateOf(30f) }
    var hapticFeedback by remember { mutableStateOf(true) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = CardBg,
            border = BorderStroke(1.dp, CardBorder),
            modifier = Modifier
                .fillMaxWidth(0.75f)
                .wrapContentHeight()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header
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
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Cerrar", tint = TextGray)
                    }
                }

                HorizontalDivider(color = CardBorder)

                // Layout en 2 columnas para pantalla horizontal (Landscape)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    // Columna Izquierda: Conexión
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text("CONEXIÓN & STREAMING", color = Color(0xFF9B65FF), fontSize = 12.sp, fontWeight = FontWeight.Bold)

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

                        OutlinedTextField(
                            value = bluetoothDevice,
                            onValueChange = { bluetoothDevice = it },
                            label = { Text("Dispositivo Bluetooth ESP32") },
                            trailingIcon = {
                                IconButton(onClick = {}) {
                                    Icon(Icons.Rounded.BluetoothSearching, contentDescription = null, tint = GreenActive)
                                }
                            },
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
                    }

                    // Columna Derecha: Sensores y Calibración
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("CALIBRACIÓN Y SENSORES", color = Color(0xFF9B65FF), fontSize = 12.sp, fontWeight = FontWeight.Bold)

                        Column {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Sensibilidad Giroscopio", color = Color.White, fontSize = 13.sp)
                                Text("${(gyroSensitivity * 100).toInt()}%", color = TextGray, fontSize = 13.sp)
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

                        Column {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Alerta Obstáculo", color = Color.White, fontSize = 13.sp)
                                Text("${minObstacleDistance.toInt()} cm", color = TextGray, fontSize = 13.sp)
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
                            Text("Respuesta Háptica", color = Color.White, fontSize = 13.sp)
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
                    }
                }

                HorizontalDivider(color = CardBorder)

                // Acciones
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancelar", color = TextGray)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.background(PurpleGradient, RoundedCornerShape(12.dp))
                    ) {
                        Text("Guardar Ajustes", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
