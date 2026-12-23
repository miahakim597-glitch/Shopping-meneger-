package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.Constants
import com.example.core.LocalStrings
import com.example.ui.components.HakimCircularLogo
import com.example.ui.theme.LocalHakimColors
import kotlinx.coroutines.launch

private data class PreviewSlide(
    val imageRes: Int,
    val title: String,
    val description: String,
    val icon: ImageVector,
    val accentIsRed: Boolean,
    val tags: List<String>,
)

@Composable
fun OnboardingPreviewScreen(
    onProceedToAuth: (startOnRegister: Boolean) -> Unit,
    onLanguageChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalStrings.current
    val hakimColors = LocalHakimColors.current
    val scope = rememberCoroutineScope()

    val isBn = strings.langCode == "bn"
    val slides = listOf(
        PreviewSlide(
            imageRes = R.drawable.img_preview_dashboard,
            title = strings.slide1Title,
            description = strings.slide1Desc,
            icon = Icons.Default.Assessment,
            accentIsRed = false,
            tags = if (isBn) listOf("KPI কার্ড", "দৈনিক চার্ট", "লাভ-ক্ষতি") else listOf("KPIs", "Sales Chart", "P&L"),
        ),
        PreviewSlide(
            imageRes = R.drawable.img_preview_pos,
            title = strings.slide2Title,
            description = strings.slide2Desc,
            icon = Icons.Default.QrCodeScanner,
            accentIsRed = true,
            tags = if (isBn) listOf("বারকোড স্ক্যান", "পাইকারি দাম", "PDF বিল") else listOf("Scanner", "Wholesale", "PDF Bill"),
        ),
        PreviewSlide(
            imageRes = R.drawable.img_preview_ledger,
            title = strings.slide3Title,
            description = strings.slide3Desc,
            icon = Icons.Default.Payments,
            accentIsRed = false,
            tags = if (isBn) listOf("বাকি লেজার", "আংশিক আদায়", "SMS/WA") else listOf("Due Ledger", "Partial Pay", "SMS/WA"),
        ),
        PreviewSlide(
            imageRes = R.drawable.img_preview_security,
            title = strings.slide4Title,
            description = strings.slide4Desc,
            icon = Icons.Default.Shield,
            accentIsRed = true,
            tags = if (isBn) listOf("পিন/ফিঙ্গারপ্রিন্ট", "ভয়েস হিসাব", "ব্যাকআপ") else listOf("PIN/Bio", "Voice Entry", "Cloud Sync"),
        ),
    )

    val pagerState = rememberPagerState(pageCount = { slides.size })

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        hakimColors.navyBlue.copy(alpha = 0.08f),
                        MaterialTheme.colorScheme.background,
                        hakimColors.royalRed.copy(alpha = 0.05f),
                    )
                )
            )
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 540.dp)
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top Brand Bar + Language Toggle + Skip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    HakimCircularLogo(size = 40.dp)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = Constants.OFFICIAL_APP_NAME,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = hakimColors.navyBlue,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Shield,
                                contentDescription = null,
                                tint = hakimColors.success,
                                modifier = Modifier.size(13.dp),
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = strings.offlineReadyBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = hakimColors.success,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    FilterChip(
                        selected = isBn,
                        onClick = { onLanguageChange("bn") },
                        label = { Text("বাং") },
                        modifier = Modifier.testTag("preview_lang_bn"),
                    )
                    FilterChip(
                        selected = !isBn,
                        onClick = { onLanguageChange("en") },
                        label = { Text("EN") },
                        modifier = Modifier.testTag("preview_lang_en"),
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // 4-Slide Preview Screenshot Carousel
            HorizontalPager(
                state = pagerState,
                contentPadding = PaddingValues(horizontal = 4.dp),
                pageSpacing = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("onboarding_pager"),
            ) { page ->
                val slide = slides[page]
                val accent = if (slide.accentIsRed) hakimColors.royalRed else hakimColors.navyBlue
                val accentSoft = if (slide.accentIsRed) hakimColors.royalRedSoft else hakimColors.navySoft

                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 6.dp,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        // Top Slide Badge + Feature Chips
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = accentSoft,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = slide.icon,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = "${strings.slideBadge} ${page + 1}/${slides.size}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = accent,
                                    )
                                }
                            }
                            TextButton(
                                onClick = { onProceedToAuth(false) },
                                modifier = Modifier.testTag("preview_skip_button"),
                            ) {
                                Text(
                                    text = strings.previewSkip,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }

                        // Preview Artwork Frame
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, hakimColors.cardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(vertical = 8.dp),
                        ) {
                            Image(
                                painter = painterResource(id = slide.imageRes),
                                contentDescription = slide.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }

                        // Slide Tags
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(vertical = 4.dp),
                        ) {
                            slide.tags.forEach { tag ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = accentSoft,
                                ) {
                                    Text(
                                        text = tag,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = accent,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(4.dp))

                        // Title & Description
                        Text(
                            text = slide.title,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = hakimColors.navyBlue,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = slide.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 6.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Animated Page Indicator Dots
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(slides.size) { index ->
                    val selected = pagerState.currentPage == index
                    val width by animateDpAsState(
                        targetValue = if (selected) 26.dp else 8.dp,
                        animationSpec = spring(),
                        label = "dot_width",
                    )
                    val color by animateColorAsState(
                        targetValue = if (selected) hakimColors.royalRed else hakimColors.navyBlue.copy(alpha = 0.25f),
                        label = "dot_color",
                    )
                    Box(
                        modifier = Modifier
                            .height(8.dp)
                            .width(width)
                            .clip(CircleShape)
                            .background(color)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Bottom Action Area — always shows prominent "Login / Register" + Next
            val isLastPage = pagerState.currentPage == slides.lastIndex
            if (isLastPage) {
                Button(
                    onClick = { onProceedToAuth(false) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = hakimColors.royalRed,
                        contentColor = Color.White,
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("preview_login_register_button"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = strings.loginOrRegister,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = { onProceedToAuth(false) },
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.5.dp, hakimColors.royalRed),
                        modifier = Modifier
                            .weight(1.3f)
                            .height(52.dp)
                            .testTag("preview_login_register_button"),
                    ) {
                        Text(
                            text = strings.loginOrRegister,
                            color = hakimColors.royalRed,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Button(
                        onClick = {
                            scope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage + 1)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = hakimColors.navyBlue,
                            contentColor = Color.White,
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("preview_next_button"),
                    ) {
                        Text(
                            text = strings.previewNext,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}
