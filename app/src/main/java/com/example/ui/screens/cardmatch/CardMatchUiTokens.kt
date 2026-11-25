package com.example.ui.screens.cardmatch

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CardDataConfidence
import com.example.model.CardMatchDisclaimers
import com.example.model.CreditCardProduct
import com.example.ui.theme.*
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

internal data class CardMatchPalette(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val heroCardBackground: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val accentBlue: Color,
    val buttonBlue: Color,
    val benefitHighlight: Color,
    val benefitContainer: Color,
    val warningText: Color,
    val warningContainer: Color,
    val border: Color
)

@Composable
internal fun rememberCardMatchPalette(isDark: Boolean = LocalIsDarkTheme.current): CardMatchPalette {
    return if (isDark) {
        CardMatchPalette(
            isDark = true,
            background = CardMatchMidnightNavy,
            surface = CardMatchDeepNavy,
            surfaceElevated = CardMatchSecondarySurface,
            heroCardBackground = CardMatchDeepNavy,
            primaryText = Color.White,
            secondaryText = CardMatchDarkSecondaryText,
            accentBlue = Color(0xFF7BB3FF),
            buttonBlue = CardMatchElectricBlueButton,
            benefitHighlight = CardMatchLime,
            benefitContainer = Color(0xFF153429),
            warningText = Color(0xFFFFD166),
            warningContainer = Color(0xFF33260F),
            border = Color(0xFF233B5E)
        )
    } else {
        CardMatchPalette(
            isDark = false,
            background = CardMatchLightBg,
            surface = Color.White,
            surfaceElevated = Color(0xFFEDF2FA),
            heroCardBackground = CardMatchDeepNavy,
            primaryText = CardMatchLightPrimaryText,
            secondaryText = CardMatchLightSecondaryText,
            accentBlue = CardMatchElectricBlueButton,
            buttonBlue = CardMatchElectricBlueButton,
            benefitHighlight = EmeraldAccessibleLight,
            benefitContainer = Color(0xFFE7F7EF),
            warningText = Color(0xFF8A5300),
            warningContainer = Color(0xFFFFF4DE),
            border = Color(0xFFD5DFEE)
        )
    }
}

internal fun formatInr(amount: Double, includeSign: Boolean = false): String {
    val rounded = amount.roundToLong()
    val formatter = NumberFormat.getNumberInstance(Locale("en", "IN")).apply {
        maximumFractionDigits = 0
    }
    val formattedAbs = formatter.format(abs(rounded))
    return when {
        rounded < 0 -> "-₹$formattedAbs"
        includeSign && rounded > 0 -> "+₹$formattedAbs"
        else -> "₹$formattedAbs"
    }
}

internal fun formatRatePercent(rate: Double): String {
    val rounded = ((rate * 100.0).roundToLong()) / 100.0
    return if (rounded % 1.0 == 0.0) "${rounded.toInt()}%" else "$rounded%"
}

@Composable
internal fun CardMatchPrivacyChip(
    palette: CardMatchPalette,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = palette.surfaceElevated,
        border = BorderStroke(1.dp, palette.border),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = "Privacy guaranteed",
                tint = palette.benefitHighlight,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = CardMatchDisclaimers.PRIVACY_GUARANTEE,
                color = palette.secondaryText,
                fontSize = 11.5.sp,
                lineHeight = 16.sp
            )
        }
    }
}

@Composable
internal fun CardDataConfidenceBadge(
    confidence: CardDataConfidence,
    palette: CardMatchPalette,
    modifier: Modifier = Modifier
) {
    val bg = when (confidence) {
        CardDataConfidence.VERIFIED_OFFICIAL -> palette.benefitContainer
        CardDataConfidence.PARTIALLY_VERIFIED -> palette.warningContainer
        CardDataConfidence.NOT_VERIFIED -> if (palette.isDark) Color(0xFF421C22) else Color(0xFFFEF2F2)
    }
    val fg = when (confidence) {
        CardDataConfidence.VERIFIED_OFFICIAL -> palette.benefitHighlight
        CardDataConfidence.PARTIALLY_VERIFIED -> palette.warningText
        CardDataConfidence.NOT_VERIFIED -> if (palette.isDark) Color(0xFFFFB4AB) else SemanticErrorLightInk
    }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.25f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Default.VerifiedUser,
                contentDescription = confidence.label,
                tint = fg,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = confidence.label,
                color = fg,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
internal fun CreditCardMockupBanner(
    card: CreditCardProduct,
    netBenefitInr: Double,
    matchScore: Int,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        shadowElevation = 6.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(CardMatchBlueGradient)
                .padding(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = card.bankName.uppercase(),
                        color = CardMatchDarkSecondaryText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = card.cardName,
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CardMatchSecondarySurface
                ) {
                    Text(
                        text = "$matchScore/100 Fit",
                        color = CardMatchLime,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        text = "Est. Net Yearly Benefit",
                        color = CardMatchDarkSecondaryText,
                        fontSize = 11.sp
                    )
                    Text(
                        text = "${formatInr(netBenefitInr, includeSign = true)}/yr",
                        color = CardMatchLime,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Black,
                        style = FinancialFigureStyle
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CreditCard,
                        contentDescription = null,
                        tint = CardMatchDarkSecondaryText,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = card.networks.joinToString(" / ") { it.displayName },
                        color = Color.White,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
        }
    }
}
