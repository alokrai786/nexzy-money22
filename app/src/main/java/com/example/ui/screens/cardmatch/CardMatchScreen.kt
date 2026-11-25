package com.example.ui.screens.cardmatch

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.cardmatch.CardMatchEngine
import com.example.model.CardMatchEvaluation
import com.example.model.CardMatchUserProfile
import com.example.model.CardRecommendationCategory
import com.example.ui.theme.CardMatchBlueGradient
import com.example.ui.theme.CardMatchDarkSecondaryText
import com.example.ui.theme.CardMatchLime
import com.example.ui.theme.LocalIsDarkTheme

private enum class CardMatchRoute {
    QUESTIONNAIRE,
    RESULTS,
    DETAIL,
    COMPARE
}

@Composable
fun CardMatchScreen(
    onNavigateHome: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val palette = rememberCardMatchPalette(isDark)

    var route by remember { mutableStateOf(CardMatchRoute.QUESTIONNAIRE) }
    var questionnaireStep by remember { mutableIntStateOf(0) }
    var userProfile by remember { mutableStateOf(CardMatchUserProfile()) }
    var selectedCategory by remember { mutableStateOf(CardRecommendationCategory.BEST_MATCH) }
    var selectedCardIdForDetail by remember { mutableStateOf<String?>(null) }
    var comparedCardIds by remember { mutableStateOf<List<String>>(emptyList()) }
    var compareLimitNotice by remember { mutableStateOf<String?>(null) }

    val evaluations by remember(userProfile) {
        derivedStateOf { CardMatchEngine.evaluateCards(userProfile) }
    }
    val categoryBuckets by remember(userProfile) {
        derivedStateOf { CardMatchEngine.buildCategoryRecommendations(userProfile) }
    }

    val toggleCompareCard: (String) -> Unit = { cardId ->
        if (comparedCardIds.contains(cardId)) {
            comparedCardIds = comparedCardIds - cardId
            compareLimitNotice = null
        } else if (comparedCardIds.size >= 3) {
            compareLimitNotice = "You can compare up to 3 cards at a time. Remove one card to add another."
        } else {
            comparedCardIds = comparedCardIds + cardId
            compareLimitNotice = null
        }
    }

    val handleBackNavigation: () -> Unit = {
        when (route) {
            CardMatchRoute.DETAIL -> route = CardMatchRoute.RESULTS
            CardMatchRoute.COMPARE -> route = CardMatchRoute.RESULTS
            CardMatchRoute.RESULTS -> {
                route = CardMatchRoute.QUESTIONNAIRE
                questionnaireStep = 3
            }
            CardMatchRoute.QUESTIONNAIRE -> {
                if (questionnaireStep > 0) {
                    questionnaireStep -= 1
                } else {
                    onNavigateHome()
                }
            }
        }
    }

    BackHandler(enabled = true) {
        handleBackNavigation()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .testTag("card_match_screen")
    ) {
        // Midnight Fintech Brand Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(CardMatchBlueGradient)
                .padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = handleBackNavigation,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("card_match_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CreditCard,
                            contentDescription = null,
                            tint = CardMatchLime,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Nexzy CardMatch",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color.White.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = when (route) {
                                    CardMatchRoute.QUESTIONNAIRE -> "FINDER"
                                    CardMatchRoute.RESULTS -> "RESULTS"
                                    CardMatchRoute.DETAIL -> "DETAILS"
                                    CardMatchRoute.COMPARE -> "COMPARE"
                                },
                                color = CardMatchLime,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = "Find the right credit card for the way you spend.",
                        color = CardMatchDarkSecondaryText,
                        fontSize = 12.sp,
                        modifier = Modifier.testTag("card_match_tagline")
                    )
                }
            }
        }

        // Responsive Content Container (clamped for tablets/foldables)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize()
            ) {
                when (route) {
                    CardMatchRoute.QUESTIONNAIRE -> {
                        CardMatchQuestionnaireView(
                            currentStep = questionnaireStep,
                            profile = userProfile,
                            palette = palette,
                            onProfileChange = { userProfile = it },
                            onStepChange = { questionnaireStep = it.coerceIn(0, 3) },
                            onSubmit = {
                                selectedCategory = CardRecommendationCategory.BEST_MATCH
                                route = CardMatchRoute.RESULTS
                            }
                        )
                    }

                    CardMatchRoute.RESULTS -> {
                        CardMatchResultsView(
                            profile = userProfile,
                            categoryBuckets = categoryBuckets,
                            selectedCategory = selectedCategory,
                            comparedCardIds = comparedCardIds,
                            compareLimitNotice = compareLimitNotice,
                            palette = palette,
                            onSelectCategory = { selectedCategory = it },
                            onEditPreferences = {
                                questionnaireStep = 0
                                route = CardMatchRoute.QUESTIONNAIRE
                            },
                            onOpenCardDetail = { eval ->
                                selectedCardIdForDetail = eval.card.id
                                route = CardMatchRoute.DETAIL
                            },
                            onToggleCompare = toggleCompareCard,
                            onClearCompare = {
                                comparedCardIds = emptyList()
                                compareLimitNotice = null
                            },
                            onOpenCompare = {
                                if (comparedCardIds.size >= 2) {
                                    route = CardMatchRoute.COMPARE
                                }
                            }
                        )
                    }

                    CardMatchRoute.DETAIL -> {
                        val eval: CardMatchEvaluation? = evaluations.firstOrNull {
                            it.card.id == selectedCardIdForDetail
                        } ?: evaluations.firstOrNull()

                        if (eval != null) {
                            CardMatchDetailView(
                                evaluation = eval,
                                isCompared = comparedCardIds.contains(eval.card.id),
                                palette = palette,
                                onToggleCompare = { toggleCompareCard(eval.card.id) }
                            )
                        }
                    }

                    CardMatchRoute.COMPARE -> {
                        val comparedEvaluations = comparedCardIds.mapNotNull { id ->
                            evaluations.firstOrNull { it.card.id == id }
                        }
                        CardMatchCompareView(
                            comparedEvaluations = comparedEvaluations,
                            palette = palette,
                            onOpenDetail = { eval ->
                                selectedCardIdForDetail = eval.card.id
                                route = CardMatchRoute.DETAIL
                            },
                            onRemoveFromCompare = { cardId ->
                                comparedCardIds = comparedCardIds - cardId
                                if (comparedCardIds.size < 2) {
                                    route = CardMatchRoute.RESULTS
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
