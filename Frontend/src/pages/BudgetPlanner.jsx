import { useState, useEffect } from "react";
import axios from "axios";
import { API_ENDPOINTS, BASE_URL } from "../util/apiEndpoints";
import Dashboard from "../components/Dashboard";
import { useUser } from "../hooks/useUser";
import { PieChart, Pie, Cell, ResponsiveContainer, Legend, Tooltip } from "recharts";
import { PiggyBank, TrendingUp, AlertCircle, CheckCircle, IndianRupee } from "lucide-react";
import toast from "react-hot-toast";

const BudgetPlanner = () => {
    useUser();

    const [budgetData, setBudgetData] = useState(null);
    const [suggestions, setSuggestions] = useState([]);
    const [insights, setInsights] = useState([]);
    const [loading, setLoading] = useState(true);

    useEffect(() => {
        fetchBudgetData();
    }, []);

    const fetchBudgetData = async () => {
        setLoading(true);
        try {
            const [budgetRes, suggestionsRes, insightsRes] = await Promise.all([
                axios.get(`${BASE_URL}${API_ENDPOINTS.BUDGET_50_30_20}`),
                axios.get(`${BASE_URL}${API_ENDPOINTS.BUDGET_SUGGESTIONS}`),
                axios.get(`${BASE_URL}${API_ENDPOINTS.BUDGET_INSIGHTS}`)
            ]);

            setBudgetData(budgetRes.data);
            setSuggestions(suggestionsRes.data || []);
            setInsights(insightsRes.data || []);
        } catch (error) {
            console.error("Error fetching budget data:", error);
            toast.error("Failed to load budget data");
        } finally {
            setLoading(false);
        }
    };

    const applyRecommendation = async (recommendationId) => {
        try {
            await axios.post(`${BASE_URL}${API_ENDPOINTS.APPLY_BUDGET(recommendationId)}`);
            toast.success("Budget recommendation applied!");
            fetchBudgetData();
        } catch (error) {
            console.error("Error applying recommendation:", error);
            toast.error("Failed to apply recommendation");
        }
    };

    const formatCurrency = (amount) => {
        return new Intl.NumberFormat('en-IN', {
            style: 'currency',
            currency: 'INR',
            maximumFractionDigits: 0
        }).format(amount || 0);
    };

    const getPriorityColor = (priority) => {
        const colors = {
            HIGH: "bg-red-100 text-red-700 border-red-300",
            MEDIUM: "bg-yellow-100 text-yellow-700 border-yellow-300",
            LOW: "bg-green-100 text-green-700 border-green-300"
        };
        return colors[priority] || colors.MEDIUM;
    };

    const getPriorityIcon = (priority) => {
        return priority === "HIGH" ? <AlertCircle className="w-4 h-4" /> : <CheckCircle className="w-4 h-4" />;
    };

    if (loading) {
        return (
            <Dashboard activeMenu="Budget Planner">
                <div className="flex items-center justify-center h-96">
                    <div className="text-center">
                        <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-purple-600 mx-auto"></div>
                        <p className="mt-4 text-gray-600">Loading budget analysis...</p>
                    </div>
                </div>
            </Dashboard>
        );
    }

    // Prepare 50-30-20 chart data
    const chartData = budgetData ? [
        { name: "Needs (50%)", value: budgetData.needsActual || 0, recommended: budgetData.needsRecommended || 0, color: "#8B5CF6" },
        { name: "Wants (30%)", value: budgetData.wantsActual || 0, recommended: budgetData.wantsRecommended || 0, color: "#EC4899" },
        { name: "Savings (20%)", value: budgetData.savingsActual || 0, recommended: budgetData.savingsRecommended || 0, color: "#10B981" }
    ] : [];

    const COLORS = ["#8B5CF6", "#EC4899", "#10B981"];

    return (
        <Dashboard activeMenu="Budget Planner">
            <div className="p-6 space-y-6">
                {/* Header */}
                <div className="flex items-center justify-between">
                    <div>
                        <h1 className="text-3xl font-bold text-gray-900">Budget Planner</h1>
                        <p className="text-gray-600 mt-1">Smart budget recommendations based on 50-30-20 rule</p>
                    </div>
                    <PiggyBank className="w-10 h-10 text-purple-600" />
                </div>

                {/* 50-30-20 Rule Overview */}
                <div className="bg-white rounded-2xl shadow-lg p-6">
                    <h2 className="text-xl font-bold text-gray-900 mb-4">50-30-20 Budget Breakdown</h2>

                    <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
                        {/* Pie Chart */}
                        <div className="flex items-center justify-center">
                            <ResponsiveContainer width="100%" height={300}>
                                <PieChart>
                                    <Pie
                                        data={chartData}
                                        cx="50%"
                                        cy="50%"
                                        labelLine={false}
                                        label={({ name, percent }) => `${name.split(' ')[0]} ${(percent * 100).toFixed(0)}%`}
                                        outerRadius={100}
                                        fill="#8884d8"
                                        dataKey="value"
                                    >
                                        {chartData.map((entry, index) => (
                                            <Cell key={`cell-${index}`} fill={COLORS[index % COLORS.length]} />
                                        ))}
                                    </Pie>
                                    <Tooltip formatter={(value) => formatCurrency(value)} />
                                </PieChart>
                            </ResponsiveContainer>
                        </div>

                        {/* Breakdown Cards */}
                        <div className="space-y-4">
                            {chartData.map((item, index) => (
                                <div
                                    key={index}
                                    className="bg-gray-50 rounded-xl p-4 border border-gray-200"
                                >
                                    <div className="flex items-center justify-between mb-2">
                                        <div className="flex items-center gap-2">
                                            <div
                                                className="w-4 h-4 rounded-full"
                                                style={{ backgroundColor: item.color }}
                                            ></div>
                                            <h3 className="font-bold text-gray-900">{item.name}</h3>
                                        </div>
                                    </div>
                                    <div className="space-y-1 text-sm">
                                        <div className="flex justify-between">
                                            <span className="text-gray-600">Current:</span>
                                            <span className="font-semibold">{formatCurrency(item.value)}</span>
                                        </div>
                                        <div className="flex justify-between">
                                            <span className="text-gray-600">Recommended:</span>
                                            <span className="font-semibold text-purple-700">{formatCurrency(item.recommended)}</span>
                                        </div>
                                        <div className="flex justify-between">
                                            <span className="text-gray-600">Difference:</span>
                                            <span className={`font-semibold ${item.value > item.recommended ? 'text-red-600' : 'text-green-600'}`}>
                                                {formatCurrency(Math.abs(item.value - item.recommended))}
                                                {item.value > item.recommended ? ' over' : ' under'}
                                            </span>
                                        </div>
                                    </div>
                                </div>
                            ))}
                        </div>
                    </div>

                    {/* Budget Health Score */}
                    {budgetData && (
                        <div className="mt-6 p-4 bg-gradient-to-r from-purple-50 to-pink-50 rounded-xl border border-purple-200">
                            <div className="flex items-center justify-between">
                                <div>
                                    <h3 className="font-bold text-gray-900">Budget Health Score</h3>
                                    <p className="text-sm text-gray-600">Based on 50-30-20 adherence</p>
                                </div>
                                <div className="text-right">
                                    <div className="text-3xl font-bold text-purple-700">
                                        {budgetData.healthScore || 'N/A'}%
                                    </div>
                                    <p className="text-xs text-gray-600">
                                        {budgetData.healthScore >= 80 ? 'Excellent' :
                                            budgetData.healthScore >= 60 ? 'Good' :
                                                budgetData.healthScore >= 40 ? 'Fair' : 'Needs Improvement'}
                                    </p>
                                </div>
                            </div>
                        </div>
                    )}
                </div>

                {/* Budget Suggestions */}
                <div className="bg-white rounded-2xl shadow-lg p-6">
                    <div className="flex items-center gap-2 mb-4">
                        <TrendingUp className="w-5 h-5 text-purple-600" />
                        <h2 className="text-xl font-bold text-gray-900">Budget Recommendations</h2>
                    </div>

                    <div className="space-y-3">
                        {suggestions.map((suggestion, index) => (
                            <div
                                key={index}
                                className={`p-4 rounded-xl border-2 ${getPriorityColor(suggestion.priority)}`}
                            >
                                <div className="flex items-start justify-between">
                                    <div className="flex-1">
                                        <div className="flex items-center gap-2 mb-2">
                                            {getPriorityIcon(suggestion.priority)}
                                            <h3 className="font-bold">{suggestion.category || 'General'}</h3>
                                            <span className="text-xs px-2 py-0.5 rounded-full bg-white/50">
                                                {suggestion.priority}
                                            </span>
                                        </div>
                                        <p className="text-sm mb-2">{suggestion.recommendation}</p>
                                        <div className="flex gap-4 text-xs">
                                            <span>Current: {formatCurrency(suggestion.currentAmount)}</span>
                                            <span>Suggested: {formatCurrency(suggestion.suggestedAmount)}</span>
                                            <span className="font-semibold">
                                                Save: {formatCurrency(suggestion.potentialSavings)}
                                            </span>
                                        </div>
                                    </div>
                                    {suggestion.id && (
                                        <button
                                            onClick={() => applyRecommendation(suggestion.id)}
                                            className="ml-4 px-4 py-2 bg-purple-600 text-white rounded-lg hover:bg-purple-700 text-sm font-medium whitespace-nowrap"
                                        >
                                            Apply
                                        </button>
                                    )}
                                </div>
                            </div>
                        ))}
                    </div>

                    {suggestions.length === 0 && (
                        <div className="text-center py-8 text-gray-500">
                            <CheckCircle className="w-12 h-12 mx-auto mb-2 opacity-50" />
                            <p>Your budget is well-balanced! No recommendations at this time.</p>
                        </div>
                    )}
                </div>

                {/* AI Insights */}
                <div className="bg-gradient-to-r from-purple-600 to-pink-600 rounded-2xl shadow-lg p-6 text-white">
                    <div className="flex items-center gap-2 mb-4">
                        <IndianRupee className="w-5 h-5" />
                        <h2 className="text-xl font-bold">Budget Insights</h2>
                    </div>

                    <div className="space-y-3">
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
                            Add more transactions to get personalized budget insights
                        </p>
                    )}
                </div>
            </div>
        </Dashboard>
    );
};

export default BudgetPlanner;
