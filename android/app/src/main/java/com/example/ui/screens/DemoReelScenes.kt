package com.example.ui.screens

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.MarigoldGold
import com.example.ui.theme.SaffronBright
import com.example.ui.theme.SaffronPrimary
import com.example.util.DemoSfx
import kotlin.math.sin

// Ultra-crisp Keynote / After-Effects style cubic curves
private val WhipEase = CubicBezierEasing(0.16f, 1.0f, 0.24f, 1.0f)
private val SpringPop = CubicBezierEasing(0.20f, 1.26f, 0.36f, 1.0f)

enum class ReelVisualTheme(val label: String) {
    MIDNIGHT_NEON("Cinema Dark"),
    STUDIO_IVORY("Studio Light")
}

@Immutable
data class DemoReelChapter(
    val id: Int,
    val tag: String,
    val title: String,
    val durationMs: Long,
    val voiceoverScript: String,
    val caption: String,
    val accent: Color,
    val entrySfx: DemoSfx,
    val midSfx: DemoSfx? = null,
    val midSfxAt: Float = 0.45f,
    val lateSfx: DemoSfx? = null,
    val lateSfxAt: Float = 0.80f
)

// Exact 6-Shot Reference Choreography — fast, clean, high-contrast 3D phone motion design (~25s total)
val VYAPAR_DEMO_CHAPTERS = listOf(
    DemoReelChapter(
        id = 0,
        tag = "01 • SPEAK YOUR STORE",
        title = "Speak Your Store",
        durationMs = 4200L,
        voiceoverScript = "Speak your store. One voice OS for sales, ONDC, and GST.",
        caption = "Speak Your Store — Live Cashflow, Catalog & GST in One OS.",
        accent = EmeraldVerified,
        entrySfx = DemoSfx.IMPACT,
        midSfx = DemoSfx.POP,
        midSfxAt = 0.45f
    ),
    DemoReelChapter(
        id = 1,
        tag = "02 • HEY VYAPAR AI",
        title = "Command By Voice",
        durationMs = 4400L,
        voiceoverScript = "Say Hey Vyapar. Twelve millisecond edge AI runs everything hands-free.",
        caption = "Command By Voice — 12ms On-Device Jarvis AI across 4 Indian dialects.",
        accent = SaffronBright,
        entrySfx = DemoSfx.WHOOSH,
        midSfx = DemoSfx.POP,
        midSfxAt = 0.50f
    ),
    DemoReelChapter(
        id = 2,
        tag = "03 • INSTANT ALERTS",
        title = "Get The Alert",
        durationMs = 4300L,
        voiceoverScript = "Get instant UPI Soundbox alerts, or quiet inbox routing when busy.",
        caption = "Get The Alert — Live UPI Soundbox & Smart Busy-Mode Inbox.",
        accent = EmeraldVerified,
        entrySfx = DemoSfx.WHOOSH,
        midSfx = DemoSfx.CHIME,
        midSfxAt = 0.34f
    ),
    DemoReelChapter(
        id = 3,
        tag = "04 • CASHFLOW & ITC",
        title = "Follow The Money",
        durationMs = 4400L,
        voiceoverScript = "Follow every rupee. Snap bills for auto-restock, GST credit, and OCEN loans.",
        caption = "Follow The Money — Bill Scanner, GST ITC & OCEN 4.0 Credit.",
        accent = MarigoldGold,
        entrySfx = DemoSfx.IMPACT,
        midSfx = DemoSfx.POP,
        midSfxAt = 0.48f,
        lateSfx = DemoSfx.RISER,
        lateSfxAt = 0.78f
    ),
    DemoReelChapter(
        id = 4,
        tag = "05 • ONE-TAP ACTION",
        title = "Make The Call",
        durationMs = 4500L,
        voiceoverScript = "Confirm with a tap or your voice. Works even offline in Airplane Mode.",
        caption = "Make The Call — Confirm ONDC, Offers & Dukaan Close Even Offline.",
        accent = SaffronPrimary,
        entrySfx = DemoSfx.WHOOSH,
        midSfx = DemoSfx.CLICK,
        midSfxAt = 0.54f,
        lateSfx = DemoSfx.CHIME,
        lateSfxAt = 0.64f
    ),
    DemoReelChapter(
        id = 5,
        tag = "06 • VYAPARFLOW",
        title = "VyaparFlow",
        durationMs = 4800L,
        voiceoverScript = "VyaparFlow. Built for 63 million Bharat merchants.",
        caption = "VyaparFlow — Voice-First Commerce & GST OS for Bharat.",
        accent = EmeraldVerified,
        entrySfx = DemoSfx.IMPACT,
        midSfx = DemoSfx.CHIME,
        midSfxAt = 0.32f
    )
)

