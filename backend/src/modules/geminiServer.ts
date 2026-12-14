import { GoogleGenAI } from "@google/genai";
import { loadConfig } from "../config";

const MODEL_NAME = "gemini-3.8-flash";

function getGeminiClient(): GoogleGenAI {
  const key = loadConfig().geminiApiKey;
  if (!key) {
    throw new Error("GEMINI_API_KEY is not configured in server environment variables.");
  }
  return new GoogleGenAI({ apiKey: key });
}

function languagePrompt(language: "HI" | "EN"): string {
  return language === "HI"
    ? "Respond strictly in clear, modern Hindi (Devanagari script)."
    : "Respond strictly in concise executive English.";
}

export async function runServerProductResearch(
  niche: string,
  category: string,
  language: "HI" | "EN"
): Promise<{ ideas: Array<Record<string, unknown>> }> {
  const ai = getGeminiClient();
  const prompt = [
    "You are Product Research AI running on the AI Digital CEO backend.",
    `Category: ${category}. Focus: ${niche || "original cute animal stickers, printable planners, ebooks, templates"}.`,
    "Return JSON: { \"ideas\": [{ \"title\": string, \"category\": string, \"demandScore\": number, \"targetAudience\": string, \"suggestedPriceInr\": number, \"whyItSells\": string, \"seoKeywords\": string[] }] }.",
    "Generate 3 copyright-safe, original digital product ideas. Never fabricate sales.",
    languagePrompt(language),
  ].join("\n");

  const response = await ai.models.generateContent({
    model: MODEL_NAME,
    contents: prompt,
    config: { responseMimeType: "application/json" },
  });
  return JSON.parse(response.text || "{\"ideas\":[]}");
}

export async function runServerProductCreator(
  concept: string,
  category: string,
  language: "HI" | "EN"
): Promise<Record<string, unknown>> {
  const ai = getGeminiClient();
  const prompt = [
    "You are Digital Product Creator running on the AI Digital CEO backend.",
    `Category: ${category}. Concept: ${concept}`,
    "Return JSON: { \"title\": string, \"description\": string, \"outline\": string, \"suggestedPriceInr\": number, \"estimatedCostInr\": number, \"seoTags\": string[] }.",
    "Include exact deliverable assets needed (PNG sticker sheets, print-ready PDF pages, ebook chapters, or editable templates).",
    languagePrompt(language),
  ].join("\n");

  const response = await ai.models.generateContent({
    model: MODEL_NAME,
    contents: prompt,
    config: { responseMimeType: "application/json" },
  });
  return JSON.parse(response.text || "{}");
}

export async function runServerQualityAudit(
  product: { title: string; category: string; description: string; outline: string; priceInr: number },
  language: "HI" | "EN"
): Promise<Record<string, unknown>> {
  const ai = getGeminiClient();
  const prompt = [
    "You are Quality Review AI performing an honest pre-publish copyright & completeness audit.",
    `Product: ${product.title} (${product.category}) | INR ${product.priceInr}`,
    `Description: ${product.description}`,
    `Outline: ${product.outline}`,
    "Return JSON: { \"qualityScore\": number, \"originalityVerdict\": string, \"missingItems\": string[], \"recommendation\": string }.",
    languagePrompt(language),
  ].join("\n");

  const response = await ai.models.generateContent({
    model: MODEL_NAME,
    contents: prompt,
    config: { responseMimeType: "application/json" },
  });
  return JSON.parse(response.text || "{}");
}

export async function runServerMarketingDraft(
  productTitle: string,
  category: string,
  offerNote: string,
  language: "HI" | "EN"
): Promise<Record<string, unknown>> {
  const ai = getGeminiClient();
  const prompt = [
    "You are Marketing AI drafting an approval-gated organic launch campaign (zero unapproved ad spend).",
    `Product: ${productTitle} (${category}). Angle: ${offerNote || "Original instant digital download"}.`,
    "Return JSON: { \"campaignHeadline\": string, \"instagramReelsScript\": string, \"pinterestSeoPin\": string, \"whatsappBroadcast\": string, \"callToAction\": string }.",
    languagePrompt(language),
  ].join("\n");

  const response = await ai.models.generateContent({
    model: MODEL_NAME,
    contents: prompt,
    config: { responseMimeType: "application/json" },
  });
  return JSON.parse(response.text || "{}");
}

export async function runServerSupportDraft(
  customerMessage: string,
  productContext: string,
  language: "HI" | "EN"
): Promise<Record<string, unknown>> {
  const ai = getGeminiClient();
  const prompt = [
    "You are Customer Support AI drafting a human-approved response.",
    `Message: ${customerMessage}`,
    `Product: ${productContext || "Digital download order"}`,
    "Never authorize refunds automatically; flag needsHumanRefundReview=true for any refund/billing dispute.",
    "Return JSON: { \"detectedIntent\": string, \"suggestedReply\": string, \"policyNote\": string, \"needsHumanRefundReview\": boolean }.",
    languagePrompt(language),
  ].join("\n");

  const response = await ai.models.generateContent({
    model: MODEL_NAME,
    contents: prompt,
    config: { responseMimeType: "application/json" },
  });
  return JSON.parse(response.text || "{}");
}

export async function runServerDailyBriefing(
  metrics: {
    realRevenueInr: number;
    realProfitInr: number;
    realOrdersCount: number;
    realProductsCount: number;
    pendingApprovalsCount: number;
  },
  language: "HI" | "EN"
): Promise<{ headline: string; executiveSummary: string; actionItems: string[] }> {
  const ai = getGeminiClient();
  const prompt = [
    "You are AI Digital CEO synthesizing today's verified executive daily report.",
    "STRICT RULE: Report ONLY verified real numbers. Never invent sales, payouts, or completed uploads.",
    JSON.stringify(metrics),
    "Return JSON: { \"headline\": string, \"executiveSummary\": string, \"actionItems\": string[] }.",
    languagePrompt(language),
  ].join("\n");

  const response = await ai.models.generateContent({
    model: MODEL_NAME,
    contents: prompt,
    config: { responseMimeType: "application/json" },
  });
  return JSON.parse(response.text || "{\"headline\":\"\",\"executiveSummary\":\"\",\"actionItems\":[]}");
}
