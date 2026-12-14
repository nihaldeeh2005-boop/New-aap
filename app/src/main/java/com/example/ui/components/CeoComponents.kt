package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DataSourceType
import com.example.data.ProductCategory
import com.example.i18n.AppLanguage
import com.example.i18n.tr
import com.example.ui.theme.AlertRose
import com.example.ui.theme.AlertRoseBg
import com.example.ui.theme.AmethystCard
import com.example.ui.theme.AmethystCardElevated
import com.example.ui.theme.AmethystOutline
import com.example.ui.theme.AmethystSubtleOutline
import com.example.ui.theme.DeepRoyalViolet
import com.example.ui.theme.DemoAmber
import com.example.ui.theme.DemoAmberBg
import com.example.ui.theme.ElectricOrchid
import com.example.ui.theme.InfoCyan
import com.example.ui.theme.InfoCyanBg
import com.example.ui.theme.LuminousLavender
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RoyalViolet
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.VerifiedEmeraldBg
import java.text.NumberFormat
import java.util.Locale

fun formatInr(amount: Double): String {
    val formatter = NumberFormat.getNumberInstance(Locale("en", "IN"))
    formatter.maximumFractionDigits = 0
    return "₹${formatter.format(amount)}"
}

@Composable
fun ObsidianCard(
    modifier: Modifier = Modifier,
    elevated: Boolean = false,
    accentBorder: Color = if (elevated) AmethystOutline else AmethystSubtleOutline,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val container = if (elevated) AmethystCardElevated else AmethystCard
    val baseModifier = modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(18.dp))
        .background(container)
        .border(1.dp, accentBorder, RoundedCornerShape(18.dp))
        .let { if (onClick != null) it.clickable(onClick = onClick) else it }

    Column(
        modifier = baseModifier.padding(16.dp),
        content = content
    )
}