private fun whip(progress: Float, start: Float, end: Float): Float {
    val raw = ((progress - start) / (end - start).coerceAtLeast(0.001f)).coerceIn(0f, 1f)
    return WhipEase.transform(raw)
}

private fun pop(progress: Float, start: Float, end: Float): Float {
    val raw = ((progress - start) / (end - start).coerceAtLeast(0.001f)).coerceIn(0f, 1f)
    return SpringPop.transform(raw)
}

@Composable
fun DemoReelSceneStage(
    chapterIndex: Int,
    progress: Float,
    beatPulse: Float,
    reelTheme: ReelVisualTheme,
    onExploreApp: () -> Unit
) {
    val isLight = reelTheme == ReelVisualTheme.STUDIO_IVORY
    val titleColor = if (isLight) Color(0xFF2B0F11) else Color.White

    when (chapterIndex) {
        0 -> Shot1TriplePhoneCarousel(progress, beatPulse, titleColor)
        1 -> Shot2TiltedPhoneAndSideTitle(progress, beatPulse, titleColor)
        2 -> Shot3GetTheAlertDrop(progress, beatPulse, titleColor)
        3 -> Shot4FollowTheMoneyRadar(progress, beatPulse, titleColor)
        4 -> Shot5MakeTheCallFingerTap(progress, beatPulse, titleColor)
        else -> Shot6MinimalistLogoFinale(progress, beatPulse, titleColor, onExploreApp)
    }
}

// =========================================================================
// REUSABLE SLEEK DARK BEVELED PHONE CHASSIS (Matches Reference Video Frame)
// =========================================================================
@Composable
private fun SleekPhoneMockup(
    width: Dp,
    height: Dp,
    modifier: Modifier = Modifier,
    borderGlow: Color = Color.White.copy(alpha = 0.24f),
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .width(width)
            .height(height)
            .clip(RoundedCornerShape(30.dp))
            .background(Color(0xFF0A0D12))
            .border(1.8.dp, borderGlow, RoundedCornerShape(30.dp))
            .padding(9.dp)
    ) {
        // Inner OLED screen
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(23.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF10161F), Color(0xFF090D12))
                    )
                )
        ) {
            content()

            // Crisp iOS/Android Dynamic Island pill at top center
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 6.dp)
                    .width(46.dp)
                    .height(11.dp)
                    .clip(CircleShape)
                    .background(Color.Black)
            )
        }
    }
}

