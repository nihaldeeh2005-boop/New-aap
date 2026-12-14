package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.DigitalProduct
import com.example.data.GeneratedProductBlueprint
import com.example.data.MarketingCampaignResult
import com.example.data.ProductCategory
import com.example.data.ProductResearchIdea
import com.example.data.SupportReplyResult
import com.example.i18n.AppLanguage
import com.example.i18n.tr
import com.example.ui.components.AiErrorBox
import com.example.ui.components.AiLoadingBox
import com.example.ui.components.InfoNoteBanner
import com.example.ui.components.ObsidianCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatInr
import com.example.ui.theme.AlertRose
import com.example.ui.theme.AlertRoseBg
import com.example.ui.theme.AmethystCardElevated
import com.example.ui.theme.DemoAmber
import com.example.ui.theme.DemoAmberBg
import com.example.ui.theme.ElectricOrchid
import com.example.ui.theme.LuminousLavender
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RoyalViolet
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.VerifiedEmeraldBg
import com.example.viewmodel.AiTaskState

enum class AiStudioSection(val hiLabel: String, val enLabel: String) {
    RESEARCH("प्रोडक्ट रिसर्च", "Research AI"),
    CREATOR("प्रोडक्ट क्रिएटर", "Product Creator"),
    MARKETING("मार्केटिंग AI", "Marketing AI"),
    SUPPORT("कस्टमर सपोर्ट", "Support AI")
}

