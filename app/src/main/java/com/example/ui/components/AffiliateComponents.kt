package com.example.ui.components

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AffiliatePartnerOffer
import com.example.model.AffiliateRepository
import com.example.ui.theme.*

// -------------------------------------------------------------
// AFFILIATE CONTEXTUAL CARD (Placed inside Calculator Results)
// -------------------------------------------------------------
@Composable
fun AffiliateContextualCard(
    offer: AffiliatePartnerOffer,
    modifier: Modifier = Modifier,
    customTitle: String? = null
) {
    if (!AffiliateRepository.isAffiliateEnabled || !offer.hasVerifiedDestination) {
        return
    }
    var showDetailSheet by remember { mutableStateOf(false) }

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .clickable { showDetailSheet = true }
            .testTag("affiliate_card_${offer.id}"),
        cornerRadius = 16.dp,
        border = androidx.compose.foundation.BorderStroke(1.dp, offer.accentColor.copy(alpha = 0.4f))
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Header Row: Partner Name & Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(offer.accentColor.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Verified,
                            contentDescription = null,
                            tint = offer.accentColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = offer.partnerName,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                tint = Color(0xFFFBBF24),
                                modifier = Modifier.size(11.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "${offer.rating} • Verified Partner",
                                color = TextMuted,
                                fontSize = 10.sp
                            )
                        }
                    }
                }

                // Tag
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(offer.accentColor.copy(alpha = 0.15f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = offer.badgeTag,
                        color = offer.accentColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Headline benefit
            Text(
                text = customTitle ?: offer.title,
                color = TextPrimary,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.sp,
                lineHeight = 18.sp
            )

            Text(
                text = offer.headlineBenefit,
                color = SageGreen,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )

            Text(
                text = offer.description,
                color = TextSecondary,
                fontSize = 11.sp,
                lineHeight = 15.sp,
                maxLines = 2
            )

            // CTA Button & Compliance note
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Sponsored Partner",
                    color = TextMuted,
                    fontSize = 10.sp
                )

                Button(
                    onClick = { showDetailSheet = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = offer.accentColor,
                        contentColor = Color(0xFF032219)
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("affiliate_cta_${offer.id}")
                ) {
                    Text(
                        text = offer.ctaText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Default.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
    }

    if (showDetailSheet) {
        AffiliateOfferDetailSheet(
            offer = offer,
            onDismiss = { showDetailSheet = false }
        )
    }
}

// -------------------------------------------------------------
// AFFILIATE PARTNER SHOWCASE SECTION (Home Screen)
// -------------------------------------------------------------
@Composable
fun AffiliatePartnerShowcaseSection(
    modifier: Modifier = Modifier
) {
    val activeOffers = AffiliateRepository.activeOffers
    if (activeOffers.isEmpty()) {
        return
    }
    var selectedOffer by remember { mutableStateOf<AffiliatePartnerOffer?>(null) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Section Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.LocalOffer,
                        contentDescription = null,
                        tint = LimeAccent,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "PARTNER OFFERS & PERKS",
                        color = LimeAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }
                Text(
                    text = "Smart Wealth Partner Deals",
                    color = TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0x2210B981))
                    .border(1.dp, GlassBorderEmerald, RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "100% Zero Fee",
                    color = SageGreen,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Text(
            text = "Handpicked SEBI/RBI regulated platforms with 0% commissions & pre-approved terms:",
            color = TextSecondary,
            fontSize = 12.sp,
            lineHeight = 16.sp
        )

        // Cards list
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            activeOffers.forEach { offer ->
                AffiliateContextualCard(
                    offer = offer,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Transparency Disclaimer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0x0F10B981))
                .border(1.dp, Color(0x2210B981), RoundedCornerShape(10.dp))
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Shield,
                contentDescription = null,
                tint = SageGreen,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "NexzyMoney Transparency: We only recommend zero-distributor or highly transparent products. We may earn a small referral commission at no additional cost to you, keeping all our calculators 100% free.",
                color = TextMuted,
                fontSize = 10.sp,
                lineHeight = 14.sp
            )
        }
    }

    selectedOffer?.let { offer ->
        AffiliateOfferDetailSheet(
            offer = offer,
            onDismiss = { selectedOffer = null }
        )
    }
}

// -------------------------------------------------------------
// AFFILIATE OFFER DETAIL MODAL SHEET
// -------------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AffiliateOfferDetailSheet(
    offer: AffiliatePartnerOffer,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DarkSurfaceElevated,
        dragHandle = {
            Surface(
                modifier = Modifier.padding(vertical = 10.dp),
                color = Color(0x33FFFFFF),
                shape = RoundedCornerShape(2.dp)
            ) {
                Box(modifier = Modifier.size(width = 36.dp, height = 4.dp))
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(offer.accentColor.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = offer.accentColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = offer.partnerName,
                            color = TextPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = offer.category.title,
                            color = SageGreen,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = TextSecondary
                    )
                }
            }

            // Headline & Description
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = offer.title,
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = offer.headlineBenefit,
                        color = LimeAccent,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = offer.description,
                        color = TextSecondary,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                }
            }

            // Key Perks List
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Why We Recommend This Partner:",
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )

                offer.keyPerks.forEach { perk ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = offer.accentColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = perk,
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            // Promo code box (only when an active verified partner integration provides a code)
            if (offer.hasVerifiedDestination && offer.promoCode.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x1AFFFFFF))
                        .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(text = "Partner Promo Code", color = TextMuted, fontSize = 10.sp)
                        Text(text = offer.promoCode, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Black)
                    }

                    OutlinedButton(
                        onClick = {
                            clipboardManager.setText(AnnotatedString(offer.promoCode))
                            Toast.makeText(context, "Promo code '${offer.promoCode}' copied to clipboard!", Toast.LENGTH_SHORT).show()
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(imageVector = Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "Copy", fontSize = 11.sp)
                    }
                }
            }

            // Action Button (only enabled when a verified HTTPS partner destination exists)
            val canLaunchPartner = AffiliateRepository.isAffiliateEnabled && offer.hasVerifiedDestination
            Button(
                onClick = {
                    val targetUrl = offer.partnerUrl
                    if (canLaunchPartner && !targetUrl.isNullOrBlank()) {
                        val launched = runCatching {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(intent)
                        }.isSuccess
                        if (!launched) {
                            Toast.makeText(context, "Unable to open partner link on this device.", Toast.LENGTH_SHORT).show()
                        }
                    }
                    onDismiss()
                },
                enabled = canLaunchPartner,
                colors = ButtonDefaults.buttonColors(
                    containerColor = offer.accentColor,
                    contentColor = Color(0xFF032219)
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("claim_partner_deal_button")
            ) {
                Text(
                    text = if (canLaunchPartner) offer.ctaText else "Partner Link Unavailable",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                text = offer.disclaimerText,
                color = TextMuted,
                fontSize = 10.sp,
                lineHeight = 14.sp
            )
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
