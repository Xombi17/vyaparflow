package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.platform.LocalView
import com.example.R
import com.example.data.BusinessCategory
import com.example.data.VoiceDialect
import com.example.ui.components.VyaparHaptics
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.LocalVyaparGlass
import com.example.ui.theme.SaffronPrimary
import com.example.util.VoicePersona
import androidx.compose.ui.res.stringResource

data class WalkthroughStepSpec(
    val stepIndex: Int,
    val title: String,
    val subtitle: String,
    val voiceTip: String,
    val tabTarget: Int, // 0=VoiceOS, 1=Catalog, 2=Orders, 3=Khata
    val icon: ImageVector
)

val VYAPAR_WALKTHROUGH_STEPS = listOf(
    WalkthroughStepSpec(
        stepIndex = 0,
        title = "Meet Your Voice OS",
        subtitle = "Tap the Saffron Mic and talk naturally like you talk to a shop helper. VyaparFlow executes the action across your shop and confirms aloud.",
        voiceTip = "You can speak in Hinglish, Hindi, Marathi, Tamil, or English — or tap Type if your shop is noisy.",
        tabTarget = 0,
        icon = Icons.Filled.Mic
    ),
    WalkthroughStepSpec(
        stepIndex = 1,
        title = "Never Guess What to Say",
        subtitle = "Tap “What Can I Say?” right under the mic anytime to browse all 6 supported voice commands with 1-tap Try Now examples.",
        voiceTip = "Try saying: “Is hafte kitna profit hua aur kaunsa item khatam ho raha hai?”",
        tabTarget = 0,
        icon = Icons.Filled.AutoAwesome
    ),
    WalkthroughStepSpec(
        stepIndex = 2,
        title = "15-Second Photo + Voice Catalog",
        subtitle = "Hold any product to your camera and speak its price & stock. Gemini AI auto-assigns HSN code, GST slab, and publishes to ONDC & WhatsApp.",
        voiceTip = "You can also adjust stock (+ / -) or simulate a buyer order right from any product card.",
        tabTarget = 1,
        icon = Icons.Filled.Storefront
    ),
    WalkthroughStepSpec(
        stepIndex = 3,
        title = "Orders & 1-Speak Courier Pickup",
        subtitle = "Incoming ONDC & WhatsApp orders announce themselves aloud. Confirm pickup by voice or 1 tap to get a tracking AWB and share on WhatsApp.",
        voiceTip = "Try saying: “Haan, kal subah 10 baje pickup book kar do”",
        tabTarget = 2,
        icon = Icons.Filled.LocalShipping
    ),
    WalkthroughStepSpec(
        stepIndex = 4,
        title = "Auto Khata, GST PDFs & Credit Score",
        subtitle = "Every spoken sale, purchase, and udhaar lands here automatically. Export GST Tax Invoice PDFs in 1 tap and watch your OCEN credit score grow.",
        voiceTip = "Tap the ? Help button at the top anytime to replay this tour or see voice examples.",
        tabTarget = 3,
        icon = Icons.Filled.AccountBalanceWallet
    )
)

