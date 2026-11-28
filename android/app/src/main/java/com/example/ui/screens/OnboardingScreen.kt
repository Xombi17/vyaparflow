package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.BusinessCategory
import com.example.data.MerchantProfile
import com.example.data.VoiceDialect
import com.example.ui.components.GlassCard
import com.example.ui.components.VyaparHaptics
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.LocalVyaparGlass
import com.example.ui.theme.SaffronPrimary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    initialProfile: MerchantProfile,
    saving: Boolean,
    onComplete: (
        shopName: String,
        ownerName: String,
        city: String,
        businessCategory: String,
        dialect: VoiceDialect,
        gstin: String,
        upiId: String,
        ondcEnabled: Boolean,
        whatsappEnabled: Boolean
    ) -> Unit
) {
    var step by rememberSaveable { mutableIntStateOf(0) } // 0 = Language, 1 = Shop Info, 2 = Channels & Optional Tax
    var selectedDialect by rememberSaveable {
        mutableStateOf(VoiceDialect.fromLocaleTag(initialProfile.preferredDialect))
    }
    var shopName by rememberSaveable {
        mutableStateOf(
            initialProfile.shopName.takeUnless { it.startsWith("My Bharat") } ?: ""
        )
    }
    var ownerName by rememberSaveable { mutableStateOf(initialProfile.ownerName) }
    var city by rememberSaveable { mutableStateOf(initialProfile.city) }
    var selectedCategory by rememberSaveable {
        mutableStateOf(BusinessCategory.fromDisplayName(initialProfile.businessCategory))
    }
    var gstin by rememberSaveable { mutableStateOf(initialProfile.gstin) }
    var upiId by rememberSaveable { mutableStateOf(initialProfile.upiId) }
    var ondcEnabled by rememberSaveable { mutableStateOf(initialProfile.ondcSellerEnabled) }
    var whatsappEnabled by rememberSaveable { mutableStateOf(initialProfile.whatsappCatalogEnabled) }

    BackHandler(enabled = step > 0 && !saving) {
        step -= 1
    }

    val view = LocalView.current
    val glass = LocalVyaparGlass.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 580.dp)
                .align(Alignment.Center)
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            // Top Progress Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(color = glass.emeraldBadgeBg, shape = CircleShape) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.GraphicEq,
                            contentDescription = null,
                            tint = glass.emeraldBadgeFg,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "QUICK SHOP SETUP",
                            style = MaterialTheme.typography.labelSmall,
                            color = glass.emeraldBadgeFg,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Text(
                    text = "Step ${step + 1} of 3",
                    style = MaterialTheme.typography.labelLarge,
                    color = glass.accentSaffron,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            LinearProgressIndicator(
                progress = { (step + 1) / 3f },
                color = SaffronPrimary,
                trackColor = glass.saffronBadgeBg,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(CircleShape)
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Main Scrollable Step Content
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                AnimatedContent(targetState = step, label = "onboardingStep") { currentStep ->
                    when (currentStep) {
                        0 -> LanguageOnboardingStep(
                            selectedDialect = selectedDialect,
                            onSelect = { selectedDialect = it }
                        )

                        1 -> ShopDetailsOnboardingStep(
                            shopName = shopName,
                            onShopNameChange = { shopName = it },
                            ownerName = ownerName,
                            onOwnerNameChange = { ownerName = it },
                            city = city,
                            onCityChange = { city = it },
                            selectedCategory = selectedCategory,
                            onCategorySelect = { selectedCategory = it }
                        )

                        else -> ChannelsAndTaxOnboardingStep(
                            ondcEnabled = ondcEnabled,
                            onOndcToggle = { ondcEnabled = it },
                            whatsappEnabled = whatsappEnabled,
                            onWhatsappToggle = { whatsappEnabled = it },
                            gstin = gstin,
                            onGstinChange = { gstin = it },
                            upiId = upiId,
                            onUpiIdChange = { upiId = it }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Bottom Navigation Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (step > 0) {
                    OutlinedButton(
                        onClick = { step -= 1 },
                        enabled = !saving,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("onboarding_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Previous step",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Back")
                    }
                }

                Button(
                    onClick = {
                        if (step < 2) {
                            step += 1
                        } else {
                            onComplete(
                                shopName.ifBlank { "${ownerName.substringBefore(" ").ifBlank { "My" }}'s Store" },
                                ownerName.ifBlank { "Bharat Merchant" },
                                city.ifBlank { "Pune, Maharashtra" },
                                selectedCategory.displayName,
                                selectedDialect,
                                gstin,
                                upiId,
                                ondcEnabled,
                                whatsappEnabled
                            )
                        }
                    },
                    enabled = !saving && (step != 1 || shopName.isNotBlank() || ownerName.isNotBlank()),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (step == 2) EmeraldDeep else SaffronPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag(if (step == 2) "onboarding_finish_button" else "onboarding_next_button")
                ) {
                    if (saving) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Setting up your store…")
                    } else {
                        Text(
                            text = when (step) {
                                0 -> "Continue with ${selectedDialect.nativeLabel}"
                                1 -> "Next: Selling Channels"
                                else -> "Finish Setup & Start Tour"
                            },
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LanguageOnboardingStep(
    selectedDialect: VoiceDialect,
    onSelect: (VoiceDialect) -> Unit
) {
    val glass = LocalVyaparGlass.current
    val view = LocalView.current
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(glass.saffronBadgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Language,
                    contentDescription = null,
                    tint = glass.saffronBadgeFg,
                    modifier = Modifier.size(24.dp)
                )
            }
            Column {
                Text(
                    text = "Which language do you prefer to speak?",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "VyaparFlow listens and replies aloud in your chosen language. You can switch anytime.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        VoiceDialect.entries.forEach { dialect ->
            val selected = dialect == selectedDialect
            GlassCard(
                shape = RoundedCornerShape(18.dp),
                borderAccent = if (selected) glass.accentEmerald else null,
                contentPadding = 16.dp,
                onClick = {
                    VyaparHaptics.tap(view)
                    onSelect(dialect)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_lang_${dialect.name.lowercase()}")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "${dialect.nativeLabel}  •  ${dialect.displayName}",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (selected) glass.accentEmerald else MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "e.g. “${dialect.sampleQueryPrompt}”",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (selected) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "Selected",
                            tint = EmeraldVerified,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShopDetailsOnboardingStep(
    shopName: String,
    onShopNameChange: (String) -> Unit,
    ownerName: String,
    onOwnerNameChange: (String) -> Unit,
    city: String,
    onCityChange: (String) -> Unit,
    selectedCategory: BusinessCategory,
    onCategorySelect: (BusinessCategory) -> Unit
) {
    val glass = LocalVyaparGlass.current
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(glass.emeraldBadgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Storefront,
                    contentDescription = null,
                    tint = glass.emeraldBadgeFg,
                    modifier = Modifier.size(24.dp)
                )
            }
            Column {
                Text(
                    text = "Tell us about your shop",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "We use this for your GST invoices, WhatsApp catalog, and tailored voice examples.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        OutlinedTextField(
            value = shopName,
            onValueChange = onShopNameChange,
            label = { Text("Shop / Business Name") },
            placeholder = { Text("e.g., Shree Ganesh Handlooms") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_shop_name_input")
        )

        OutlinedTextField(
            value = ownerName,
            onValueChange = onOwnerNameChange,
            label = { Text("Your Name") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_owner_name_input")
        )

        OutlinedTextField(
            value = city,
            onValueChange = onCityChange,
            label = { Text("City & State") },
            placeholder = { Text("e.g., Pune, Maharashtra") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_city_input")
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "What do you mainly sell?",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BusinessCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = cat == selectedCategory,
                        onClick = { onCategorySelect(cat) },
                        label = { Text(cat.displayName) },
                        modifier = Modifier.testTag("onboarding_cat_${cat.name.lowercase()}")
                    )
                }
            }
        }
    }
}

@Composable
private fun ChannelsAndTaxOnboardingStep(
    ondcEnabled: Boolean,
    onOndcToggle: (Boolean) -> Unit,
    whatsappEnabled: Boolean,
    onWhatsappToggle: (Boolean) -> Unit,
    gstin: String,
    onGstinChange: (String) -> Unit,
    upiId: String,
    onUpiIdChange: (String) -> Unit
) {
    val glass = LocalVyaparGlass.current
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(glass.emeraldBadgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.VerifiedUser,
                    contentDescription = null,
                    tint = glass.emeraldBadgeFg,
                    modifier = Modifier.size(24.dp)
                )
            }
            Column {
                Text(
                    text = "Where do you want to sell?",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "GST & UPI details are completely optional — you can add or update them anytime in Profile.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        GlassCard(
            shape = RoundedCornerShape(18.dp),
            contentPadding = 14.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ONDC Open Network Storefront",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Publish voice-cataloged products to ONDC buyer apps",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = ondcEnabled, onCheckedChange = onOndcToggle)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "WhatsApp Business Catalog",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Share product cards, bills & courier tracking on WhatsApp",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = whatsappEnabled, onCheckedChange = onWhatsappToggle)
                }
            }
        }

        Surface(
            color = glass.saffronBadgeBg,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Optional — Leave blank if you don't have a GSTIN yet. VyaparFlow works smoothly without it.",
                style = MaterialTheme.typography.labelMedium,
                color = glass.saffronBadgeFg,
                modifier = Modifier.padding(12.dp)
            )
        }

        OutlinedTextField(
            value = gstin,
            onValueChange = onGstinChange,
            label = { Text("GSTIN (Optional)") },
            placeholder = { Text("e.g., 27AAACA1234A1Z5") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = upiId,
            onValueChange = onUpiIdChange,
            label = { Text("Receiving Bank UPI ID (for QR Code Payments)") },
            placeholder = { Text("e.g., yourname@okhdfcbank or 9876543210@paytm") },
            supportingText = { Text("Customer QR payments deposit directly into this bank account.") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
    }
}
