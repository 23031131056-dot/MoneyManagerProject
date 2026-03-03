import { useState, useEffect } from "react";
import axios from "axios";
import { API_ENDPOINTS, BASE_URL } from "../util/apiEndpoints";
import Dashboard from "../components/Dashboard";
import { useUser } from "../hooks/useUser";
import { Calendar, TrendingUp, Sparkles, IndianRupee, Gift } from "lucide-react";
import toast from "react-hot-toast";

const SeasonalAnalysis = () => {
    useUser();

    const [upcomingFestivals, setUpcomingFestivals] = useState([]);
    const [seasonalPatterns, setSeasonalPatterns] = useState([]);
    const [predictions, setPredictions] = useState([]);
    const [insights, setInsights] = useState([]);
    const [loading, setLoading] = useState(true);

    useEffect(() => {
        fetchSeasonalData();
    }, []);

    const fetchSeasonalData = async () => {
        setLoading(true);
        try {
            const [festivalsRes, patternsRes, predictionsRes, insightsRes] = await Promise.all([
                axios.get(`${BASE_URL}${API_ENDPOINTS.UPCOMING_FESTIVALS}`),
                axios.get(`${BASE_URL}${API_ENDPOINTS.SEASONAL_PATTERNS}`),
                axios.get(`${BASE_URL}${API_ENDPOINTS.SEASONAL_PREDICTIONS}`),
                axios.get(`${BASE_URL}${API_ENDPOINTS.SEASONAL_INSIGHTS}`)
            ]);

            setUpcomingFestivals(festivalsRes.data || []);
            setSeasonalPatterns(patternsRes.data || []);
            setPredictions(predictionsRes.data || []);
            setInsights(insightsRes.data || []);
        } catch (error) {
            console.error("Error fetching seasonal data:", error);
            toast.error("Failed to load seasonal analysis");
        } finally {
            setLoading(false);
        }
    };

    const getFestivalIcon = (festivalName) => {
        const icons = {
            "Diwali": "🪔",
            "Holi": "🎨",
            "Eid": "🌙",
            "Christmas": "🎄",
            "Durga Puja": "🙏",
            "Ganesh Chaturthi": "🐘",
            "Raksha Bandhan": "🎀",
            "Navratri": "💃",
            "Pongal": "🌾",
            "Onam": "🌺",
            "Dussehra": "🏹",
            "Janmashtami": "🦚",
            "Makar Sankranti": "🪁"
        };
        return icons[festivalName] || "🎉";
    };

    const formatCurrency = (amount) => {
        return new Intl.NumberFormat('en-IN', {
            style: 'currency',
            currency: 'INR',
            maximumFractionDigits: 0
        }).format(amount);
    };

    const getDaysUntil = (dateString) => {
        const festivalDate = new Date(dateString);
        const today = new Date();
        const diffTime = festivalDate - today;
        const diffDays = Math.ceil(diffTime / (1000 * 60 * 60 * 24));
        return diffDays;
    };

    if (loading) {
        return (
            <Dashboard activeMenu="Seasonal Analysis">
                <div className="flex items-center justify-center h-96">
                    <div className="text-center">
                        <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-purple-600 mx-auto"></div>
                        <p className="mt-4 text-gray-600">Loading seasonal analysis...</p>
                    </div>
                </div>
            </Dashboard>
        );
    }

    return (
        <Dashboard activeMenu="Seasonal Analysis">
            <div className="p-6 space-y-6">
                {/* Header */}
                <div className="flex items-center justify-between">
                    <div>
                        <h1 className="text-3xl font-bold text-gray-900">Seasonal Analysis</h1>
                        <p className="text-gray-600 mt-1">Track festival spending and seasonal patterns</p>
                    </div>
                    <Calendar className="w-10 h-10 text-purple-600" />
                </div>

                {/* Upcoming Festivals */}
                <div className="bg-white rounded-2xl shadow-lg p-6">
                    <div className="flex items-center gap-2 mb-4">
                        <Gift className="w-5 h-5 text-purple-600" />
                        <h2 className="text-xl font-bold text-gray-900">Upcoming Festivals</h2>
                    </div>

                    <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
                        {upcomingFestivals.map((festival, index) => {
                            const daysUntil = getDaysUntil(festival.festivalDate);
                            return (
                                <div
                                    key={index}
                                    className="bg-gradient-to-br from-purple-50 to-pink-50 rounded-xl p-4 border border-purple-200 hover:shadow-md transition-all"
                                >
                                    <div className="flex items-start justify-between mb-3">
                                        <div className="flex items-center gap-2">
                                            <span className="text-3xl">{getFestivalIcon(festival.festivalName)}</span>
                                            <div>
                                                <h3 className="font-bold text-gray-900">{festival.festivalName}</h3>
                                                <p className="text-xs text-gray-600">
                                                    {new Date(festival.festivalDate).toLocaleDateString('en-IN', {
                                                        month: 'short',
                                                        day: 'numeric',
                                                        year: 'numeric'
                                                    })}
                                                </p>
                                            </div>
                                        </div>
                                        <span className="bg-purple-600 text-white text-xs px-2 py-1 rounded-full">
                                            {daysUntil} days
                                        </span>
                                    </div>

                                    <div className="space-y-2">
                                        <div className="flex justify-between items-center">
                                            <span className="text-sm text-gray-600">Avg Spending:</span>
                                            <span className="font-semibold text-gray-900">
                                                {formatCurrency(festival.averageSpending || 0)}
                                            </span>
                                        </div>
                                        <div className="flex justify-between items-center">
                                            <span className="text-sm text-gray-600">Predicted:</span>
                                            <span className="font-semibold text-purple-700">
                                                {formatCurrency(festival.predictedSpending || 0)}
                                            </span>
                                        </div>
                                        {festival.budgetRecommendation && (
                                            <div className="mt-2 p-2 bg-white rounded-lg">
                                                <p className="text-xs text-gray-700">
                                                    💡 {festival.budgetRecommendation}
                                                </p>
                                            </div>
                                        )}
                                    </div>
                                </div>
                            );
                        })}
                    </div>

                    {upcomingFestivals.length === 0 && (
                        <div className="text-center py-8 text-gray-500">
                            <Gift className="w-12 h-12 mx-auto mb-2 opacity-50" />
                            <p>No upcoming festivals in the next 90 days</p>
                        </div>
                    )}
                </div>

                {/* Seasonal Patterns */}
                <div className="bg-white rounded-2xl shadow-lg p-6">
                    <div className="flex items-center gap-2 mb-4">
                        <TrendingUp className="w-5 h-5 text-purple-600" />
                        <h2 className="text-xl font-bold text-gray-900">Seasonal Spending Patterns</h2>
                    </div>

                    <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                        {seasonalPatterns.slice(0, 6).map((pattern, index) => (
                            <div
                                key={index}
                                className="bg-gray-50 rounded-xl p-4 border border-gray-200"
                            >
                                <div className="flex items-center justify-between mb-2">
                                    <h3 className="font-bold text-gray-900">{pattern.festivalName}</h3>
                                    <span className="text-2xl">{getFestivalIcon(pattern.festivalName)}</span>
                                </div>
                                <div className="space-y-1 text-sm">
                                    <div className="flex justify-between">
                                        <span className="text-gray-600">Total Spent:</span>
                                        <span className="font-semibold">{formatCurrency(pattern.totalSpent || 0)}</span>
                                    </div>
                                    <div className="flex justify-between">
                                        <span className="text-gray-600">Transactions:</span>
                                        <span className="font-semibold">{pattern.transactionCount || 0}</span>
                                    </div>
                                    <div className="flex justify-between">
                                        <span className="text-gray-600">Avg Amount:</span>
                                        <span className="font-semibold">{formatCurrency(pattern.averageAmount || 0)}</span>
                                    </div>
                                </div>
                            </div>
                        ))}
                    </div>
                </div>

                {/* AI Insights */}
                <div className="bg-gradient-to-r from-purple-600 to-pink-600 rounded-2xl shadow-lg p-6 text-white">
                    <div className="flex items-center gap-2 mb-4">
                        <Sparkles className="w-5 h-5" />
                        <h2 className="text-xl font-bold">AI-Powered Insights</h2>
                    </div>

                    <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                        {insights.map((insight, index) => (
                            <div
                                key={index}
                                className="bg-white/10 backdrop-blur-sm rounded-xl p-4 border border-white/20"
                            >
                                <p className="text-sm leading-relaxed">{insight.message || insight}</p>
                            </div>
                        ))}
                    </div>

                    {insights.length === 0 && (
                        <p className="text-white/80 text-center py-4">
                            Add more transactions to get personalized seasonal insights
                        </p>
                    )}
                </div>
            </div>
        </Dashboard>
    );
};

export default SeasonalAnalysis;
