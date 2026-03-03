import { useState, useEffect } from "react";
import axios from "axios";
import { API_ENDPOINTS, BASE_URL } from "../util/apiEndpoints";
import Dashboard from "../components/Dashboard";
import { useUser } from "../hooks/useUser";
import { BarChart, Bar, XAxis, YAxis, CartesianGrid, Tooltip, ResponsiveContainer, PieChart, Pie, Cell, Legend } from "recharts";
import { Store, TrendingUp, ShoppingBag, MapPin, IndianRupee } from "lucide-react";
import toast from "react-hot-toast";

const MerchantAnalytics = () => {
    useUser();

    const [merchants, setMerchants] = useState([]);
    const [topMerchants, setTopMerchants] = useState([]);
    const [breakdown, setBreakdown] = useState([]);
    const [loading, setLoading] = useState(true);

    useEffect(() => {
        fetchMerchantData();
    }, []);

    const fetchMerchantData = async () => {
        setLoading(true);
        try {
            const [merchantsRes, topRes, breakdownRes] = await Promise.all([
                axios.get(`${BASE_URL}${API_ENDPOINTS.MERCHANTS}`),
                axios.get(`${BASE_URL}${API_ENDPOINTS.TOP_MERCHANTS}?limit=10`),
                axios.get(`${BASE_URL}${API_ENDPOINTS.MERCHANT_BREAKDOWN}`)
            ]);

            setMerchants(merchantsRes.data || []);
            setTopMerchants(topRes.data || []);
            setBreakdown(breakdownRes.data || []);
        } catch (error) {
            console.error("Error fetching merchant data:", error);
            toast.error("Failed to load merchant analytics");
        } finally {
            setLoading(false);
        }
    };

    const formatCurrency = (amount) => {
        return new Intl.NumberFormat('en-IN', {
            style: 'currency',
            currency: 'INR',
            maximumFractionDigits: 0
        }).format(amount || 0);
    };

    const getTrendIcon = (trend) => {
        if (trend === "INCREASING") return <TrendingUp className="w-4 h-4 text-red-600" />;
        if (trend === "DECREASING") return <TrendingUp className="w-4 h-4 text-green-600 rotate-180" />;
        return <span className="w-4 h-4 text-gray-600">→</span>;
    };

    const COLORS = ['#8B5CF6', '#EC4899', '#10B981', '#F59E0B', '#3B82F6', '#EF4444', '#8B5CF6', '#14B8A6', '#F97316', '#A855F7'];

    if (loading) {
        return (
            <Dashboard activeMenu="Merchants">
                <div className="flex items-center justify-center h-96">
                    <div className="text-center">
                        <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-purple-600 mx-auto"></div>
                        <p className="mt-4 text-gray-600">Loading merchant analytics...</p>
                    </div>
                </div>
            </Dashboard>
        );
    }

    // Prepare chart data
    const barChartData = topMerchants.map(m => ({
        name: m.merchantName?.length > 15 ? m.merchantName.substring(0, 15) + '...' : m.merchantName,
        amount: m.totalSpent || 0
    }));

    const pieChartData = breakdown.map(b => ({
        name: b.category || 'Uncategorized',
        value: b.totalSpent || 0
    }));

    return (
        <Dashboard activeMenu="Merchants">
            <div className="p-6 space-y-6">
                {/* Header */}
                <div className="flex items-center justify-between">
                    <div>
                        <h1 className="text-3xl font-bold text-gray-900">Merchant Analytics</h1>
                        <p className="text-gray-600 mt-1">Track your spending across different merchants</p>
                    </div>
                    <Store className="w-10 h-10 text-purple-600" />
                </div>

                {/* Summary Cards */}
                <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
                    <div className="bg-gradient-to-br from-purple-600 to-purple-700 rounded-2xl p-6 text-white shadow-lg">
                        <div className="flex items-center justify-between mb-2">
                            <Store className="w-8 h-8" />
                            <ShoppingBag className="w-6 h-6 opacity-50" />
                        </div>
                        <h3 className="text-sm font-medium opacity-90">Total Merchants</h3>
                        <p className="text-3xl font-bold mt-2">{merchants.length}</p>
                    </div>

                    <div className="bg-gradient-to-br from-pink-600 to-pink-700 rounded-2xl p-6 text-white shadow-lg">
                        <div className="flex items-center justify-between mb-2">
                            <IndianRupee className="w-8 h-8" />
                            <TrendingUp className="w-6 h-6 opacity-50" />
                        </div>
                        <h3 className="text-sm font-medium opacity-90">Total Spent</h3>
                        <p className="text-3xl font-bold mt-2">
                            {formatCurrency(merchants.reduce((sum, m) => sum + (m.totalSpent || 0), 0))}
                        </p>
                    </div>

                    <div className="bg-gradient-to-br from-green-600 to-green-700 rounded-2xl p-6 text-white shadow-lg">
                        <div className="flex items-center justify-between mb-2">
                            <TrendingUp className="w-8 h-8" />
                            <Store className="w-6 h-6 opacity-50" />
                        </div>
                        <h3 className="text-sm font-medium opacity-90">Avg per Merchant</h3>
                        <p className="text-3xl font-bold mt-2">
                            {formatCurrency(merchants.length > 0 ? merchants.reduce((sum, m) => sum + (m.totalSpent || 0), 0) / merchants.length : 0)}
                        </p>
                    </div>
                </div>

                {/* Top Merchants Bar Chart */}
                <div className="bg-white rounded-2xl shadow-lg p-6">
                    <div className="flex items-center gap-2 mb-4">
                        <TrendingUp className="w-5 h-5 text-purple-600" />
                        <h2 className="text-xl font-bold text-gray-900">Top 10 Merchants by Spending</h2>
                    </div>

                    {barChartData.length > 0 ? (
                        <ResponsiveContainer width="100%" height={300}>
                            <BarChart data={barChartData}>
                                <CartesianGrid strokeDasharray="3 3" />
                                <XAxis dataKey="name" angle={-45} textAnchor="end" height={100} />
                                <YAxis />
                                <Tooltip formatter={(value) => formatCurrency(value)} />
                                <Bar dataKey="amount" fill="#8B5CF6" radius={[8, 8, 0, 0]} />
                            </BarChart>
                        </ResponsiveContainer>
                    ) : (
                        <div className="text-center py-12 text-gray-500">
                            <Store className="w-12 h-12 mx-auto mb-2 opacity-50" />
                            <p>No merchant data available</p>
                        </div>
                    )}
                </div>

                {/* Category Breakdown Pie Chart */}
                <div className="bg-white rounded-2xl shadow-lg p-6">
                    <div className="flex items-center gap-2 mb-4">
                        <ShoppingBag className="w-5 h-5 text-purple-600" />
                        <h2 className="text-xl font-bold text-gray-900">Spending by Category</h2>
                    </div>

                    {pieChartData.length > 0 ? (
                        <ResponsiveContainer width="100%" height={300}>
                            <PieChart>
                                <Pie
                                    data={pieChartData}
                                    cx="50%"
                                    cy="50%"
                                    labelLine={false}
                                    label={({ name, percent }) => `${name} ${(percent * 100).toFixed(0)}%`}
                                    outerRadius={100}
                                    fill="#8884d8"
                                    dataKey="value"
                                >
                                    {pieChartData.map((entry, index) => (
                                        <Cell key={`cell-${index}`} fill={COLORS[index % COLORS.length]} />
                                    ))}
                                </Pie>
                                <Tooltip formatter={(value) => formatCurrency(value)} />
                                <Legend />
                            </PieChart>
                        </ResponsiveContainer>
                    ) : (
                        <div className="text-center py-12 text-gray-500">
                            <ShoppingBag className="w-12 h-12 mx-auto mb-2 opacity-50" />
                            <p>No category breakdown available</p>
                        </div>
                    )}
                </div>

                {/* All Merchants List */}
                <div className="bg-white rounded-2xl shadow-lg p-6">
                    <div className="flex items-center gap-2 mb-4">
                        <Store className="w-5 h-5 text-purple-600" />
                        <h2 className="text-xl font-bold text-gray-900">All Merchants</h2>
                    </div>

                    <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
                        {merchants.map((merchant, index) => (
                            <div
                                key={index}
                                className="bg-gray-50 rounded-xl p-4 border border-gray-200 hover:shadow-md transition-all"
                            >
                                <div className="flex items-start justify-between mb-2">
                                    <div className="flex-1">
                                        <h3 className="font-bold text-gray-900 mb-1">{merchant.merchantName}</h3>
                                        {merchant.location && (
                                            <div className="flex items-center gap-1 text-xs text-gray-600">
                                                <MapPin className="w-3 h-3" />
                                                {merchant.location}
                                            </div>
                                        )}
                                    </div>
                                    {getTrendIcon(merchant.spendingTrend)}
                                </div>

                                <div className="space-y-1 text-sm">
                                    <div className="flex justify-between">
                                        <span className="text-gray-600">Total Spent:</span>
                                        <span className="font-semibold text-purple-700">
                                            {formatCurrency(merchant.totalSpent)}
                                        </span>
                                    </div>
                                    <div className="flex justify-between">
                                        <span className="text-gray-600">Transactions:</span>
                                        <span className="font-semibold">{merchant.totalTransactions}</span>
                                    </div>
                                    <div className="flex justify-between">
                                        <span className="text-gray-600">Avg Amount:</span>
                                        <span className="font-semibold">{formatCurrency(merchant.averageAmount)}</span>
                                    </div>
                                    {merchant.defaultCategory && (
                                        <div className="mt-2 pt-2 border-t border-gray-200">
                                            <span className="text-xs bg-purple-100 text-purple-700 px-2 py-1 rounded-full">
                                                {merchant.defaultCategory}
                                            </span>
                                        </div>
                                    )}
                                    {merchant.daysSinceLastTransaction !== null && (
                                        <div className="text-xs text-gray-500 mt-1">
                                            Last transaction: {merchant.daysSinceLastTransaction} days ago
                                        </div>
                                    )}
                                </div>
                            </div>
                        ))}
                    </div>

                    {merchants.length === 0 && (
                        <div className="text-center py-12 text-gray-500">
                            <Store className="w-12 h-12 mx-auto mb-2 opacity-50" />
                            <p>No merchants found. Start adding expenses with merchant names!</p>
                        </div>
                    )}
                </div>
            </div>
        </Dashboard>
    );
};

export default MerchantAnalytics;