// =========================================================================
// SHOT 1 (0:00-0:02): "Speak Your Store" — 3-Phone Fanned Carousel Hero!
// Mirrors reference video's "Find The Market" 3-phone layout
// =========================================================================
@Composable
private fun Shot1TriplePhoneCarousel(
    progress: Float,
    beatPulse: Float,
    titleColor: Color
) {
    val enter = whip(progress, 0.00f, 0.34f)
    val fanSpread = whip(progress, 0.08f, 0.55f)
    val subtleZoom = 1f + progress * 0.055f + beatPulse * 0.014f

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Speak Your Store",
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.8).sp,
            color = titleColor,
            modifier = Modifier
                .padding(bottom = 26.dp)
                .graphicsLayer {
                    alpha = enter
                    translationY = (1f - enter) * -28f
                }
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(355.dp),
            contentAlignment = Alignment.Center
        ) {
            // LEFT FANNED PHONE (tilted outward, dimmed — Catalog SKUs)
            SleekPhoneMockup(
                width = 162.dp,
                height = 310.dp,
                borderGlow = Color.White.copy(alpha = 0.14f),
                modifier = Modifier.graphicsLayer {
                    translationX = -118.dp.toPx() * fanSpread
                    translationY = 18.dp.toPx()
                    rotationY = 26f * fanSpread
                    rotationZ = -4f * fanSpread
                    cameraDistance = 12f * density
                    scaleX = 0.84f * subtleZoom
                    scaleY = 0.84f * subtleZoom
                    alpha = 0.64f * enter
                }
            ) {
                PhoneDashboardScreen(
                    headline = "Live Catalog",
                    bigNumber = "14 SKUs",
                    delta = "ONDC + WhatsApp",
                    rows = listOf("Cotton Kurta" to "₹850", "Brass Diya" to "₹540", "Silk Dupatta" to "₹1,250")
                )
            }

            // RIGHT FANNED PHONE (tilted outward, dimmed — GST Khata)
            SleekPhoneMockup(
                width = 162.dp,
                height = 310.dp,
                borderGlow = Color.White.copy(alpha = 0.14f),
                modifier = Modifier.graphicsLayer {
                    translationX = 118.dp.toPx() * fanSpread
                    translationY = 18.dp.toPx()
                    rotationY = -26f * fanSpread
                    rotationZ = 4f * fanSpread
                    cameraDistance = 12f * density
                    scaleX = 0.84f * subtleZoom
                    scaleY = 0.84f * subtleZoom
                    alpha = 0.56f * enter
                }
            ) {
                PhoneDashboardScreen(
                    headline = "GST ITC Saved",
                    bigNumber = "₹2,480",
                    delta = "GSTR-1 Ready",
                    rows = listOf("CGST 2.5%" to "₹1,240", "SGST 2.5%" to "₹1,240", "OCEN Score" to "842")
                )
            }

            // CENTER HERO PHONE (upright, razor-sharp, glowing bezel — Total Sales Balance)
            SleekPhoneMockup(
                width = 186.dp,
                height = 345.dp,
                borderGlow = EmeraldVerified.copy(alpha = 0.55f),
                modifier = Modifier.graphicsLayer {
                    translationY = (1f - enter) * 90f
                    scaleX = (0.86f + 0.14f * enter) * subtleZoom
                    scaleY = (0.86f + 0.14f * enter) * subtleZoom
                    alpha = enter
                }
            ) {
                PhoneDashboardScreen(
                    headline = "Today's Revenue",
                    bigNumber = "₹54,200",
                    delta = "+18.4% • 120 FPS",
                    rows = listOf("UPI QR Sales" to "+₹38,400", "ONDC Orders" to "+₹11,200", "Udhaar Paid" to "+₹4,600"),
                    highlightAccent = true
                )
            }
        }
    }
}

