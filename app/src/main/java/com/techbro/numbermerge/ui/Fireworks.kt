package com.techbro.numbermerge.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * A single spark travelling away from the centre of a burst.
 *
 * The spark keeps its launch speed but loses it to gravity and drag, so the trail
 * curves downwards the way a real shell does.
 */
private class FireworkSpark(
    val angle: Float,
    val speed: Float,
    val color: Color,
    val bornAt: Long,
    val life: Long,
    val radius: Float,
    val drag: Float
) {
    /** Distance travelled from the burst origin. */
    var x = 0f
    var y = 0f
    var vx = 0f
    var vy = 0f
}

/**
 * One explosion: a ring of sparks plus a fading core.
 */
private class Burst(
    val originX: Float,
    val originY: Float,
    val bornAt: Long,
    val sparkCount: Int,
    val color: Color,
    val sparkLife: Long,
    val sparkSpeed: Float
) {
    val sparks = ArrayList<FireworkSpark>(sparkCount)

    fun isFinished(now: Long): Boolean = now - bornAt > sparkLife + 400L
}

/** The visual shape of a burst. */
private enum class BurstStyle {
    /** Evenly spaced sparks forming a perfect ring. */
    Ring,

    /** Randomly scattered sparks filling a soft cloud. */
    Cloud,

    /** A short trailing tail behind the main ring. */
    Willow
}

/**
 * A full-screen layer of continuously bursting fireworks.
 *
 * Bursts are launched on a timer while the composable is composed, so the effect keeps
 * going for as long as the dialog that hosts it stays on screen. Each burst expands
 * into a ring of sparks that decelerate, fall under gravity and fade out.
 */
