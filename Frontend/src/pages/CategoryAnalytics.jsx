import { useState, useEffect } from "react";
import axios from "axios";
import { API_ENDPOINTS, BASE_URL } from "../util/apiEndpoints";
import Dashboard from "../components/Dashboard";
import { useUser } from "../hooks/useUser";
import { LineChart, Line, XAxis, YAxis, CartesianGrid, Tooltip, ResponsiveContainer, Legend } from "recharts";
import { List, TrendingUp, Target, Brain, BarChart3 } from "lucide-react";
import toast from "react-hot-toast";

const CategoryAnalytics = () => {
    useUser();

    const [categories, setCategories] = useState([]);
    const [selectedCategory, setSelectedCategory] = useState(null);
    const [categoryData, setCategoryData] = useState(null);
    const [predictions, setPredictions] = useState([]);
    const [loading, setLoading] = useState(true);

    useEffect(() => {
        fetchCategories();
    }, []);

    useEffect(() => {
        if (selectedCategory) {
            fetchCategoryAnalytics(selectedCategory);
        }
    }, [selectedCategory]);

    const fetchCategories = async () => {
        setLoading(true);
        try {
            const response = await axios.get(`${BASE_URL}${API_ENDPOINTS.GET_ALL_CATEGORIES}`);
            const cats = response.data || [];
            setCategories(cats);

            // Auto-select first category
            if (cats.length > 0 && !selectedCategory) {
                setSelectedCategory(cats[0].id);
            }
        } catch (error) {
            console.error("Error fetching categories:", error);
            toast.error("Failed to load categories");
        } finally {
            setLoading(false);
        }
    };

    const fetchCategoryAnalytics = async (categoryId) => {
        try {
            const [analyticsRes, predictionRes] = await Promise.all([
                axios.get(`${BASE_URL}${API_ENDPOINTS.CATEGORY_ANALYTICS(categoryId)}`),
                axios.get(`${BASE_URL}${API_ENDPOINTS.ML_PREDICT_CATEGORY(categoryId)}`)
            ]);

            setCategoryData(analyticsRes.data);
            setPredictions(predictionRes.data ? [predictionRes.data] : []);
        } catch (error) {
            console.error("Error fetching category analytics:", error);
            setCategoryData(null);
            setPredictions([]);
        }
    };

    const formatCurrency = (amount) => {
        return new Intl.NumberFormat('en-IN', {
            style: 'currency',
            currency: 'INR',
            maximumFractionDigits: 0
        }).format(amount || 0);
    };

    const getAccuracyColor = (accuracy) => {
        if (accuracy >= 80) return "text-green-600 bg-green-100";
        if (accuracy >= 60) return "text-yellow-600 bg-yellow-100";
        return "text-red-600 bg-red-100";
    };

    if (loading) {
        return (
            <Dashboard activeMenu="Category Analytics">
                <div className="flex items-center justify-center h-96">
                    <div className="text-center">
                        <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-purple-600 mx-auto"></div>
                        <p className="mt-4 text-gray-600">Loading category analytics...</p>
                    </div>
                </div>
            </Dashboard>
        );
    }

    const selectedCategoryName = categories.find(c => c.id === selectedCategory)?.name || "Category";

    // Prepare chart data (mock data for now - replace with actual historical data)
    const chartData = categoryData?.monthlyData || [];

    return (
        <Dashboard activeMenu="Category Analytics">
            <div className="p-6 space-y-6">
                {/* Header */}
                <div className="flex items-center justify-between">
                    <div>
                        <h1 className="text-3xl font-bold text-gray-900">Category Analytics</h1>
                        <p className="text-gray-600 mt-1">ML-powered insights for each spending category</p>
                    </div>
                    <BarChart3 className="w-10 h-10 text-purple-600" />
                </div>

                {/* Category Selector */}
                <div className="bg-white rounded-2xl shadow-lg p-6">
                    <label className="block text-sm font-medium text-gray-700 mb-2">
                        Select Category
                    </label>
                    <select
                        value={selectedCategory || ''}
                        onChange={(e) => setSelectedCategory(Number(e.target.value))}
                        className="w-full md:w-1/2 px-4 py-3 border border-gray-300 rounded-lg focus:ring-2 focus:ring-purple-500 focus:border-transparent"
                    >
                        {categories.map((cat) => (
                            <option key={cat.id} value={cat.id}>
                                {cat.name} ({cat.type})
                            </option>
                        ))}
                    </select>
                </div>

                {selectedCategory && categoryData && (
                    <>
                        {/* Summary Cards */}
                        <div className="grid grid-cols-1 md:grid-cols-4 gap-4">
                            <div className="bg-gradient-to-br from-purple-600 to-purple-700 rounded-xl p-4 text-white shadow-lg">
                                <div className="flex items-center justify-between mb-2">
                                    <List className="w-6 h-6" />
                                </div>
                                <h3 className="text-xs font-medium opacity-90">Total Transactions</h3>
                                <p className="text-2xl font-bold mt-1">{categoryData.totalTransactions || 0}</p>
                            </div>

                            <div className="bg-gradient-to-br from-pink-600 to-pink-700 rounded-xl p-4 text-white shadow-lg">
                                <div className="flex items-center justify-between mb-2">
                                    <TrendingUp className="w-6 h-6" />
                                </div>
                                <h3 className="text-xs font-medium opacity-90">Total Spent</h3>
                                <p className="text-2xl font-bold mt-1">{formatCurrency(categoryData.totalSpent || 0)}</p>
                            </div>

                            <div className="bg-gradient-to-br from-green-600 to-green-700 rounded-xl p-4 text-white shadow-lg">
                                <div className="flex items-center justify-between mb-2">
                                    <Target className="w-6 h-6" />
                                </div>
                                <h3 className="text-xs font-medium opacity-90">Average Amount</h3>
                                <p className="text-2xl font-bold mt-1">{formatCurrency(categoryData.averageAmount || 0)}</p>
                            </div>

                            <div className="bg-gradient-to-br from-blue-600 to-blue-700 rounded-xl p-4 text-white shadow-lg">
                                <div className="flex items-center justify-between mb-2">
                                    <Brain className="w-6 h-6" />
                                </div>
                                <h3 className="text-xs font-medium opacity-90">ML Accuracy</h3>
                                <p className="text-2xl font-bold mt-1">{categoryData.mlAccuracy || 'N/A'}%</p>
                            </div>
                        </div>

                        {/* ML Model Metrics */}
                        <div className="bg-white rounded-2xl shadow-lg p-6">
                            <div className="flex items-center gap-2 mb-4">
                                <Brain className="w-5 h-5 text-purple-600" />
                                <h2 className="text-xl font-bold text-gray-900">ML Model Performance</h2>
                            </div>

                            <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
                                <div className="bg-gray-50 rounded-lg p-4 border border-gray-200">
                                    <h3 className="text-sm text-gray-600 mb-1">Accuracy</h3>
                                    <p className={`text-2xl font-bold px-3 py-1 rounded-lg inline-block ${getAccuracyColor(categoryData.mlAccuracy || 0)}`}>
                                        {categoryData.mlAccuracy || 0}%
                                    </p>
                                </div>
                                <div className="bg-gray-50 rounded-lg p-4 border border-gray-200">
                                    <h3 className="text-sm text-gray-600 mb-1">MAE</h3>
                                    <p className="text-2xl font-bold text-gray-900">{formatCurrency(categoryData.mae || 0)}</p>
                                </div>
                                <div className="bg-gray-50 rounded-lg p-4 border border-gray-200">
                                    <h3 className="text-sm text-gray-600 mb-1">RMSE</h3>
                                    <p className="text-2xl font-bold text-gray-900">{formatCurrency(categoryData.rmse || 0)}</p>
                                </div>
                                <div className="bg-gray-50 rounded-lg p-4 border border-gray-200">
                                    <h3 className="text-sm text-gray-600 mb-1">Predictions</h3>
                                    <p className="text-2xl font-bold text-purple-700">{categoryData.predictionCount || 0}</p>
                                </div>
                            </div>
                        </div>

                        {/* Predictions */}
                        {predictions.length > 0 && (
                            <div className="bg-white rounded-2xl shadow-lg p-6">
                                <div className="flex items-center gap-2 mb-4">
                                    <Target className="w-5 h-5 text-purple-600" />
                                    <h2 className="text-xl font-bold text-gray-900">Next Month Prediction</h2>
                                </div>

                                {predictions.map((pred, index) => (
                                    <div key={index} className="bg-gradient-to-r from-purple-50 to-pink-50 rounded-xl p-6 border border-purple-200">
                                        <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
                                            <div>
                                                <h3 className="text-sm text-gray-600 mb-1">Predicted Amount</h3>
                                                <p className="text-3xl font-bold text-purple-700">{formatCurrency(pred.predictedAmount || 0)}</p>
                                            </div>
                                            <div>
                                                <h3 className="text-sm text-gray-600 mb-1">Confidence</h3>
                                                <p className="text-3xl font-bold text-pink-700">{pred.confidence || 0}%</p>
                                            </div>
                                            <div>
                                                <h3 className="text-sm text-gray-600 mb-1">Prediction Date</h3>
                                                <p className="text-lg font-semibold text-gray-900">
                                                    {pred.predictionMonth || new Date().toLocaleDateString('en-IN', { month: 'long', year: 'numeric' })}
                                                </p>
                                            </div>
                                        </div>
                                        {pred.insights && (
                                            <div className="mt-4 p-3 bg-white rounded-lg">
                                                <p className="text-sm text-gray-700">💡 {pred.insights}</p>
                                            </div>
                                        )}
                                    </div>
                                ))}
                            </div>
                        )}

                        {/* Spending Trend Chart */}
                        {chartData.length > 0 && (
                            <div className="bg-white rounded-2xl shadow-lg p-6">
                                <div className="flex items-center gap-2 mb-4">
                                    <TrendingUp className="w-5 h-5 text-purple-600" />
                                    <h2 className="text-xl font-bold text-gray-900">Spending Trend - {selectedCategoryName}</h2>
                                </div>

                                <ResponsiveContainer width="100%" height={300}>
                                    <LineChart data={chartData}>
                                        <CartesianGrid strokeDasharray="3 3" />
                                        <XAxis dataKey="month" />
                                        <YAxis />
                                        <Tooltip formatter={(value) => formatCurrency(value)} />
                                        <Legend />
                                        <Line type="monotone" dataKey="actual" stroke="#8B5CF6" strokeWidth={2} name="Actual" />
                                        <Line type="monotone" dataKey="predicted" stroke="#EC4899" strokeWidth={2} strokeDasharray="5 5" name="Predicted" />
                                    </LineChart>
                                </ResponsiveContainer>
                            </div>
                        )}
                    </>
                )}

                {!categoryData && selectedCategory && (
                    <div className="bg-white rounded-2xl shadow-lg p-12 text-center">
                        <Brain className="w-16 h-16 text-gray-400 mx-auto mb-4" />
                        <h3 className="text-xl font-bold text-gray-900 mb-2">No Analytics Available</h3>
                        <p className="text-gray-600">
                            Add more transactions in this category to see ML-powered analytics and predictions.
                        </p>
                    </div>
                )}
            </div>
        </Dashboard>
    );
};

export default CategoryAnalytics;