@Composable
private fun PhoneDashboardScreen(
    headline: String,
    bigNumber: String,
    delta: String,
    rows: List<Pair<String, String>>,
    highlightAccent: Boolean = false
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 26.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(headline, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.62f), fontSize = 10.sp)
            Text(bigNumber, fontSize = 24.sp, fontWeight = FontWeight.Black, color = Color.White)
            Text(delta, style = MaterialTheme.typography.labelSmall, color = EmeraldVerified, fontWeight = FontWeight.Bold, fontSize = 10.sp)
        }

        // Quick Pill Row
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Surface(color = if (highlightAccent) SaffronPrimary else Color.White.copy(alpha = 0.10f), shape = CircleShape) {
                Text("Voice", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
            }
            Surface(color = Color.White.copy(alpha = 0.10f), shape = CircleShape) {
                Text("ONDC", color = Color.White.copy(alpha = 0.85f), fontSize = 9.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
            }
            Surface(color = Color.White.copy(alpha = 0.10f), shape = CircleShape) {
                Text("GST", color = Color.White.copy(alpha = 0.85f), fontSize = 9.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.fillMaxWidth()) {
            rows.forEach { (k, v) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.06f))
                        .padding(horizontal = 8.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(k, color = Color.White.copy(alpha = 0.86f), fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(v, color = EmeraldVerified, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// =========================================================================
// SHOT 2 (0:02-0:04): "Command By Voice" — Dramatic 3D Whip-Tilt Left + Side Headline!
// Mirrors reference video's "Track The Traders" angled 3D phone on left + text on right
// =========================================================================
@Composable
private fun Shot2TiltedPhoneAndSideTitle(
    progress: Float,
    beatPulse: Float,
    titleColor: Color
) {
    val whipIn = whip(progress, 0.00f, 0.36f)
    val textIn = whip(progress, 0.18f, 0.48f)
    val badgePop = pop(progress, 0.36f, 0.66f)

    // Starts aggressively tilted from right edge, whips into crisp angled showcase on left!
    val tx = ((1f - whipIn) * 140f) - 48f
    val rotZ = (1f - whipIn) * 22f - 4f
    val rotY = 22f + sin(progress * 4.5f).toFloat() * 4f

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        // Angled 3D Phone positioned left-of-center
        SleekPhoneMockup(
            width = 196.dp,
            height = 356.dp,
            borderGlow = SaffronBright.copy(alpha = 0.55f),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 18.dp)
                .graphicsLayer {
                    translationX = tx
                    rotationZ = rotZ
                    rotationY = rotY
                    cameraDistance = 11f * density
                    val s = 0.92f + 0.08f * whipIn + beatPulse * 0.015f
                    scaleX = s
                    scaleY = s
                }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 28.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Hey Vyapar", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text("12ms AI", color = EmeraldVerified, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                }

                // 3 Circular Glowing Action Avatars (direct homage to the 3 circles in reference frame 0:03!)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            val s = 0.78f + 0.22f * badgePop
                            scaleX = s
                            scaleY = s
                        },
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    CircularMetricOrb(Icons.Filled.Mic, "Voice", "12ms", SaffronPrimary)
                    CircularMetricOrb(Icons.Filled.Storefront, "ONDC", "+20 SKU", EmeraldVerified)
                    CircularMetricOrb(Icons.Filled.ReceiptLong, "GST", "HSN OK", MarigoldGold)
                }

                // Live Autonomous Execution Rows
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    PhoneLiveRow("Jaipur Cotton Kurta", "Published • ₹850", "+20 pcs")
                    PhoneLiveRow("Ramesh GST Sale", "UPI Verified", "+₹1,700")
                    PhoneLiveRow("Shiprocket Pickup", "10 AM Booked", "AWB ✓")
                }
            }
        }

        // Crisp Minimalist Side Title on the Right (matches "Track The Traders")
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 18.dp)
                .width(156.dp)
                .graphicsLayer {
                    alpha = textIn
                    translationX = (1f - textIn) * 44f
                },
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = "Command\nBy Voice",
                fontSize = 26.sp,
                lineHeight = 30.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.6).sp,
                color = titleColor,
                textAlign = TextAlign.End
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "“Hey Vyapar”\n4 Indian Dialects",
                style = MaterialTheme.typography.labelMedium,
                color = SaffronBright,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.End
            )
        }
    }
}