@Composable
fun FireworksLayer(modifier: Modifier = Modifier) {
    val bursts = remember { ArrayList<Burst>() }
    var frameTime by remember { mutableStateOf(0L) }

    // The animation loop lives in a coroutine so it only runs while the layer is composed.
    LaunchedEffect(Unit) {
        val random = Random(System.currentTimeMillis())
        var nextBurst = withFrameNanos { it } + 180_000_000L

        while (true) {
            val now = withFrameNanos { it }

            // Launch new bursts on a randomised cadence so the rhythm never feels mechanical.
            if (now >= nextBurst) {
                bursts += createBurst(random, now)
                nextBurst = now + (280_000_000L + random.nextInt(320_000_000))
            }

            // Retire bursts that have fully faded.
            bursts.removeAll { it.isFinished(now) }

            frameTime = now
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        drawBursts(bursts, frameTime)
    }
}

/**
 * Creates a burst with a random position, colour and shape.
 *
 * The position is sampled in normalized coordinates so the burst lands in a sensible
 * spot regardless of the canvas size.
 */
private fun createBurst(random: Random, now: Long): Burst {
    val style = when (random.nextInt(10)) {
        0, 1, 2 -> BurstStyle.Cloud
        3, 4 -> BurstStyle.Willow
        else -> BurstStyle.Ring
    }
    val sparkCount = when (style) {
        BurstStyle.Cloud -> 34 + random.nextInt(26)
        BurstStyle.Willow -> 28 + random.nextInt(14)
        BurstStyle.Ring -> 30 + random.nextInt(16)
    }
    val color = pickColor(random)
    return Burst(
        originX = 0.08f + random.nextFloat() * 0.84f,
        originY = 0.12f + random.nextFloat() * 0.58f,
        bornAt = now,
        sparkCount = sparkCount,
        color = color,
        sparkLife = 1_400_000_000L + random.nextInt(700_000_000),
        // A fraction of the canvas width so a burst covers a similar area on every screen.
        sparkSpeed = 0.28f + random.nextFloat() * 0.28f
    ).also { burst ->
        val originAngle = random.nextFloat() * 6.28318f
        for (i in 0 until sparkCount) {
            val angle = when (style) {
                BurstStyle.Ring -> (i.toFloat() / sparkCount) * 6.28318f + originAngle
                BurstStyle.Cloud -> originAngle + (random.nextFloat() - 0.5f) * 6.28318f
                BurstStyle.Willow -> originAngle + (random.nextFloat() - 0.5f) * 1.6f
            }
            val speedFactor = when (style) {
                BurstStyle.Ring -> 0.85f + random.nextFloat() * 0.3f
                BurstStyle.Cloud -> 0.45f + random.nextFloat() * 0.75f
                BurstStyle.Willow -> 0.55f + random.nextFloat() * 0.5f
            }
            val spark = FireworkSpark(
                angle = angle,
                speed = burst.sparkSpeed * speedFactor,
                color = if (random.nextFloat() < 0.25f) {
                    Color.White
                } else {
                    color
                },
                bornAt = now,
                life = burst.sparkLife,
                radius = 0.004f + random.nextFloat() * 0.005f,
                drag = 0.55f + random.nextFloat() * 0.45f
            )
            burst.sparks += spark
        }
    }
}

/** The palette bursts cycle through. */
private val FireworkColors = listOf(
    Color(0xFFFF3B30),
    Color(0xFFFBBF24),
    Color(0xFF34C759),
    Color(0xFF38BDF8),
    Color(0xFF8B5CF6),
    Color(0xFFFF6EC7),
    Color(0xFF22E05A),
    Color(0xFFF97316)
)

private fun pickColor(random: Random): Color = FireworkColors[random.nextInt(FireworkColors.size)]

/**
 * Draws every live burst.
 *
 * Burst origins are stored in normalized coordinates, so they are resolved against the
 * current canvas size here.
 */
private fun DrawScope.drawBursts(bursts: List<Burst>, now: Long) {
    val width = size.width
    val height = size.height
    if (width <= 0f || height <= 0f) return

    // Sparks travel and fall in units of the canvas width so the effect looks the same
    // on a phone and on a tablet.
    val scale = width
    val gravity = width * 0.55f

    bursts.forEach { burst ->
        val originX = burst.originX * width
        val originY = burst.originY * height
        val age = now - burst.bornAt
        if (age < 0) return@forEach

        // A short expanding flash at the moment of the burst.
        val flashT = (age / 220_000_000f).coerceIn(0f, 1f)
        if (flashT < 1f) {
            val flashAlpha = (1f - flashT) * 0.85f
            val flashRadius = width * (0.008f + flashT * 0.045f)
            drawCircle(
                color = burst.color.copy(alpha = flashAlpha),
                radius = flashRadius,
                center = Offset(originX, originY)
            )
            drawCircle(
                color = Color.White.copy(alpha = flashAlpha * 0.7f),
                radius = flashRadius * 0.45f,
                center = Offset(originX, originY)
            )
        }

        burst.sparks.forEach { spark ->
            // Approximate the motion by integrating from the spark's launch time.
            simulate(spark, now, scale, gravity)

            val lifeT = ((now - spark.bornAt).toFloat() / spark.life).coerceIn(0f, 1f)
            if (lifeT >= 1f) return@forEach

            // Sparks fade out towards the end of their life.
            val alpha = when {
                lifeT < 0.12f -> lifeT / 0.12f
                else -> 1f - (lifeT - 0.12f) / 0.88f
            }
            val px = originX + spark.x
            val py = originY + spark.y
            if (px < -40f || px > width + 40f || py < -40f || py > height + 40f) return@forEach

            drawCircle(
                color = spark.color.copy(alpha = alpha.coerceIn(0f, 1f)),
                radius = spark.radius * width * (1f - lifeT * 0.45f),
                center = Offset(px, py)
            )
        }
    }
}

/**
 * Integrates a spark's ballistic path from its launch point up to [now].
 *
 * Sparks are simulated with fixed steps so the result is deterministic and independent
 * of how many frames were skipped. [scale] converts the normalised launch speed into
 * pixels for the current canvas.
 */
private fun simulate(spark: FireworkSpark, now: Long, scale: Float, gravity: Float) {
    spark.x = 0f
    spark.y = 0f
    spark.vx = cos(spark.angle) * spark.speed * scale
    spark.vy = sin(spark.angle) * spark.speed * scale

    val elapsed = ((now - spark.bornAt) / 1_000_000_000f).coerceAtLeast(0f)
    val step = 1f / 60f
    var remaining = elapsed
    while (remaining > 0f) {
        val dt = if (remaining > step) step else remaining
        val damping = (1f - spark.drag * dt).coerceAtLeast(0f)
        spark.vx *= damping
        spark.vy = spark.vy * damping + gravity * dt
        spark.x += spark.vx * dt
        spark.y += spark.vy * dt
        remaining -= dt
    }
}