@Composable
fun StatusPill(
    text: String,
    textColor: Color,
    containerColor: Color,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(containerColor)
            .border(1.dp, textColor.copy(alpha = 0.35f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = textColor,
                modifier = Modifier.size(13.dp)
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun DataSourceBadge(
    dataSource: DataSourceType,
    language: AppLanguage,
    modifier: Modifier = Modifier
) {
    if (dataSource == DataSourceType.REAL) {
        StatusPill(
            text = tr(language, "रियल वेरिफाइड", "REAL VERIFIED"),
            textColor = VerifiedEmerald,
            containerColor = VerifiedEmeraldBg,
            icon = Icons.Rounded.Verified,
            modifier = modifier
        )
    } else {
        StatusPill(
            text = tr(language, "डेमो प्रीव्यू", "DEMO DATA"),
            textColor = DemoAmber,
            containerColor = DemoAmberBg,
            icon = Icons.Rounded.Info,
            modifier = modifier
        )
    }
}

@Composable
fun IntegrityBanner(
    demoModeEnabled: Boolean,
    language: AppLanguage,
    onToggleDemo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = if (demoModeEnabled) DemoAmber else VerifiedEmerald
    val bg = if (demoModeEnabled) DemoAmberBg.copy(alpha = 0.65f) else VerifiedEmeraldBg.copy(alpha = 0.55f)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
            .clickable { onToggleDemo() }
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("data_integrity_banner"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = if (demoModeEnabled) Icons.Rounded.Info else Icons.Rounded.Shield,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(18.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (demoModeEnabled) {
                    tr(language, "डेमो सैंडबॉक्स सक्रिय — रियल सेल्स से पूरी तरह अलग", "Demo Sandbox Active — Strictly Isolated from Real Sales")
                } else {
                    tr(language, "लाइव वेरिफाइड मोड — कोई फेक सेल या ऑटोमेशन नहीं", "Live Verified Mode — Zero Fake Revenue or Simulated Runs")
                },
                style = MaterialTheme.typography.labelLarge,
                color = accent
            )
            Text(
                text = if (demoModeEnabled) {
                    tr(language, "DEMO टैग वाला डेटा केवल प्रीव्यू है। रियल मोड पर लौटने के लिए टैप करें।", "DEMO-tagged entries are preview-only. Tap to hide Demo Preview.")
                } else {
                    tr(language, "केवल असली रिकॉर्डेड ऑर्डर और लाइव Gemini AI आउटपुट। डेमो प्रीव्यू देखने के लिए टैप करें।", "Only verified orders & live Gemini AI outputs. Tap to preview Demo Sandbox.")
                },
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    trailing: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
fun MetricValueText(
    value: String,
    label: String,
    accent: Color = TextPrimary,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold
            ),
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun CategoryProfitBarChart(
    categoryProfits: Map<ProductCategory, Double>,
    language: AppLanguage,
    barColor: Color = ElectricOrchid,
    modifier: Modifier = Modifier
) {
    val maxVal = (categoryProfits.values.maxOrNull() ?: 0.0).coerceAtLeast(1.0)
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ProductCategory.entries.forEach { category ->
            val value = categoryProfits[category] ?: 0.0
            val fraction = (value / maxVal).toFloat().coerceIn(0f, 1f)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (language == AppLanguage.HINDI) category.hiLabel else category.enLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Text(
                        text = formatInr(value),
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                        color = TextPrimary
                    )
                }
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(9.dp)
                ) {
                    val corner = CornerRadius(size.height / 2f, size.height / 2f)
                    drawRoundRect(
                        color = AmethystCardElevated,
                        topLeft = Offset.Zero,
                        size = size,
                        cornerRadius = corner
                    )
                    val activeWidth = (size.width * fraction).coerceAtLeast(if (value > 0) 10f else 0f)
                    if (activeWidth > 0f) {
                        drawRoundRect(
                            brush = Brush.horizontalGradient(listOf(RoyalViolet, barColor)),
                            topLeft = Offset.Zero,
                            size = Size(activeWidth, size.height),
                            cornerRadius = corner
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AiLoadingBox(label: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(DeepRoyalViolet.copy(alpha = 0.25f))
            .border(1.dp, ElectricOrchid.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(22.dp),
            color = ElectricOrchid,
            strokeWidth = 2.5.dp
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = LuminousLavender
        )
    }
}

@Composable
fun AiErrorBox(message: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(AlertRoseBg)
            .border(1.dp, AlertRose.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.ErrorOutline,
            contentDescription = null,
            tint = AlertRose,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = TextPrimary
        )
    }
}

@Composable
fun LanguageToggleChip(
    language: AppLanguage,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(50),
        color = AmethystCardElevated,
        border = BorderStroke(1.dp, ElectricOrchid.copy(alpha = 0.55f)),
        modifier = modifier.testTag("language_toggle_button")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(ElectricOrchid)
            )
            Text(
                text = if (language == AppLanguage.HINDI) "हिन्दी → EN" else "EN → हिन्दी",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                ),
                color = TextPrimary
            )
        }
    }
}

@Composable
fun CeoBrandEmblem(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(38.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(RoyalViolet, ElectricOrchid)
                )
            )
            .border(1.dp, LuminousLavender.copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.AutoAwesome,
            contentDescription = "AI Digital CEO",
            tint = ObsidianVoid,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
fun EmptyPlaceholderCard(
    icon: ImageVector,
    title: String,
    description: String
) {
    ObsidianCard(
        modifier = Modifier.fillMaxWidth(),
        accentBorder = AmethystSubtleOutline
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(AmethystCardElevated),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = LuminousLavender,
                    modifier = Modifier.size(24.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted
            )
        }
    }
}

@Composable
fun InfoNoteBanner(text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(InfoCyanBg.copy(alpha = 0.65f))
            .border(1.dp, InfoCyan.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Info,
            contentDescription = null,
            tint = InfoCyan,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = TextPrimary
        )
    }
}