@Composable
fun InteractiveWalkthroughOverlay(
    currentStep: Int,
    onStepChange: (Int) -> Unit,
    onFinish: () -> Unit
) {
    BackHandler { onFinish() }
    val glass = LocalVyaparGlass.current
    val safeIndex = currentStep.coerceIn(0, VYAPAR_WALKTHROUGH_STEPS.lastIndex)
    val spec = VYAPAR_WALKTHROUGH_STEPS[safeIndex]
    val isLast = safeIndex == VYAPAR_WALKTHROUGH_STEPS.lastIndex

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.56f))
            .navigationBarsPadding()
            .padding(16.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(24.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 540.dp)
                .border(1.5.dp, SaffronPrimary.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
                .testTag("walkthrough_overlay_card")
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header Row: Step pill + Skip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(color = glass.saffronBadgeBg, shape = CircleShape) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = spec.icon,
                                contentDescription = null,
                                tint = glass.saffronBadgeFg,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "TOUR • STEP ${safeIndex + 1} OF ${VYAPAR_WALKTHROUGH_STEPS.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = glass.saffronBadgeFg,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    TextButton(
                        onClick = onFinish,
                        modifier = Modifier.testTag("walkthrough_skip_button")
                    ) {
                        Text(
                            text = "Skip Tour",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Dot indicators
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    VYAPAR_WALKTHROUGH_STEPS.forEachIndexed { idx, _ ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(
                                    if (idx <= safeIndex) SaffronPrimary
                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                )
                        )
                    }
                }

                Text(
                    text = spec.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = spec.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    color = glass.emeraldBadgeBg,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.GraphicEq,
                            contentDescription = null,
                            tint = glass.emeraldBadgeFg,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = spec.voiceTip,
                            style = MaterialTheme.typography.bodySmall,
                            color = glass.emeraldBadgeFg,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (safeIndex > 0) {
                        OutlinedButton(
                            onClick = { onStepChange(safeIndex - 1) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("walkthrough_prev_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Previous",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Back")
                        }
                    }

                    Button(
                        onClick = {
                            if (isLast) onFinish() else onStepChange(safeIndex + 1)
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isLast) EmeraldDeep else SaffronPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag(if (isLast) "walkthrough_done_button" else "walkthrough_next_button")
                    ) {
                        Text(
                            text = if (isLast) "Start Using VyaparFlow" else "Next Step",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = if (isLast) Icons.Filled.CheckCircle else Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

private data class VoiceGuideItem(
    val categoryTitle: String,
    val badge: String,
    val phrase: String,
    val whatHappens: String,
    val opensCatalogStudio: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceCommandGuideSheet(
    dialect: VoiceDialect,
    businessCategory: String,
    onDismiss: () -> Unit,
    onTryCommand: (String) -> Unit,
    onOpenCatalogStudio: () -> Unit
) {
    BackHandler { onDismiss() }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val category = BusinessCategory.fromDisplayName(businessCategory)

    val guideItems = when (dialect) {
        VoiceDialect.MARATHI -> listOf(
            VoiceGuideItem(
                categoryTitle = "1. Log a Sale (Vikri)",
                badge = "Khata + Stock",
                phrase = "Ramesh la 2 cotton kurta vikle 1700 rupaye UPI var",
                whatHappens = "Logs GST sale in Khata, creates invoice & deducts stock"
            ),
            VoiceGuideItem(
                categoryTitle = "2. Record Udhaar (Credit)",
                badge = "Khata Udhaar",
                phrase = "Suresh chya navavar 900 rupaye udhaar liha",
                whatHappens = "Adds pending udhaar entry so you never forget dues"
            ),
            VoiceGuideItem(
                categoryTitle = "3. Log Purchase / Expense",
                badge = "Cashflow",
                phrase = "Wholesale madhun 4500 rupaye cha kapda kharedi kela cash madhe",
                whatHappens = "Logs purchase in Khata and recalculates net profit"
            ),
            VoiceGuideItem(
                categoryTitle = "4. Book Courier Pickup",
                badge = "Orders",
                phrase = "Ho, udya sakali 10 vajta pickup book kara",
                whatHappens = "Schedules Shiprocket pickup on your latest NEW order"
            ),
            VoiceGuideItem(
                categoryTitle = "5. Ask Business Profit & Low Stock",
                badge = "AI Insights",
                phrase = "Ya athavdyat kiti vikri zali ani konta maal sampat aala?",
                whatHappens = "Reads live profit, sales, udhaar & low-stock alerts aloud"
            ),
            VoiceGuideItem(
                categoryTitle = "6. Catalog New Product (Photo + Voice)",
                badge = "15s Vision SKU",
                phrase = "Navin product add karaycha aahe: Paithani saree 2400 rupaye, 8 piece",
                whatHappens = "Opens camera + voice studio to auto-assign HSN & publish",
                opensCatalogStudio = true
            )
        )

        VoiceDialect.TAMIL -> listOf(
            VoiceGuideItem(
                categoryTitle = "1. Log a Sale",
                badge = "Khata + Stock",
                phrase = "Karthik ku 2 cotton kurta vitren 1700 roobai UPI",
                whatHappens = "Logs GST sale in Khata, creates invoice & deducts stock"
            ),
            VoiceGuideItem(
                categoryTitle = "2. Record Udhaar (Kadan)",
                badge = "Khata Udhaar",
                phrase = "Murugan kanakkil 800 roobai kadan ezhudhu",
                whatHappens = "Adds pending credit entry so you never forget dues"
            ),
            VoiceGuideItem(
                categoryTitle = "3. Log Purchase / Expense",
                badge = "Cashflow",
                phrase = "Wholesale kadaiyil 4500 roobai thuni vaanginen cash",
                whatHappens = "Logs purchase in Khata and updates net profit"
            ),
            VoiceGuideItem(
                categoryTitle = "4. Book Courier Pickup",
                badge = "Orders",
                phrase = "Aama, naalai kaalai 10 manikku pickup book pannu",
                whatHappens = "Schedules courier pickup on your latest NEW order"
            ),
            VoiceGuideItem(
                categoryTitle = "5. Ask Business Profit & Low Stock",
                badge = "AI Insights",
                phrase = "Indha vaaram evvalavu labam, endha porul stock kammi?",
                whatHappens = "Reads live profit, sales, udhaar & low-stock alerts aloud"
            ),
            VoiceGuideItem(
                categoryTitle = "6. Catalog New Product (Photo + Voice)",
                badge = "15s Vision SKU",
                phrase = "Pudhu product add pannu: Chettinad saree 1250 roobai, 15 piece",
                whatHappens = "Opens camera + voice studio to auto-assign HSN & publish",
                opensCatalogStudio = true
            )
        )

        VoiceDialect.ENGLISH_IN -> listOf(
            VoiceGuideItem(
                categoryTitle = "1. Record a Sale",
                badge = "Khata + Stock",
                phrase = category.sampleSaleEnglish,
                whatHappens = "Logs GST sale in Khata, creates invoice & deducts stock"
            ),
            VoiceGuideItem(
                categoryTitle = "2. Add Udhaar (Customer Credit)",
                badge = "Khata Udhaar",
                phrase = "Add 950 rupees credit udhaar for Sharma Traders",
                whatHappens = "Adds pending credit entry in Khata & updates dues"
            ),
            VoiceGuideItem(
                categoryTitle = "3. Log Purchase / Expense",
                badge = "Cashflow",
                phrase = "Bought 4500 rupees of fabric stock from Solapur Mill in cash",
                whatHappens = "Records business expense in Khata & updates net profit"
            ),
            VoiceGuideItem(
                categoryTitle = "4. Book Courier Pickup",
                badge = "Orders",
                phrase = "Yes, book courier pickup for tomorrow 10 AM",
                whatHappens = "Schedules Shiprocket pickup on your latest NEW order"
            ),
            VoiceGuideItem(
                categoryTitle = "5. Ask Profit & Low Stock",
                badge = "AI Insights",
                phrase = "What is my profit this week and which items are running low on stock?",
                whatHappens = "Reads live profit, sales, pending udhaar & low-stock SKUs"
            ),
            VoiceGuideItem(
                categoryTitle = "6. Catalog New Product (Photo + Voice)",
                badge = "15s Vision SKU",
                phrase = "Add new product handcrafted brass diya set, 650 rupees, 25 sets",
                whatHappens = "Opens camera + voice studio to auto-assign HSN & publish",
                opensCatalogStudio = true
            )
        )

        VoiceDialect.HINDI -> listOf(
            VoiceGuideItem(
                categoryTitle = "1. Record a Sale (Bikri)",
                badge = "Khata + Stock",
                phrase = category.sampleSaleHinglish,
                whatHappens = "Logs GST sale in Khata, creates invoice & deducts stock"
            ),
            VoiceGuideItem(
                categoryTitle = "2. Add Udhaar (Credit)",
                badge = "Khata Udhaar",
                phrase = "Suresh ke naam 900 rupaye udhaar likh do",
                whatHappens = "Adds unsettled credit in Khata so you never lose track"
            ),
            VoiceGuideItem(
                categoryTitle = "3. Log Purchase / Expense",
                badge = "Cashflow",
                phrase = "Wholesale se 4500 rupaye ka kapda kharida cash mein",
                whatHappens = "Records purchase in Khata and updates Net Profit"
            ),
            VoiceGuideItem(
                categoryTitle = "4. Book Courier Pickup",
                badge = "Orders",
                phrase = "Haan, kal subah 10 baje pickup book kar do",
                whatHappens = "Books Shiprocket pickup on your latest NEW order + AWB"
            ),
            VoiceGuideItem(
                categoryTitle = "5. Ask Profit & Low Stock",
                badge = "AI Insights",
                phrase = "Is hafte kitna profit hua aur kaunsa item khatam ho raha hai?",
                whatHappens = "Reads live profit, sales, udhaar & low-stock items aloud"
            ),
            VoiceGuideItem(
                categoryTitle = "6. Catalog New Product (Photo + Voice)",
                badge = "15s Vision SKU",
                phrase = category.sampleCatalogHinglish,
                whatHappens = "Opens camera + voice studio to auto-assign HSN & publish",
                opensCatalogStudio = true
            )
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "What Can I Say?",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Speak naturally in ${dialect.displayName}, or tap Try Now on any example below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close voice guide")
                }
            }

            guideItems.forEachIndexed { idx, item ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val glass = LocalVyaparGlass.current
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.categoryTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(color = glass.emeraldBadgeBg, shape = CircleShape) {
                                Text(
                                    text = item.badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = glass.emeraldBadgeFg,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Text(
                            text = "“${item.phrase}”",
                            style = MaterialTheme.typography.bodyMedium,
                            color = glass.accentSaffron,
                            fontWeight = FontWeight.Medium
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.whatHappens,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    onDismiss()
                                    if (item.opensCatalogStudio) {
                                        onOpenCatalogStudio()
                                    } else {
                                        onTryCommand(item.phrase)
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (item.opensCatalogStudio) EmeraldDeep else SaffronPrimary
                                ),
                                modifier = Modifier.testTag("voice_guide_try_$idx")
                            ) {
                                Icon(
                                    imageVector = if (item.opensCatalogStudio) Icons.Filled.AddAPhoto else Icons.Filled.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (item.opensCatalogStudio) "Open Studio" else "Try Now",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguagePickerSheet(
    selectedDialect: VoiceDialect,
    activePersona: VoicePersona,
    onSelect: (VoiceDialect) -> Unit,
    onSelectPersona: (VoicePersona) -> Unit,
    onPreviewPersona: (VoicePersona) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val glass = LocalVyaparGlass.current
    val view = LocalView.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.Language, contentDescription = null, tint = glass.accentSaffron)
                Text(
                    text = "Voice & Language Studio",
                    style = MaterialTheme.typography.headlineSmall
                )
            }
            Text(
                text = "Pick your regional dialect and Soundbox speaker personality.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = "REGIONAL DIALECT",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold
            )

            VoiceDialect.entries.forEach { dialect ->
                val selected = dialect == selectedDialect
                Surface(
                    color = if (selected) glass.emeraldBadgeBg else MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) glass.accentEmerald else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            VyaparHaptics.tap(view)
                            onSelect(dialect)
                        }
                        .testTag("dialect_chip_${dialect.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${dialect.nativeLabel}  •  ${dialect.displayName}",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (selected) glass.emeraldBadgeFg else MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                        if (selected) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Selected",
                                tint = glass.positiveText
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.RecordVoiceOver,
                    contentDescription = null,
                    tint = glass.accentSaffron,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "SOUNDBOX VOICE PERSONA",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold
                )
            }

            VoicePersona.entries.forEach { persona ->
                val selected = persona == activePersona
                Surface(
                    color = if (selected) glass.saffronBadgeBg else MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) glass.accentSaffron else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            VyaparHaptics.tap(view)
                            onSelectPersona(persona)
                        }
                        .testTag("persona_chip_${persona.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${persona.displayName} • ${persona.subtitle}",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (selected) glass.saffronBadgeFg else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Speed ${String.format("%.2f", persona.speechRate)}x • Pitch ${String.format("%.2f", persona.pitch)}x",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) glass.saffronBadgeFg.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                VyaparHaptics.tap(view)
                                onPreviewPersona(persona)
                            },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = stringResource(R.string.cd_test_voice),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Test", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelpQuickMenuSheet(
    isGuestDemo: Boolean,
    onDismiss: () -> Unit,
    onOpenVoiceGuide: () -> Unit,
    onReplayWalkthrough: () -> Unit,
    onOpenAdminLab: () -> Unit,
    onWatchDemoReel: () -> Unit = {},
    onResetDemoData: () -> Unit
) {
    BackHandler { onDismiss() }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val glass = LocalVyaparGlass.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = null, tint = glass.accentEmerald)
                Text(
                    text = "VyaparFlow Guide & Help",
                    style = MaterialTheme.typography.headlineSmall
                )
            }

            HelpActionTile(
                icon = Icons.Filled.Mic,
                iconBg = glass.saffronBadgeBg,
                iconTint = glass.saffronBadgeFg,
                title = "What Can I Say? (Voice Phrase Guide)",
                subtitle = "See all 6 voice commands with 1-tap Try Now examples",
                tag = "help_open_voice_guide",
                onClick = {
                    onDismiss()
                    onOpenVoiceGuide()
                }
            )

            HelpActionTile(
                icon = Icons.Filled.AutoAwesome,
                iconBg = glass.emeraldBadgeBg,
                iconTint = glass.emeraldBadgeFg,
                title = "Replay 5-Step App Walkthrough",
                subtitle = "Quick interactive tour of Voice OS, Catalog, Orders & Khata",
                tag = "help_replay_tour",
                onClick = {
                    onDismiss()
                    onReplayWalkthrough()
                }
            )

            HelpActionTile(
                icon = Icons.Filled.AutoAwesome,
                iconBg = glass.saffronBadgeBg,
                iconTint = glass.saffronBadgeFg,
                title = "Watch Motion Demo Video",
                subtitle = "3D phone kinetic pitch reel with Voiceover, 124 BPM BGM & Clean mode",
                tag = "help_watch_demo_reel",
                onClick = {
                    onDismiss()
                    onWatchDemoReel()
                }
            )

            HelpActionTile(
                icon = Icons.Filled.Bolt,
                iconBg = glass.saffronBadgeBg,
                iconTint = glass.saffronBadgeFg,
                title = "Hackathon Demo Lab (Stage Simulator)",
                subtitle = "Simulate live ONDC orders, UPI Soundbox alerts, voice personas & themes",
                tag = "help_open_admin_lab",
                onClick = {
                    onDismiss()
                    onOpenAdminLab()
                }
            )

            if (isGuestDemo) {
                HelpActionTile(
                    icon = Icons.Filled.Refresh,
                    iconBg = glass.marigoldBadgeBg,
                    iconTint = glass.marigoldBadgeFg,
                    title = "Reset Pre-Seeded Demo Data",
                    subtitle = "Restore all 10 SKUs, 8 orders & 14 Khata records for a fresh demo",
                    tag = "help_reset_demo",
                    onClick = {
                        onDismiss()
                        onResetDemoData()
                    }
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun HelpActionTile(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    subtitle: String,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
