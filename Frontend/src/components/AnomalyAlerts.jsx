import { useState, useEffect } from "react";
import axios from "axios";
import { API_ENDPOINTS, BASE_URL } from "../util/apiEndpoints";
import { AlertTriangle, TrendingUp, AlertCircle, CheckCircle, X } from "lucide-react";
import toast from "react-hot-toast";

const AnomalyAlerts = ({ onClose }) => {
    const [anomalies, setAnomalies] = useState([]);
    const [loading, setLoading] = useState(true);

    useEffect(() => {
        fetchAnomalies();
    }, []);

    const fetchAnomalies = async () => {
        setLoading(true);
        try {
            const response = await axios.get(`${BASE_URL}${API_ENDPOINTS.RECENT_ANOMALIES}`);
            setAnomalies(response.data || []);
        } catch (error) {
            console.error("Error fetching anomalies:", error);
            toast.error("Failed to load anomaly alerts");
        } finally {
            setLoading(false);
        }
    };

    const getSeverityColor = (severity) => {
        const colors = {
            HIGH: "bg-red-100 border-red-300 text-red-800",
            MEDIUM: "bg-yellow-100 border-yellow-300 text-yellow-800",
            LOW: "bg-blue-100 border-blue-300 text-blue-800"
        };
        return colors[severity] || colors.MEDIUM;
    };

    const getSeverityIcon = (severity) => {
        if (severity === "HIGH") return <AlertTriangle className="w-5 h-5 text-red-600" />;
        if (severity === "MEDIUM") return <AlertCircle className="w-5 h-5 text-yellow-600" />;
        return <TrendingUp className="w-5 h-5 text-blue-600" />;
    };

    const formatCurrency = (amount) => {
        return new Intl.NumberFormat('en-IN', {
            style: 'currency',
            currency: 'INR',
            maximumFractionDigits: 0
        }).format(amount || 0);
    };

    const getAnomalyTypeLabel = (type) => {
        const labels = {
            SPENDING_SPIKE: "Spending Spike",
            UNUSUAL_CATEGORY: "Unusual Category",
            UNUSUAL_MERCHANT: "Unusual Merchant",
            UNUSUAL_AMOUNT: "Unusual Amount",
            FREQUENCY_ANOMALY: "Frequency Anomaly"
        };
        return labels[type] || type;
    };

    if (loading) {
        return (
            <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50">
                <div className="bg-white rounded-2xl p-8 max-w-md">
                    <div className="text-center">
                        <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-purple-600 mx-auto"></div>
                        <p className="mt-4 text-gray-600">Loading anomalies...</p>
                    </div>
                </div>
            </div>
        );
    }

    return (
        <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50 p-4">
            <div className="bg-white rounded-2xl shadow-2xl max-w-2xl w-full max-h-[90vh] overflow-hidden">
                {/* Header */}
                <div className="bg-gradient-to-r from-red-600 to-orange-600 p-6 text-white">
                    <div className="flex items-center justify-between">
                        <div className="flex items-center gap-3">
                            <AlertTriangle className="w-8 h-8" />
                            <div>
                                <h2 className="text-2xl font-bold">Anomaly Alerts</h2>
                                <p className="text-sm text-white/80">Unusual spending patterns detected</p>
                            </div>
                        </div>
                        <button
                            onClick={onClose}
                            className="text-white hover:bg-white/20 rounded-full p-2 transition-all"
                        >
                            <X className="w-6 h-6" />
                        </button>
                    </div>
                </div>

                {/* Content */}
                <div className="p-6 overflow-y-auto max-h-[calc(90vh-120px)]">
                    {anomalies.length > 0 ? (
                        <div className="space-y-4">
                            {anomalies.map((anomaly, index) => (
                                <div
                                    key={index}
                                    className={`p-4 rounded-xl border-2 ${getSeverityColor(anomaly.severity)}`}
                                >
                                    <div className="flex items-start gap-3">
                                        {getSeverityIcon(anomaly.severity)}
                                        <div className="flex-1">
                                            <div className="flex items-center justify-between mb-2">
                                                <h3 className="font-bold text-lg">
                                                    {getAnomalyTypeLabel(anomaly.anomalyType)}
                                                </h3>
                                                <span className="text-xs px-2 py-1 rounded-full bg-white/50 font-semibold">
                                                    {anomaly.severity}
                                                </span>
                                            </div>

                                            <p className="text-sm mb-3">{anomaly.message}</p>

                                            <div className="grid grid-cols-2 gap-3 text-sm">
                                                {anomaly.expectedAmount && (
                                                    <div>
                                                        <span className="text-gray-600">Expected:</span>
                                                        <span className="font-semibold ml-2">
                                                            {formatCurrency(anomaly.expectedAmount)}
                                                        </span>
                                                    </div>
                                                )}
                                                {anomaly.actualAmount && (
                                                    <div>
                                                        <span className="text-gray-600">Actual:</span>
                                                        <span className="font-semibold ml-2">
                                                            {formatCurrency(anomaly.actualAmount)}
                                                        </span>
                                                    </div>
                                                )}
                                                {anomaly.variance && (
                                                    <div>
                                                        <span className="text-gray-600">Variance:</span>
                                                        <span className="font-semibold ml-2">
                                                            {formatCurrency(anomaly.variance)}
                                                        </span>
                                                    </div>
                                                )}
                                                {anomaly.standardDeviations && (
                                                    <div>
                                                        <span className="text-gray-600">Std Dev:</span>
                                                        <span className="font-semibold ml-2">
                                                            {anomaly.standardDeviations.toFixed(2)}σ
                                                        </span>
                                                    </div>
                                                )}
                                            </div>

                                            {anomaly.category && (
                                                <div className="mt-2 text-xs text-gray-600">
                                                    Category: <span className="font-semibold">{anomaly.category}</span>
                                                </div>
                                            )}

                                            {anomaly.createdAt && (
                                                <div className="mt-2 text-xs text-gray-500">
                                                    {new Date(anomaly.createdAt).toLocaleString('en-IN')}
                                                </div>
                                            )}
                                        </div>
                                    </div>
                                </div>
                            ))}
                        </div>
                    ) : (
                        <div className="text-center py-12">
                            <CheckCircle className="w-16 h-16 text-green-500 mx-auto mb-4" />
                            <h3 className="text-xl font-bold text-gray-900 mb-2">All Clear!</h3>
                            <p className="text-gray-600">No anomalies detected in your recent spending.</p>
                        </div>
                    )}
                </div>

                {/* Footer */}
                <div className="bg-gray-50 p-4 border-t">
                    <div className="flex items-center justify-between text-sm text-gray-600">
                        <span>Total Anomalies: {anomalies.length}</span>
                        <button
                            onClick={onClose}
                            className="px-4 py-2 bg-purple-600 text-white rounded-lg hover:bg-purple-700 font-medium"
                        >
                            Close
                        </button>
                    </div>
                </div>
            </div>
        </div>
    );
};

export default AnomalyAlerts;
