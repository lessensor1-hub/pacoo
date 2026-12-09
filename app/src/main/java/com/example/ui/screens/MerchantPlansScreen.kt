package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.BillingCycle
import com.example.data.ShopEntity
import com.example.data.SubscriptionPlan
import com.example.ui.components.PlanBadgePill
import com.example.ui.components.SocialProofSection
import com.example.ui.theme.PacooTokens
import kotlin.math.roundToInt

@Composable
fun MerchantPlansScreen(
    merchant: ShopEntity,
    billingCycle: BillingCycle,
    onSelectBillingCycle: (BillingCycle) -> Unit,
    onActivatePlan: (SubscriptionPlan) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PacooTokens.colors

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Section Header + Mensile / Annuale -20% Toggle
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, colors.slateBorder),
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Piani & Visibilità Italia",
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.slateInk
                )
                Text(
                    text = "Cambia piano in 1 tap per testare subito limite prodotti, badge, posizionamento nelle ricerche e pin luminoso sulla mappa di Roma.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.slateBody
                )

                // Pill Switch: Mensile / Annuale -20%
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(colors.slateSurfaceAlt)
                        .border(1.dp, colors.slateBorder, CircleShape)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    BillingCycle.entries.forEach { cycle ->
                        val selected = billingCycle == cycle
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .then(
                                    if (selected) Modifier.background(colors.primaryGradient)
                                    else Modifier.background(Color.Transparent)
                                )
                                .clickable { onSelectBillingCycle(cycle) }
                                .padding(vertical = 11.dp)
                                .testTag("billing_cycle_${cycle.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (cycle == BillingCycle.MONTHLY) "Mensile" else "Annuale",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) Color.White else colors.slateBody
                                )
                                if (cycle == BillingCycle.ANNUAL) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (selected) colors.emerald else colors.emeraldSoft
                                    ) {
                                        Text(
                                            text = "-20%",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) Color.White else colors.emeraldDark,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3 Plans: Free, Gold, Platinum
        SubscriptionPlan.entries.forEach { plan ->
            PlanTierCard(
                plan = plan,
                isActive = merchant.plan == plan,
                billingCycle = billingCycle,
                onActivate = { onActivatePlan(plan) }
            )
        }

        // Social Proof & 3 Italian Merchant Reviews (also shown on Plans page per spec)
        SocialProofSection(merchantContext = true)
    }
}

@Composable
private fun PlanTierCard(
    plan: SubscriptionPlan,
    isActive: Boolean,
    billingCycle: BillingCycle,
    onActivate: () -> Unit
) {
    val colors = PacooTokens.colors
    val isAnnual = billingCycle == BillingCycle.ANNUAL
    val effectiveMonthly = if (plan.monthlyPriceEur == 0) {
        0
    } else if (isAnnual) {
        (plan.monthlyPriceEur * 0.8).roundToInt()
    } else {
        plan.monthlyPriceEur
    }

    val borderColor = when {
        isActive && plan == SubscriptionPlan.PLATINUM -> colors.platinumCyan
        isActive && plan == SubscriptionPlan.GOLD -> colors.gold
        isActive -> colors.electricIndigo
        plan == SubscriptionPlan.PLATINUM -> colors.platinumBorder
        plan == SubscriptionPlan.GOLD -> colors.goldBorder
        else -> colors.slateBorder
    }

    val accentBrush: Brush = when (plan) {
        SubscriptionPlan.PLATINUM -> colors.platinumGradient
        SubscriptionPlan.GOLD -> colors.goldGradient
        SubscriptionPlan.FREE -> Brush.linearGradient(listOf(colors.slateMuted, colors.slateBody))
    }

    val icon = when (plan) {
        SubscriptionPlan.PLATINUM -> Icons.Filled.WorkspacePremium
        SubscriptionPlan.GOLD -> Icons.Filled.EmojiEvents
        SubscriptionPlan.FREE -> Icons.Filled.Store
    }

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (isActive || plan == SubscriptionPlan.PLATINUM) 2.dp else 1.dp, borderColor),
        shadowElevation = if (plan == SubscriptionPlan.PLATINUM || isActive) 4.dp else 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("plan_card_${plan.id}")
    ) {
        Column {
            // Top accent ribbon
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .background(accentBrush)
            )

            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(accentBrush),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                        }
                        Column {
                            Text(
                                text = plan.displayName,
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.slateInk
                            )
                            Text(
                                text = plan.tagline,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.slateBody
                            )
                        }
                    }

                    if (isActive) {
                        Surface(
                            shape = CircleShape,
                            color = colors.emeraldSoft,
                            border = BorderStroke(1.dp, colors.emeraldBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = colors.emeraldDark,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "ATTIVO",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.emeraldDark
                                )
                            }
                        }
                    } else if (plan == SubscriptionPlan.GOLD) {
                        Surface(
                            shape = CircleShape,
                            color = colors.goldSoft,
                            border = BorderStroke(1.dp, colors.goldBorder)
                        ) {
                            Text(
                                text = "PIÙ SCELTO",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.goldDeep,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    } else if (plan == SubscriptionPlan.PLATINUM) {
                        PlanBadgePill(plan = plan, compact = true)
                    }
                }

                // Price Row + Product Slot Chip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (isAnnual && plan.monthlyPriceEur > 0) {
                            Text(
                                text = "${plan.monthlyPriceEur} €",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    textDecoration = TextDecoration.LineThrough
                                ),
                                color = colors.slateMuted
                            )
                        }
                        Text(
                            text = "$effectiveMonthly €",
                            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = colors.slateInk
                        )
                        Text(
                            text = if (isAnnual && plan.monthlyPriceEur > 0) "/ mese (fatt. ann.)" else "/ mese",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.slateMuted,
                            modifier = Modifier.padding(bottom = 5.dp)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.indigoSoft,
                        border = BorderStroke(1.dp, colors.indigoBorder)
                    ) {
                        Text(
                            text = "Max ${plan.maxProducts} prodotti",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.electricIndigo,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                HorizontalDivider(color = colors.slateSurfaceAlt)

                // Feature Checklist
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    plan.features.forEach { feat ->
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = when (plan) {
                                    SubscriptionPlan.PLATINUM -> colors.platinumBlue
                                    SubscriptionPlan.GOLD -> colors.goldDeep
                                    SubscriptionPlan.FREE -> colors.emerald
                                },
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(16.dp)
                            )
                            Text(
                                text = feat,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.slateBody
                            )
                        }
                    }
                }

                // Instant Simulated Activation CTA
                if (isActive) {
                    OutlinedButton(
                        onClick = onActivate,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.5.dp, colors.emeraldBorder),
                        contentPadding = PaddingValues(vertical = 13.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("activate_plan_${plan.id}")
                    ) {
                        Icon(
                            Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = colors.emeraldDark,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Piano attualmente attivo",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.emeraldDark
                        )
                    }
                } else {
                    val btnColor = when (plan) {
                        SubscriptionPlan.PLATINUM -> colors.platinumBlue
                        SubscriptionPlan.GOLD -> colors.goldDeep
                        SubscriptionPlan.FREE -> colors.slateInk
                    }
                    Button(
                        onClick = onActivate,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = btnColor),
                        contentPadding = PaddingValues(vertical = 13.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("activate_plan_${plan.id}")
                    ) {
                        Icon(
                            Icons.Filled.RocketLaunch,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Attiva subito ${plan.displayName} (Test)",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}