@Composable
private fun CircularMetricOrb(icon: ImageVector, label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.22f))
                .border(1.5.dp, color, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
        }
        Text(label, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        Text(value, color = EmeraldVerified, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun PhoneLiveRow(title: String, sub: String, right: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.07f))
            .padding(horizontal = 9.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(sub, color = Color.White.copy(alpha = 0.6f), fontSize = 8.5.sp, maxLines = 1)
        }
        Text(right, color = EmeraldVerified, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
    }
}

// =========================================================================
// SHOT 3 (0:05-0:06): "Get The Alert" — Centered Phone + Glowing Floating Notification Drop!
// Mirrors reference video's "Get The Alert" floating notification banner over the phone
// =========================================================================
@Composable
private fun Shot3GetTheAlertDrop(
    progress: Float,
    beatPulse: Float,
    titleColor: Color
) {
    val phoneIn = whip(progress, 0.00f, 0.26f)
    val bannerDrop = pop(progress, 0.26f, 0.54f)

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Get The Alert",
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.8).sp,
            color = titleColor,
            modifier = Modifier
                .padding(bottom = 22.dp)
                .graphicsLayer { alpha = phoneIn }
        )

        Box(contentAlignment = Alignment.TopCenter) {
            SleekPhoneMockup(
                width = 216.dp,
                height = 356.dp,
                borderGlow = Color.White.copy(alpha = 0.26f),
                modifier = Modifier.graphicsLayer {
                    scaleX = 0.90f + 0.10f * phoneIn
                    scaleY = 0.90f + 0.10f * phoneIn
                    alpha = phoneIn
                }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp, vertical = 32.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(modifier = Modifier.height(64.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        CircularMetricOrb(Icons.Filled.QrCode2, "UPI POS", "LIVE", EmeraldVerified)
                        CircularMetricOrb(Icons.Filled.GraphicEq, "Soundbox", "ON", SaffronBright)
                        CircularMetricOrb(Icons.Filled.LocalShipping, "ONDC", "3 New", MarigoldGold)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        PhoneLiveRow("Suresh Textiles", "Udhaar Settled via UPI", "+₹1,850")
                        PhoneLiveRow("Pune ONDC Order", "2x Cotton Kurta • Paid", "+₹1,700")
                    }
                }
            }

            // BOLD FLOATING GLASS PUSH NOTIFICATION DROPPING OVER THE PHONE (signature frame 0:05!)
            Box(
                modifier = Modifier
                    .padding(top = 42.dp)
                    .width(248.dp)
                    .graphicsLayer {
                        translationY = (1f - bannerDrop) * -58f
                        val s = 0.84f + 0.16f * bannerDrop + beatPulse * 0.02f
                        scaleX = s
                        scaleY = s
                        alpha = bannerDrop.coerceIn(0f, 1f)
                    }
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF4B1D21), Color(0xFF2B0F11))))
                    .border(1.4.dp, EmeraldVerified.copy(alpha = 0.85f), RoundedCornerShape(18.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(EmeraldVerified.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = EmeraldVerified, modifier = Modifier.size(19.dp))
                    }
                    Column {
                        Text("UPI Payment Cleared • ₹1,850", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                        Text("Suresh Textiles • Soundbox spoke ✓", color = Color(0xFF9CD3B1), fontSize = 10.sp)
                    }
                }
            }
        }
    }
}

