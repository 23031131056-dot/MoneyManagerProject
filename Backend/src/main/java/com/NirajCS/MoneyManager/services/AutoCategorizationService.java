package com.NirajCS.MoneyManager.services;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import com.NirajCS.MoneyManager.dto.CategorySuggestionDTO;
import com.NirajCS.MoneyManager.entity.CategoryEntity;
import com.NirajCS.MoneyManager.repository.CategoryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Service for automatic expense categorization
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AutoCategorizationService {

    private final CategoryRepository categoryRepository;
    private final MerchantIntelligenceService merchantIntelligenceService;
    private final ProfileServices profileServices;

    // Keyword database for categorization
    private static final Map<String, List<String>> CATEGORY_KEYWORDS = new HashMap<>();

    static {
        // Food & Dining
        CATEGORY_KEYWORDS.put("Food", Arrays.asList(
                "restaurant", "cafe", "coffee", "pizza", "burger", "biryani", "dhaba", "hotel",
                "canteen", "mess", "food court", "tiffin", "lunch", "dinner", "breakfast",
                "swiggy", "zomato", "uber eats", "food delivery", "dominos", "mcdonalds", "kfc",
                "subway", "starbucks", "ccd", "barista"));

        CATEGORY_KEYWORDS.put("Groceries", Arrays.asList(
                "grocery", "supermarket", "kirana", "vegetables", "fruits", "milk", "bread",
                "dmart", "reliance fresh", "more", "big bazaar", "spencer", "nature's basket",
                "fresh", "market", "sabzi", "mandi", "provisions", "general store"));

        // Transportation
        CATEGORY_KEYWORDS.put("Fuel", Arrays.asList(
                "petrol", "diesel", "fuel", "gas station", "hp", "bharat petroleum", "indian oil",
                "shell", "essar", "reliance petroleum", "cng", "lpg"));

        CATEGORY_KEYWORDS.put("Transport", Arrays.asList(
                "metro", "bus", "train", "auto", "rickshaw", "ola", "uber", "rapido", "taxi",
                "cab", "railway", "irctc", "ticket", "pass", "toll", "parking", "bike rent",
                "scooter", "yulu", "bounce", "vogo"));

        CATEGORY_KEYWORDS.put("Vehicle Maintenance", Arrays.asList(
                "car service", "bike service", "vehicle maintenance", "car wash", "repair",
                "mechanic", "garage", "oil change", "tyre", "battery", "puncture", "servicing"));

        // Shopping
        CATEGORY_KEYWORDS.put("Clothing", Arrays.asList(
                "clothing", "fashion", "apparel", "shirt", "jeans", "shoes", "footwear",
                "myntra", "ajio", "lifestyle", "pantaloons", "westside", "max", "zara",
                "h&m", "uniqlo", "nike", "adidas", "puma", "reebok", "bata"));

        CATEGORY_KEYWORDS.put("Electronics", Arrays.asList(
                "electronics", "mobile", "laptop", "computer", "amazon", "flipkart", "gadgets",
                "phone", "tablet", "headphones", "earphones", "charger", "cable", "accessories",
                "croma", "reliance digital", "vijay sales", "samsung", "apple", "mi", "oneplus"));

        CATEGORY_KEYWORDS.put("Shopping", Arrays.asList(
                "shopping", "mall", "store", "market", "bazaar", "online shopping", "purchase",
                "buy", "shop", "retail", "outlet"));

        // Utilities
        CATEGORY_KEYWORDS.put("Electricity", Arrays.asList(
                "electricity", "power bill", "mseb", "electricity board", "power", "electric",
                "bescom", "tsspdcl", "kseb", "tneb"));

        CATEGORY_KEYWORDS.put("Water", Arrays.asList(
                "water bill", "water tax", "water supply", "municipal water"));

        CATEGORY_KEYWORDS.put("Internet", Arrays.asList(
                "internet", "broadband", "wifi", "airtel", "jio fiber", "act fibernet",
                "hathway", "tikona", "bsnl", "mtnl", "fiber", "connection"));

        CATEGORY_KEYWORDS.put("Mobile Recharge", Arrays.asList(
                "mobile recharge", "prepaid", "postpaid", "phone bill", "recharge",
                "airtel recharge", "jio recharge", "vi recharge", "bsnl recharge"));

        // Healthcare
        CATEGORY_KEYWORDS.put("Medical", Arrays.asList(
                "hospital", "clinic", "doctor", "medical", "pharmacy", "medicine", "apollo",
                "fortis", "max healthcare", "medanta", "aiims", "health", "consultation",
                "checkup", "lab", "diagnostic", "pathology", "medplus", "apollo pharmacy",
                "netmeds", "1mg", "pharmeasy"));

        CATEGORY_KEYWORDS.put("Health Insurance", Arrays.asList(
                "health insurance", "medical insurance", "policy premium", "insurance premium",
                "mediclaim"));

        // Entertainment
        CATEGORY_KEYWORDS.put("Entertainment", Arrays.asList(
                "movie", "cinema", "pvr", "inox", "multiplex", "film", "theatre",
                "netflix", "amazon prime", "hotstar", "spotify", "youtube premium",
                "concert", "event", "show", "ticket", "entertainment", "gaming", "games",
                "playstation", "xbox", "steam"));

        // Education
        CATEGORY_KEYWORDS.put("Education", Arrays.asList(
                "school", "college", "university", "tuition", "coaching", "course", "fees",
                "education", "books", "stationery", "exam", "udemy", "coursera", "byju",
                "unacademy", "library"));

        // Rent & Housing
        CATEGORY_KEYWORDS.put("Rent", Arrays.asList(
                "rent", "house rent", "flat rent", "apartment rent", "lease", "housing",
                "accommodation"));

        CATEGORY_KEYWORDS.put("Home Maintenance", Arrays.asList(
                "plumber", "electrician", "carpenter", "painter", "cleaning", "maid",
                "maintenance", "repair", "home service", "urban company", "housekeeping"));

        // Personal Care
        CATEGORY_KEYWORDS.put("Personal Care", Arrays.asList(
                "salon", "spa", "haircut", "grooming", "beauty", "parlour", "massage",
                "lakme", "naturals", "jawed habib", "cosmetics", "skincare"));

        // Fitness
        CATEGORY_KEYWORDS.put("Fitness", Arrays.asList(
                "gym", "fitness", "yoga", "workout", "trainer", "sports", "swimming",
                "cult fit", "gold's gym", "fitness first", "exercise"));

        // Investments
        CATEGORY_KEYWORDS.put("Investments", Arrays.asList(
                "mutual fund", "sip", "stocks", "shares", "investment", "zerodha", "groww",
                "upstox", "angel broking", "lic", "policy", "fd", "fixed deposit", "ppf"));

        // Gifts & Donations
        CATEGORY_KEYWORDS.put("Gifts", Arrays.asList(
                "gift", "present", "birthday", "anniversary", "wedding", "donation",
                "charity", "ngo", "contribution"));

        // Travel
        CATEGORY_KEYWORDS.put("Travel", Arrays.asList(
                "flight", "hotel", "booking", "makemytrip", "goibibo", "cleartrip", "yatra",
                "oyo", "airbnb", "travel", "vacation", "holiday", "tour", "trip"));

        // Miscellaneous
        CATEGORY_KEYWORDS.put("Subscriptions", Arrays.asList(
                "subscription", "membership", "renewal", "annual", "monthly subscription"));
    }

    /**
     * Auto-categorize based on description and merchant
     */
    public CategoryEntity autoCategorizeSuggestion(String description, String merchant, BigDecimal amount) {
        List<CategorySuggestionDTO> suggestions = getSuggestedCategories(description, merchant);

        if (!suggestions.isEmpty() && suggestions.get(0).getConfidence() >= 0.7) {
            return categoryRepository.findById(suggestions.get(0).getCategoryId()).orElse(null);
        }

        return null; // Return null if confidence is low
    }

    /**
     * Get suggested categories with confidence scores
     */
    public List<CategorySuggestionDTO> getSuggestedCategories(String description, String merchant) {
        List<CategorySuggestionDTO> suggestions = new ArrayList<>();

        // 1. Check merchant history (highest confidence)
        CategoryEntity merchantCategory = merchantIntelligenceService.suggestCategoryForMerchant(merchant);
        if (merchantCategory != null) {
            suggestions.add(CategorySuggestionDTO.builder()
                    .categoryId(merchantCategory.getId())
                    .categoryName(merchantCategory.getName())
                    .confidence(0.95)
                    .reason("Based on your previous transactions with this merchant")
                    .matchType("MERCHANT")
                    .merchantName(merchant)
                    .build());
        }

        // 2. Keyword matching
        String searchText = (description + " " + (merchant != null ? merchant : "")).toLowerCase();
        Map<String, Double> categoryScores = new HashMap<>();
        Map<String, String> matchedKeywords = new HashMap<>();

        for (Map.Entry<String, List<String>> entry : CATEGORY_KEYWORDS.entrySet()) {
            String categoryName = entry.getKey();
            List<String> keywords = entry.getValue();

            for (String keyword : keywords) {
                if (searchText.contains(keyword.toLowerCase())) {
                    double score = calculateKeywordScore(keyword, searchText);
                    if (score > categoryScores.getOrDefault(categoryName, 0.0)) {
                        categoryScores.put(categoryName, score);
                        matchedKeywords.put(categoryName, keyword);
                    }
                }
            }
        }

        // Convert scores to suggestions
        for (Map.Entry<String, Double> entry : categoryScores.entrySet()) {
            String categoryName = entry.getKey();
            Double confidence = entry.getValue();

            categoryRepository.findByProfileIdAndName(profileServices.getCurrentProfile().getId(), categoryName)
                    .ifPresent(category -> suggestions.add(CategorySuggestionDTO.builder()
                            .categoryId(category.getId())
                            .categoryName(category.getName())
                            .confidence(confidence)
                            .reason("Matched keyword: " + matchedKeywords.get(categoryName))
                            .matchType("KEYWORD")
                            .matchedKeyword(matchedKeywords.get(categoryName))
                            .build()));
        }

        // Sort by confidence (descending)
        suggestions.sort((a, b) -> Double.compare(b.getConfidence(), a.getConfidence()));

        return suggestions.stream().limit(5).collect(Collectors.toList());
    }

    /**
     * Calculate keyword match score
     */
    private double calculateKeywordScore(String keyword, String searchText) {
        // Exact match gets higher score
        if (searchText.equals(keyword.toLowerCase())) {
            return 0.9;
        }

        // Word boundary match
        if (searchText.matches(".*\\b" + keyword.toLowerCase() + "\\b.*")) {
            return 0.85;
        }

        // Contains match
        return 0.75;
    }

    /**
     * Learn from user correction
     */
    public void learnFromUserCorrection(Long expenseId, Long oldCategoryId, Long newCategoryId) {
        // This would update ML model or keyword weights
        // For now, just log the correction
        log.info("User corrected category from {} to {} for expense {}",
                oldCategoryId, newCategoryId, expenseId);

        // Future: Update merchant default category, adjust keyword weights, etc.
    }

    /**
     * Get categorization accuracy metrics
     */
    public Map<String, Integer> getCategorizationAccuracy() {
        // This would calculate accuracy based on user corrections
        // Placeholder implementation
        Map<String, Integer> metrics = new HashMap<>();
        metrics.put("totalSuggestions", 100);
        metrics.put("acceptedSuggestions", 85);
        metrics.put("rejectedSuggestions", 15);
        metrics.put("accuracyPercentage", 85);

        return metrics;
    }

    /**
     * Get all supported categories for auto-categorization
     */
    public List<String> getSupportedCategories() {
        return new ArrayList<>(CATEGORY_KEYWORDS.keySet());
    }
}
