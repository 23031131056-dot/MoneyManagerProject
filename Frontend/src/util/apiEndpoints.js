// export const BASE_URL = "https://money-manager-app-427r.npm onrender.com/api/v1.0";
export const BASE_URL = "http://localhost:8080/api/v1.0";
const CLOUDINARY_CLOUD_NAME = "dkrhdecko";

export const API_ENDPOINTS = {
    LOGIN: "/login",
    REGISTER: "/register",
    GET_USER_INFO: "/profile",
    GET_ALL_CATEGORIES: "/categories",
    ADD_CATEGORY: "/categories",
    UPDATE_CATEGORY: (categoryId) => `/categories/${categoryId}`,
    GET_ALL_INCOMES: "/incomes",
    CATEGORY_BY_TYPE: (type) => `/categories/${type}`,
    ADD_INCOME: "/incomes",
    DELETE_INCOME: (incomeId) => `/incomes/${incomeId}`,
    INCOME_EXCEL_DOWNLOAD: "excel/download/income",
    EMAIL_INCOME: "/email/income-excel",
    GET_ALL_EXPENSE: "/expenses",
    ADD_EXPENSE: "/expenses",
    DELETE_EXPENSE: (expenseId) => `/expenses/${expenseId}`,
    EXPENSE_EXCEL_DOWNLOAD: "excel/download/expense",
    EMAIL_EXPENSE: "/email/expense-excel",
    APPLY_FILTERS: "/filter",
    DASHBOARD_DATA: "/dashboard",
    UPLOAD_IMAGE: `https://api.cloudinary.com/v1_1/${CLOUDINARY_CLOUD_NAME}/image/upload`,
    VITE_API_URL: "https://generativelanguage.googleapis.com/v1/models/gemini-2.5-flash:generateContent?key=AIzaSyDNjM51cx3P_Icb2LM4o5EibQcwcvxacXc",

    // Stage 3: Category ML & Predictions
    ML_TRAIN_CATEGORY: (categoryId) => `/ml/train/category/${categoryId}`,
    ML_TRAIN_ALL_CATEGORIES: "/ml/train/all-categories",
    ML_PREDICT_CATEGORY: (categoryId) => `/ml/predict/category/${categoryId}`,
    ML_PREDICT_MULTI_CATEGORY: "/ml/predict/multi-category",
    CATEGORY_ANALYTICS: (categoryId) => `/analytics/category/${categoryId}`,
    RECURRING_TRANSACTIONS: "/recurring-transactions",

    // Stage 4: Seasonal Analysis
    SEASONAL_PATTERNS: "/analytics/seasonal/patterns",
    UPCOMING_FESTIVALS: "/analytics/seasonal/festivals/upcoming",
    SEASONAL_PREDICTIONS: "/analytics/seasonal/predictions",
    SEASONAL_INSIGHTS: "/analytics/seasonal/insights",
    SEASONAL_MONTH: (month) => `/analytics/seasonal/month/${month}`,
    SEASONAL_FESTIVAL: (festivalName) => `/analytics/seasonal/festival/${festivalName}`,

    // Stage 4: Budget Recommendations
    BUDGET_SUGGESTIONS: "/budget/suggestions",
    BUDGET_50_30_20: "/budget/50-30-20",
    BUDGET_INSIGHTS: "/budget/insights",
    BUDGET_ADJUSTMENTS: "/budget/adjustments",
    BUDGET_CATEGORY: (categoryId) => `/budget/category/${categoryId}`,
    APPLY_BUDGET: (id) => `/budget/apply/${id}`,
    BUDGET_HISTORY: "/budget/history",

    // Stage 4: Anomaly Detection
    ANOMALIES: "/anomalies",
    RECENT_ANOMALIES: "/anomalies/recent",
    DETECT_ANOMALIES: "/anomalies/detect",

    // Stage 5: Auto-Categorization
    CATEGORIZATION_SUGGEST: "/categorization/suggest",
    CATEGORIZATION_LEARN: "/categorization/learn",
    CATEGORIZATION_ACCURACY: "/categorization/accuracy",
    SUPPORTED_CATEGORIES: "/categorization/supported-categories",

    // Stage 5: Merchant Intelligence
    MERCHANTS: "/merchants",
    TOP_MERCHANTS: "/merchants/top",
    RECENT_MERCHANTS: "/merchants/recent",
    MERCHANT_BREAKDOWN: "/merchants/breakdown",
}