// =========================================================================
// SHOT 4 (0:07-0:08): "Follow The Money" — Concentric Radar Rings + Floating Side Icon Badges!
// Mirrors reference video's "Follow The Money" centered phone with radiating circles & target icon
// =========================================================================
@Composable
private fun Shot4FollowTheMoneyRadar(
    progress: Float,
    beatPulse: Float,
    titleColor: Color
) {
    val expand = whip(progress, 0.00f, 0.34f)
    val sideIcons = pop(progress, 0.28f, 0.58f)

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        // Concentric Glowing Radar Rings Radiating Behind Phone (exact reference frame 0:08!)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height * 0.54f)
            val baseR = size.minDimension * 0.24f
            for (r in 1..4) {
                val radius = baseR * r * (0.72f + 0.28f * expand) + beatPulse * 10f
                val alpha = (0.34f - r * 0.06f).coerceAtLeast(0.06f) * expand
                drawCircle(
                    color = EmeraldVerified.copy(alpha = alpha),
                    radius = radius,
                    center = c,
                    style = Stroke(width = 1.6.dp.toPx())
                )
            }
        }

        // Left Floating Target / GST ITC Badge (matches floating white target on left at 0:08!)
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 12.dp, top = 60.dp)
                .size(54.dp)
                .graphicsLayer {
                    alpha = sideIcons.coerceIn(0f, 1f)
                    val s = 0.5f + 0.5f * sideIcons + beatPulse * 0.05f
                    scaleX = s
                    scaleY = s
                }
                .clip(CircleShape)
                .background(Color(0xFF3A1517))
                .border(1.6.dp, EmeraldVerified, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.TrendingUp, contentDescription = null, tint = EmeraldVerified, modifier = Modifier.size(26.dp))
        }

        // Right Floating OCEN Credit Badge (matches edge icon on right at 0:08!)
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp, top = 60.dp)
                .size(54.dp)
                .graphicsLayer {
                    alpha = sideIcons.coerceIn(0f, 1f)
                    val s = 0.5f + 0.5f * sideIcons + beatPulse * 0.05f
                    scaleX = s
                    scaleY = s
                }
                .clip(CircleShape)
                .background(Color(0xFF2B0F11))
                .border(1.6.dp, MarigoldGold, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.AccountBalance, contentDescription = null, tint = MarigoldGold, modifier = Modifier.size(25.dp))
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Follow The Money",
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.8).sp,
                color = titleColor,
                modifier = Modifier
                    .padding(bottom = 22.dp)
                    .graphicsLayer { alpha = expand }
            )

            SleekPhoneMockup(
                width = 212.dp,
                height = 348.dp,
                borderGlow = EmeraldVerified.copy(alpha = 0.65f),
                modifier = Modifier.graphicsLayer {
                    val s = 0.80f + 0.20f * expand
                    scaleX = s
                    scaleY = s
                    alpha = expand
                }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 13.dp, vertical = 28.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Khata & GST", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text("OCEN 842", color = MarigoldGold, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                    }

                    // Mini 7-Day Cashflow Bar Strip
                    val bars = listOf(0.45f, 0.62f, 0.52f, 0.78f, 0.70f, 0.92f, 1.0f)
                    Canvas(modifier = Modifier.fillMaxWidth().height(70.dp)) {
                        val slot = size.width / 7f
                        for (i in bars.indices) {
                            val h = size.height * bars[i] * expand
                            drawRoundRect(
                                color = if (i == 6) SaffronBright else EmeraldVerified,
                                topLeft = Offset(i * slot + 4f, size.height - h),
                                size = Size(slot - 8f, h),
                                cornerRadius = CornerRadius(6f, 6f)
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        PhoneLiveRow("Net Profit", "Today's Khata", "+₹38,420")
                        PhoneLiveRow("Wholesaler ITC", "Bill Scan Saved", "+₹2,480")
                        PhoneLiveRow("OCEN Credit", "11.2% Pre-Approved", "₹2.50L")
                    }
                }
            }
        }
    }
}

