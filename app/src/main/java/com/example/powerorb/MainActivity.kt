package com.example.powerorb

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.random.Random

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color.Black
                ) {
                    PowerOrbApp()
                }
            }
        }
    }
}

// Simple mutable class for Orb state
class Orb(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val color: Color,
    val radius: Float
)

const val MAX_ORBS = 60

@Composable
fun PowerOrbApp() {
    var number by remember { mutableLongStateOf(1L) }
    val orbs = remember { mutableStateListOf<Orb>() }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var frameTime by remember { mutableLongStateOf(0L) }

    // Initialize with one orb
    LaunchedEffect(Unit) {
        if (orbs.isEmpty()) {
            orbs.add(
                Orb(
                    x = 500f, y = 800f,
                    vx = Random.nextFloat() * 2 - 1,
                    vy = Random.nextFloat() * 2 - 1,
                    color = Color.Cyan,
                    radius = 80f
                )
            )
        }
    }

    // Animation Loop
    LaunchedEffect(Unit) {
        while (true) {
            withFrameMillis { time ->
                frameTime = time // Force recomposition
                orbs.forEach { orb ->
                    orb.x += orb.vx
                    orb.y += orb.vy

                    // Bounce off walls (if canvasSize is known)
                    if (canvasSize.width > 0) {
                        if (orb.x < orb.radius) {
                            orb.x = orb.radius
                            orb.vx = -orb.vx
                        } else if (orb.x > canvasSize.width - orb.radius) {
                            orb.x = canvasSize.width - orb.radius
                            orb.vx = -orb.vx
                        }
                        
                        if (orb.y < orb.radius) {
                            orb.y = orb.radius
                            orb.vy = -orb.vy
                        } else if (orb.y > canvasSize.height - orb.radius) {
                            orb.y = canvasSize.height - orb.radius
                            orb.vy = -orb.vy
                        }
                    }
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { canvasSize = it }
            .pointerInput(Unit) {
                detectTapGestures(onTap = {
                    number *= 2

                    // Split logic
                    // If we haven't reached max orbs, double the count of orbs or add some
                    // Rule: "Split into 2". Visually: 1 -> 2, 2 -> 4...
                    // But we cap at MAX_ORBS.
                    
                    val currentCount = orbs.size
                    val capacity = MAX_ORBS - currentCount
                    
                    if (capacity > 0) {
                        // We want to double the orbs if possible, or fill up to MAX
                        val newOrbsNeeded = currentCount.coerceAtMost(capacity)
                        
                        // Create new orbs from existing ones
                        val newOrbs = mutableListOf<Orb>()
                        for (i in 0 until newOrbsNeeded) {
                            val parent = orbs[i]
                            // parent splits? simple approach: spawn a new one near parent
                            newOrbs.add(
                                Orb(
                                    x = parent.x,
                                    y = parent.y,
                                    vx = Random.nextFloat() * 6 - 3,
                                    vy = Random.nextFloat() * 6 - 3,
                                    color = generateRandomColor(),
                                    radius = (parent.radius * 0.9f).coerceAtLeast(20f)
                                )
                            )
                            // Poke parent too
                            parent.vx = Random.nextFloat() * 6 - 3
                            parent.vy = Random.nextFloat() * 6 - 3
                            // Reduce parent size slightly too
                            // parent.radius = ... (val property, can't change unless var)
                            // For simplicity, kept radius constant in first impl, but creating new ones smaller looks cool.
                        }
                        orbs.addAll(newOrbs)
                    }
                })
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Read frameTime to ensure redraw happens
            val _trigger = frameTime
            
            orbs.forEach { orb ->
                drawGlowOrb(orb)
            }
        }

        // Number Display
        Text(
            text = number.toString(),
            color = Color.White,
            fontSize = 64.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.Center)
        )

        // Reset Button
        Button(
            onClick = {
                number = 1
                orbs.clear()
                orbs.add(
                    Orb(
                        x = canvasSize.width / 2f,
                        y = canvasSize.height / 2f,
                        vx = Random.nextFloat() * 2 - 1,
                        vy = Random.nextFloat() * 2 - 1,
                        color = Color.Cyan,
                        radius = 80f
                    )
                )
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(32.dp)
        ) {
            Text("Right to 1")
        }
    }
}

fun DrawScope.drawGlowOrb(orb: Orb) {
    val brush = Brush.radialGradient(
        colors = listOf(orb.color.copy(alpha = 0.8f), Color.Transparent),
        center = Offset(orb.x, orb.y),
        radius = orb.radius
    )
    drawCircle(
        brush = brush,
        radius = orb.radius,
        center = Offset(orb.x, orb.y)
    )
    // Draw a small bright core
    drawCircle(
        color = Color.White,
        radius = orb.radius * 0.2f,
        center = Offset(orb.x, orb.y)
    )
}

fun generateRandomColor(): Color {
    return Color(
        red = Random.nextFloat(),
        green = Random.nextFloat(),
        blue = Random.nextFloat(),
        alpha = 1f
    )
}