@Composable
fun AiStudioScreen(
    selectedSection: AiStudioSection,
    onSelectSection: (AiStudioSection) -> Unit,
    language: AppLanguage,
    catalogProducts: List<DigitalProduct>,
    researchState: AiTaskState<List<ProductResearchIdea>>,
    creatorState: AiTaskState<GeneratedProductBlueprint>,
    marketingState: AiTaskState<MarketingCampaignResult>,
    supportState: AiTaskState<SupportReplyResult>,
    onRunResearch: (String, ProductCategory) -> Unit,
    onSaveIdeaAsDraft: (ProductResearchIdea) -> Unit,
    onRunCreator: (String, ProductCategory) -> Unit,
    onSaveBlueprint: (GeneratedProductBlueprint) -> Unit,
    onRunMarketing: (String, ProductCategory, String) -> Unit,
    onQueueCampaignApproval: (MarketingCampaignResult) -> Unit,
    onRunSupport: (String, String) -> Unit,
    onQueueSupportApproval: (SupportReplyResult) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = tr(language, "AI कमांड स्टूडियो (Live Gemini)", "AI Command Studio (Live Gemini)"),
                subtitle = tr(
                    language,
                    "Firebase AI Logic (App Check) द्वारा संचालित — कोई फ्रंटएंड API की नहीं",
                    "Powered by Firebase AI Logic (App Check) — zero frontend API keys"
                )
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AiStudioSection.entries.forEach { sec ->
                    FilterChip(
                        selected = selectedSection == sec,
                        onClick = { onSelectSection(sec) },
                        label = {
                            Text(if (language == AppLanguage.HINDI) sec.hiLabel else sec.enLabel)
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RoyalViolet,
                            selectedLabelColor = TextPrimary,
                            containerColor = AmethystCardElevated,
                            labelColor = TextSecondary
                        ),
                        modifier = Modifier.testTag("ai_tab_${sec.name.lowercase()}")
                    )
                }
            }
        }

        when (selectedSection) {
            AiStudioSection.RESEARCH -> item {
                ProductResearchPanel(
                    language = language,
                    state = researchState,
                    onRunResearch = onRunResearch,
                    onSaveIdeaAsDraft = onSaveIdeaAsDraft
                )
            }
            AiStudioSection.CREATOR -> item {
                ProductCreatorPanel(
                    language = language,
                    state = creatorState,
                    onRunCreator = onRunCreator,
                    onSaveBlueprint = onSaveBlueprint
                )
            }
            AiStudioSection.MARKETING -> item {
                MarketingAiPanel(
                    language = language,
                    catalogProducts = catalogProducts,
                    state = marketingState,
                    onRunMarketing = onRunMarketing,
                    onQueueCampaignApproval = onQueueCampaignApproval
                )
            }
            AiStudioSection.SUPPORT -> item {
                CustomerSupportAiPanel(
                    language = language,
                    state = supportState,
                    onRunSupport = onRunSupport,
                    onQueueSupportApproval = onQueueSupportApproval
                )
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun CategorySelectorRow(
    selected: ProductCategory,
    language: AppLanguage,
    onSelect: (ProductCategory) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ProductCategory.entries.forEach { cat ->
            FilterChip(
                selected = selected == cat,
                onClick = { onSelect(cat) },
                label = {
                    Text(if (language == AppLanguage.HINDI) cat.hiLabel else cat.enLabel)
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = ElectricOrchid,
                    selectedLabelColor = ObsidianVoid,
                    containerColor = AmethystCardElevated,
                    labelColor = TextSecondary
                )
            )
        }
    }
}

@Composable
private fun ProductResearchPanel(
    language: AppLanguage,
    state: AiTaskState<List<ProductResearchIdea>>,
    onRunResearch: (String, ProductCategory) -> Unit,
    onSaveIdeaAsDraft: (ProductResearchIdea) -> Unit
) {
    var category by remember { mutableStateOf(ProductCategory.STICKERS) }
    var prompt by rememberSaveable { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        ObsidianCard(elevated = true) {
            Text(
                text = tr(language, "प्रोडक्ट रिसर्च AI", "Product Research AI"),
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Spacer(Modifier.height(8.dp))
            CategorySelectorRow(selected = category, language = language, onSelect = { category = it })
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = prompt,
                onValueChange = { prompt = it },
                label = {
                    Text(
                        tr(
                            language,
                            "निश या थीम लिखें (जैसे: कावाई पांडा स्टिकर्स, NEET स्टडी प्लानर)",
                            "Target niche or theme (e.g., kawaii red panda stickers, ADHD planner)"
                        )
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("research_prompt_input"),
                singleLine = false,
                minLines = 2
            )
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = { onRunResearch(prompt, category) },
                enabled = state !is AiTaskState.Loading,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricOrchid, contentColor = ObsidianVoid),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("run_research_ai_button")
            ) {
                Text(
                    text = tr(language, "AI मार्केट रिसर्च चलाएँ", "Run Live Product Research"),
                    fontWeight = FontWeight.Bold
                )
            }
        }

        when (state) {
            AiTaskState.Idle -> {
                InfoNoteBanner(
                    text = tr(
                        language,
                        "Gemini AI मौलिक, कॉपीराइट-सुरक्षित डिजिटल प्रोडक्ट आइडिया और INR प्राइसिंग सुझाव तैयार करेगा।",
                        "Gemini AI generates original, copyright-safe digital product ideas with demand scores and INR pricing."
                    )
                )
            }
            AiTaskState.Loading -> AiLoadingBox(tr(language, "Gemini AI मार्केट ट्रेंड्स का विश्लेषण कर रहा है...", "Gemini AI is analyzing digital niches..."))
            is AiTaskState.Error -> AiErrorBox(state.message)
            is AiTaskState.Success -> {
                state.data.forEach { idea ->
                    ObsidianCard(elevated = false) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = idea.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            StatusPill(
                                text = "${idea.demandScore}/100",
                                textColor = VerifiedEmerald,
                                containerColor = VerifiedEmeraldBg
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = idea.whyItSells,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "${tr(language, "ऑडियंस", "Audience")}: ${idea.targetAudience} • ${formatInr(idea.suggestedPriceInr)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = LuminousLavender
                        )
                        if (idea.seoKeywords.isNotEmpty()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "SEO: ${idea.seoKeywords.joinToString(" • ")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { onSaveIdeaAsDraft(idea) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(tr(language, "रियल ड्राफ्ट के रूप में सेव करें", "Save as Real Draft in Catalog"))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProductCreatorPanel(
    language: AppLanguage,
    state: AiTaskState<GeneratedProductBlueprint>,
    onRunCreator: (String, ProductCategory) -> Unit,
    onSaveBlueprint: (GeneratedProductBlueprint) -> Unit
) {
    var category by remember { mutableStateOf(ProductCategory.STICKERS) }
    var concept by rememberSaveable { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        ObsidianCard(elevated = true) {
            Text(
                text = tr(language, "डिजिटल प्रोडक्ट क्रिएटर", "Digital Product Creator"),
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Spacer(Modifier.height(8.dp))
            CategorySelectorRow(selected = category, language = language, onSelect = { category = it })
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = concept,
                onValueChange = { concept = it },
                label = {
                    Text(
                        tr(
                            language,
                            "प्रोडक्ट कॉन्सेप्ट लिखें (जैसे: 30 क्यूट बिल्ली स्टिकर पैक या 2026 बजट प्लानर)",
                            "Describe your product concept (e.g., 30 cute cat stickers or 2026 budget planner)"
                        )
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("creator_concept_input"),
                minLines = 3
            )
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = { onRunCreator(concept, category) },
                enabled = state !is AiTaskState.Loading,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricOrchid, contentColor = ObsidianVoid),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("run_creator_ai_button")
            ) {
                Text(
                    text = tr(language, "प्रोडक्ट ब्लूप्रिंट बनाएँ", "Generate Product Blueprint"),
                    fontWeight = FontWeight.Bold
                )
            }
        }

        when (state) {
            AiTaskState.Idle -> {
                InfoNoteBanner(
                    text = tr(
                        language,
                        "सेव किए गए ब्लूप्रिंट 'मंजूरी बाकी' स्टेटस में जाते हैं। ऐप कभी भी बाहरी स्टोर पर फेक अपलोड नहीं दिखाता।",
                        "Saved blueprints enter Awaiting Approval in your catalog. External uploads are never faked."
                    )
                )
            }
            AiTaskState.Loading -> AiLoadingBox(tr(language, "डिजिटल प्रोडक्ट आउटलाइन और SEO तैयार हो रहा है...", "Drafting deliverables outline, pricing & SEO..."))
            is AiTaskState.Error -> AiErrorBox(state.message)
            is AiTaskState.Success -> {
                val bp = state.data
                ObsidianCard(elevated = true) {
                    Text(bp.title, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "${tr(language, "सुझाया मूल्य", "Suggested Price")}: ${formatInr(bp.suggestedPriceInr)} • ${tr(language, "अनुमानित लागत", "Est. Cost")}: ${formatInr(bp.estimatedCostInr)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = VerifiedEmerald
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(bp.description, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = tr(language, "शामिल फाइलें / आउटलाइन:", "Included Files & Deliverables Outline:"),
                        style = MaterialTheme.typography.labelLarge,
                        color = LuminousLavender
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(bp.outline, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { onSaveBlueprint(bp) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalViolet, contentColor = TextPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("save_blueprint_button")
                    ) {
                        Text(tr(language, "कैटलॉग में सेव करें और मंजूरी के लिए भेजें", "Save to Catalog & Request Approval"))
                    }
                }
            }
        }
    }
}

@Composable
private fun MarketingAiPanel(
    language: AppLanguage,
    catalogProducts: List<DigitalProduct>,
    state: AiTaskState<MarketingCampaignResult>,
    onRunMarketing: (String, ProductCategory, String) -> Unit,
    onQueueCampaignApproval: (MarketingCampaignResult) -> Unit
) {
    var category by remember { mutableStateOf(ProductCategory.STICKERS) }
    var productTitle by rememberSaveable { mutableStateOf("") }
    var offerNote by rememberSaveable { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        ObsidianCard(elevated = true) {
            Text(
                text = tr(language, "मार्केटिंग AI (Reels • Pinterest • WhatsApp)", "Marketing AI (Reels • Pinterest • WhatsApp)"),
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            if (catalogProducts.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    catalogProducts.take(6).forEach { prod ->
                        FilterChip(
                            selected = productTitle == prod.title,
                            onClick = {
                                productTitle = prod.title
                                category = ProductCategory.safeValueOf(prod.category)
                            },
                            label = { Text(prod.title.take(26)) }
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            CategorySelectorRow(selected = category, language = language, onSelect = { category = it })
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = productTitle,
                onValueChange = { productTitle = it },
                label = { Text(tr(language, "प्रोडक्ट का नाम", "Product Title")) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("marketing_product_input"),
                singleLine = true
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = offerNote,
                onValueChange = { offerNote = it },
                label = { Text(tr(language, "लॉन्च ऑफर या मुख्य खासियत", "Launch angle or offer note")) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = { onRunMarketing(productTitle, category, offerNote) },
                enabled = state !is AiTaskState.Loading,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricOrchid, contentColor = ObsidianVoid),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("run_marketing_ai_button")
            ) {
                Text(tr(language, "कैंपेन कॉपी तैयार करें", "Generate Multi-Channel Campaign"), fontWeight = FontWeight.Bold)
            }
        }

        when (state) {
            AiTaskState.Idle -> Unit
            AiTaskState.Loading -> AiLoadingBox(tr(language, "Reels स्क्रिप्ट, Pinterest पिन और WhatsApp कॉपी बन रही है...", "Generating Reels script, Pinterest pin & WhatsApp copy..."))
            is AiTaskState.Error -> AiErrorBox(state.message)
            is AiTaskState.Success -> {
                val c = state.data
                ObsidianCard(elevated = true) {
                    Text(c.campaignHeadline, style = MaterialTheme.typography.titleMedium, color = LuminousLavender)
                    Spacer(Modifier.height(10.dp))
                    Text("Instagram Reels", style = MaterialTheme.typography.labelLarge, color = ElectricOrchid)
                    Text(c.instagramReelsScript, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    Spacer(Modifier.height(10.dp))
                    Text("Pinterest SEO Pin", style = MaterialTheme.typography.labelLarge, color = ElectricOrchid)
                    Text(c.pinterestSeoPin, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    Spacer(Modifier.height(10.dp))
                    Text("WhatsApp / Community", style = MaterialTheme.typography.labelLarge, color = ElectricOrchid)
                    Text(c.whatsappBroadcast, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { onQueueCampaignApproval(c) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalViolet, contentColor = TextPrimary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(tr(language, "पब्लिश से पहले मंजूरी कतार में भेजें", "Send Campaign to Approval Controls"))
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomerSupportAiPanel(
    language: AppLanguage,
    state: AiTaskState<SupportReplyResult>,
    onRunSupport: (String, String) -> Unit,
    onQueueSupportApproval: (SupportReplyResult) -> Unit
) {
    var message by rememberSaveable { mutableStateOf("") }
    var productContext by rememberSaveable { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        ObsidianCard(elevated = true) {
            Text(
                text = tr(language, "कस्टमर सपोर्ट AI", "Customer Support AI"),
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = productContext,
                onValueChange = { productContext = it },
                label = { Text(tr(language, "प्रोडक्ट संदर्भ (वैकल्पिक)", "Product context (optional)")) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = message,
                onValueChange = { message = it },
                label = {
                    Text(
                        tr(
                            language,
                            "ग्राहक का प्रश्न (जैसे: PDF डाउनलोड लिंक नहीं खुला / रिफंड चाहिए)",
                            "Customer inquiry (e.g., download link issue, GoodNotes import, refund request)"
                        )
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("support_message_input"),
                minLines = 3
            )
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = { onRunSupport(message, productContext) },
                enabled = state !is AiTaskState.Loading,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricOrchid, contentColor = ObsidianVoid),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("run_support_ai_button")
            ) {
                Text(tr(language, "सपोर्ट उत्तर ड्राफ्ट करें", "Draft Support Reply"), fontWeight = FontWeight.Bold)
            }
        }

        when (state) {
            AiTaskState.Idle -> {
                InfoNoteBanner(
                    text = tr(
                        language,
                        "AI कभी भी आपकी अनुमति के बिना ऑटो-रिप्लाई या रिफंड नहीं भेजता। हर उत्तर मंजूरी कतार में समीक्षा किया जा सकता है।",
                        "AI never auto-sends replies or refunds without approval. Review and approve every draft first."
                    )
                )
            }
            AiTaskState.Loading -> AiLoadingBox(tr(language, "ग्राहक प्रश्न के लिए उत्तर तैयार किया जा रहा है...", "Drafting empathetic support response..."))
            is AiTaskState.Error -> AiErrorBox(state.message)
            is AiTaskState.Success -> {
                val r = state.data
                ObsidianCard(elevated = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(r.detectedIntent, style = MaterialTheme.typography.titleMedium, color = LuminousLavender, modifier = Modifier.weight(1f))
                        if (r.needsHumanRefundReview) {
                            StatusPill(
                                text = tr(language, "रिफंड रिव्यू जरूरी", "REFUND REVIEW"),
                                textColor = AlertRose,
                                containerColor = AlertRoseBg
                            )
                        } else {
                            StatusPill(
                                text = tr(language, "मंजूरी के लिए तैयार", "DRAFT READY"),
                                textColor = DemoAmber,
                                containerColor = DemoAmberBg
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(r.suggestedReply, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "${tr(language, "नीति नोट", "Policy Note")}: ${r.policyNote}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { onQueueSupportApproval(r) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalViolet, contentColor = TextPrimary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(tr(language, "उत्तर को मंजूरी कतार में भेजें", "Queue Reply in Approval Controls"))
                    }
                }
            }
        }
    }
}