// =========================================================================
// SHOT 5 (0:09-0:11): "Make The Call" — Side Title + Live Animated Hand Tapping "Yes"!
// Mirrors reference video's iconic "Make The Call" with stylized finger tapping the Yes button
// =========================================================================
@Composable
private fun Shot5MakeTheCallFingerTap(
    progress: Float,
    beatPulse: Float,
    titleColor: Color
) {
    val enter = whip(progress, 0.00f, 0.28f)
    val fingerRise = whip(progress, 0.22f, 0.52f)
    val tapped = progress >= 0.54f
    val tapBounce = if (tapped) pop(progress, 0.54f, 0.74f) else 0f

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        // Crisp Minimalist Title on LEFT (exact match to "Make The Call" at 0:09!)
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 18.dp)
                .width(136.dp)
                .graphicsLayer {
                    alpha = enter
                    translationX = (1f - enter) * -36f
                }
        ) {
            Text(
                text = "Make\nThe Call",
                fontSize = 27.sp,
                lineHeight = 31.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.6).sp,
                color = titleColor
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (tapped) "Confirmed ✓\nSynced Live!" else "Voice or 1-Tap\nEven Offline",
                style = MaterialTheme.typography.labelMedium,
                color = if (tapped) EmeraldVerified else SaffronBright,
                fontWeight = FontWeight.Bold
            )
        }

        // Sleek Phone on RIGHT with Yes/No confirmation card + rising stylized hand tapping "Yes"!
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            SleekPhoneMockup(
                width = 202.dp,
                height = 348.dp,
                borderGlow = if (tapped) EmeraldVerified else SaffronBright.copy(alpha = 0.55f),
                modifier = Modifier.graphicsLayer {
                    translationY = (1f - enter) * 60f
                    alpha = enter
                }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 13.dp, vertical = 28.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Jarvis Confirmation", color = Color.White.copy(alpha = 0.65f), fontSize = 10.sp)

                    // Confirmation Action Card (exact Yes / No pill layout from frame 0:09-0:10!)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(16.dp))
                            .padding(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Publish 20 Cotton Kurtas & Book 10 AM Pickup?",
                                color = Color.White,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 15.sp
                            )
                            // Progress bar
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.15f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(if (tapped) 1f else 0.72f)
                                        .height(5.dp)
                                        .clip(CircleShape)
                                        .background(EmeraldVerified)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                // Glowing "Yes" Button that physically depresses when the finger taps it!
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(34.dp)
                                        .graphicsLayer {
                                            val press = if (progress in 0.52f..0.62f) 0.90f else 1f
                                            scaleX = press
                                            scaleY = press
                                        }
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (tapped) EmeraldVerified else EmeraldVerified.copy(alpha = 0.25f))
                                        .border(1.2.dp, EmeraldVerified, RoundedCornerShape(10.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (tapped) "Live ✓" else "Yes",
                                        color = if (tapped) Color(0xFF241013) else EmeraldVerified,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(SaffronPrimary.copy(alpha = 0.16f))
                                        .border(1.dp, SaffronPrimary.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("Edit", color = SaffronBright, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // Post-tap instant badge
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer { alpha = if (tapped) tapBounce.coerceIn(0f, 1f) else 0.35f }
                            .clip(RoundedCornerShape(12.dp))
                            .background(EmeraldDeep)
                            .padding(9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = EmeraldVerified, modifier = Modifier.size(16.dp))
                        Text(
                            text = if (tapped) "ONDC + GST + Pickup Done!" else "Ready to execute",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // STYLIZED ANIMATED POINTING HAND RISING UP TO TAP "Yes" (exact reference frame 0:09-0:10!)
            Canvas(
                modifier = Modifier
                    .size(92.dp)
                    .offset(
                        x = (-32).dp,
                        y = (115f - fingerRise * 70f + if (progress in 0.52f..0.60f) 4f else 0f).dp
                    )
                    .graphicsLayer {
                        alpha = fingerRise
                    }
            ) {
                // Tap ripple ring right under fingertip on click!
                if (tapped && progress < 0.78f) {
                    val rip = ((progress - 0.54f) / 0.24f).coerceIn(0f, 1f)
                    drawCircle(
                        color = EmeraldVerified.copy(alpha = (1f - rip) * 0.85f),
                        radius = size.width * (0.12f + rip * 0.38f),
                        center = Offset(size.width * 0.44f, size.height * 0.14f),
                        style = Stroke(width = 2.6.dp.toPx())
                    )
                }
                val skin = Color(0xFFE2B4AE)
                val outline = Color(0xFF2B0F11)
                // Index finger pointing straight up
                drawRoundRect(
                    color = skin,
                    topLeft = Offset(size.width * 0.34f, size.height * 0.08f),
                    size = Size(size.width * 0.18f, size.height * 0.48f),
                    cornerRadius = CornerRadius(18f, 18f)
                )
                // Folded fingers + palm silhouette
                drawRoundRect(
                    color = skin,
                    topLeft = Offset(size.width * 0.24f, size.height * 0.44f),
                    size = Size(size.width * 0.54f, size.height * 0.46f),
                    cornerRadius = CornerRadius(24f, 24f)
                )
                // Subtle finger crease lines for crisp illustrated vector feel
                drawLine(outline.copy(alpha = 0.35f), Offset(size.width * 0.52f, size.height * 0.45f), Offset(size.width * 0.52f, size.height * 0.65f), 2f)
                drawLine(outline.copy(alpha = 0.35f), Offset(size.width * 0.64f, size.height * 0.47f), Offset(size.width * 0.64f, size.height * 0.65f), 2f)
            }
        }
    }
}

// =========================================================================
// SHOT 6 (0:12): PURE MINIMALIST GLOWING LOGO REVEAL ON DEEP STUDIO CANVAS!
// Mirrors reference video's iconic solo glowing blue logo on pure dark background
// =========================================================================
@Composable
private fun Shot6MinimalistLogoFinale(
    progress: Float,
    beatPulse: Float,
    titleColor: Color,
    onExploreApp: () -> Unit
) {
    val logoPop = pop(progress, 0.00f, 0.32f)
    val textIn = whip(progress, 0.24f, 0.54f)
    val ctaIn = whip(progress, 0.48f, 0.78f)

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        // Pure Soft Centered Halo Spotlight behind Logo (exact frame 0:12 aesthetic!)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height * 0.43f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        EmeraldVerified.copy(alpha = (0.34f + beatPulse * 0.12f) * logoPop.coerceIn(0f, 1f)),
                        SaffronPrimary.copy(alpha = 0.10f * logoPop.coerceIn(0f, 1f)),
                        Color.Transparent
                    ),
                    center = c,
                    radius = size.minDimension * 0.55f
                ),
                radius = size.minDimension * 0.55f,
                center = c
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 24.dp)
        ) {
            // Iconic Solo Glowing Emblem
            Box(
                modifier = Modifier
                    .size(104.dp)
                    .graphicsLayer {
                        alpha = logoPop.coerceIn(0f, 1f)
                        val s = 0.58f + 0.42f * logoPop + beatPulse * 0.06f
                        scaleX = s
                        scaleY = s
                    }
                    .clip(RoundedCornerShape(30.dp))
                    .background(Brush.linearGradient(listOf(EmeraldVerified, EmeraldDeep, SaffronPrimary)))
                    .border(1.8.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(30.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(52.dp))
            }

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = "VyaparFlow",
                fontSize = 40.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = (-1.2).sp,
                color = titleColor,
                modifier = Modifier.graphicsLayer {
                    alpha = textIn
                    translationY = (1f - textIn) * 20f
                }
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Voice-First Commerce & GST OS",
                style = MaterialTheme.typography.titleSmall,
                color = EmeraldVerified,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.graphicsLayer { alpha = textIn }
            )

            Spacer(modifier = Modifier.height(28.dp))

            Button(
                onClick = onExploreApp,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary, contentColor = Color.White),
                modifier = Modifier
                    .height(50.dp)
                    .graphicsLayer {
                        alpha = ctaIn
                        val s = 0.88f + 0.12f * ctaIn + beatPulse * 0.025f
                        scaleX = s
                        scaleY = s
                    }
            ) {
                Icon(Icons.Filled.Verified, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Explore Live App", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}
