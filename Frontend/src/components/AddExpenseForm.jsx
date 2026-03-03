import { useState, useEffect } from "react";
import axios from "axios";
import { API_ENDPOINTS, BASE_URL } from "../util/apiEndpoints";
import EmojiPickerPopup from "./EmojiPickerPopup.jsx";
import Input from "./Input.jsx";
import toast from "react-hot-toast";
import { Sparkles, X } from "lucide-react";

const AddExpenseForm = ({ onAddExpense, categories }) => {
    const [expense, setExpense] = useState({
        name: "",
        categoryId: "",
        amount: "",
        date: "",
        icon: "",
        // Stage 2: New fields
        expenseType: "DAILY_VARIABLE",
        paymentMethod: "CASH",
        merchant: "",
        location: "",
        tags: "",
        isRecurring: false,
        frequency: "OCCASIONAL",
        nextDueDate: "",
        notes: "",
    });

    const [categorySuggestions, setCategorySuggestions] = useState([]);
    const [loadingSuggestions, setLoadingSuggestions] = useState(false);
    const [showSuggestions, setShowSuggestions] = useState(false);

    // Expense type options
    const expenseTypes = [
        { value: "FIXED_MONTHLY", label: "Fixed Monthly" },
        { value: "DAILY_VARIABLE", label: "Daily Variable" },
        { value: "DISCRETIONARY", label: "Discretionary" },
        { value: "EMERGENCY", label: "Emergency" },
    ];

    // Payment method options
    const paymentMethods = [
        { value: "CASH", label: "💵 Cash" },
        { value: "UPI", label: "📱 UPI" },
        { value: "CREDIT_CARD", label: "💳 Credit Card" },
        { value: "DEBIT_CARD", label: "💳 Debit Card" },
        { value: "NET_BANKING", label: "🏦 Net Banking" },
    ];

    // Frequency options
    const frequencies = [
        { value: "DAILY", label: "Daily" },
        { value: "WEEKLY", label: "Weekly" },
        { value: "MONTHLY", label: "Monthly" },
        { value: "OCCASIONAL", label: "Occasional" },
    ];

    // Set default category
    useEffect(() => {
        if (categories && categories.length > 0 && !expense.categoryId) {
            setExpense((prev) => ({ ...prev, categoryId: categories[0].id }));
        }
    }, [categories, expense.categoryId]);

    const handleChange = (key, value) => {
        setExpense({ ...expense, [key]: value });

        // Auto-suggest when description or merchant changes
        if (key === "name" || key === "merchant") {
            if (value.length > 2) {
                debouncedGetSuggestions(expense.name, expense.merchant);
            }
        }
    };

    // Debounced suggestion fetching
    let suggestionTimeout;
    const debouncedGetSuggestions = (description, merchant) => {
        clearTimeout(suggestionTimeout);
        suggestionTimeout = setTimeout(() => {
            getSuggestions(description, merchant);
        }, 500);
    };

    // Get category suggestions from backend
    const getSuggestions = async (description, merchant) => {
        if (!description && !merchant) return;

        setLoadingSuggestions(true);
        try {
            const response = await axios.post(
                `${BASE_URL}${API_ENDPOINTS.CATEGORIZATION_SUGGEST}`,
                {
                    description: description || "",
                    merchant: merchant || "",
                }
            );

            if (response.data && response.data.length > 0) {
                setCategorySuggestions(response.data);
                setShowSuggestions(true);
            }
        } catch (error) {
            console.error("Error fetching suggestions:", error);
        } finally {
            setLoadingSuggestions(false);
        }
    };

    // Apply suggested category
    const applySuggestion = (suggestion) => {
        setExpense({ ...expense, categoryId: suggestion.categoryId });
        setShowSuggestions(false);
        toast.success(`Category set to: ${suggestion.categoryName}`);
    };

    // Map categories to dropdown format
    const categoryOptions = categories && Array.isArray(categories) ? categories.map((cat) => ({
        value: cat.id,
        label: cat.name,
    })) : [];

    // Debug logging
    useEffect(() => {
        console.log('AddExpenseForm - Categories received:', categories);
        console.log('AddExpenseForm - Category Options:', categoryOptions);
    }, [categories, categoryOptions]);

    return (
        <div className="space-y-4">
            <EmojiPickerPopup
                icon={expense.icon}
                onSelect={(selectedIcon) => handleChange("icon", selectedIcon)}
            />

            <Input
                value={expense.name}
                onChange={({ target }) => handleChange("name", target.value)}
                label="Expense Description"
                placeholder="e.g., Groceries from DMart, Lunch at Swiggy"
                type="text"
            />

            {/* Auto-Categorization Suggestions */}
            {showSuggestions && categorySuggestions.length > 0 && (
                <div className="bg-purple-50 border border-purple-200 rounded-lg p-4">
                    <div className="flex justify-between items-center mb-3">
                        <div className="flex items-center gap-2">
                            <Sparkles className="w-4 h-4 text-purple-600" />
                            <span className="text-sm font-semibold text-purple-900">
                                Suggested Categories
                            </span>
                        </div>
                        <button
                            onClick={() => setShowSuggestions(false)}
                            className="text-gray-400 hover:text-gray-600"
                        >
                            <X className="w-4 h-4" />
                        </button>
                    </div>

                    <div className="space-y-2">
                        {categorySuggestions.slice(0, 3).map((suggestion, index) => (
                            <div
                                key={index}
                                className="flex items-center justify-between bg-white p-3 rounded-lg border border-purple-100 hover:border-purple-300 transition-all cursor-pointer"
                                onClick={() => applySuggestion(suggestion)}
                            >
                                <div className="flex-1">
                                    <div className="flex items-center gap-2">
                                        <span className="font-medium text-gray-800">
                                            {suggestion.categoryName}
                                        </span>
                                        <span className="text-xs bg-purple-100 text-purple-700 px-2 py-0.5 rounded-full">
                                            {(suggestion.confidence * 100).toFixed(0)}% match
                                        </span>
                                    </div>
                                    <p className="text-xs text-gray-500 mt-1">
                                        {suggestion.reason}
                                    </p>
                                </div>
                                <button className="text-xs bg-purple-600 text-white px-3 py-1 rounded-md hover:bg-purple-700">
                                    Apply
                                </button>
                            </div>
                        ))}
                    </div>
                </div>
            )}

            <Input
                label="Category"
                value={expense.categoryId}
                onChange={({ target }) => handleChange("categoryId", target.value)}
                isSelect={true}
                options={categoryOptions}
            />

            <div className="grid grid-cols-2 gap-4">
                <Input
                    value={expense.amount}
                    onChange={({ target }) => {
                        const val = target.value;
                        if (val === '' || (Number(val) >= 0 && Number(val) <= 1000000)) {
                            handleChange('amount', val);
                        }
                    }}
                    label="Amount"
                    placeholder="e.g., 150.00"
                    type="number"
                />

                <Input
                    value={expense.date}
                    onChange={({ target }) => handleChange("date", target.value)}
                    label="Date"
                    type="date"
                />
            </div>

            {/* Stage 2: New Fields */}
            <div className="grid grid-cols-2 gap-4">
                <Input
                    label="Expense Type"
                    value={expense.expenseType}
                    onChange={({ target }) => handleChange("expenseType", target.value)}
                    isSelect={true}
                    options={expenseTypes}
                />

                <Input
                    label="Payment Method"
                    value={expense.paymentMethod}
                    onChange={({ target }) => handleChange("paymentMethod", target.value)}
                    isSelect={true}
                    options={paymentMethods}
                />
            </div>

            <div className="grid grid-cols-2 gap-4">
                <Input
                    value={expense.merchant}
                    onChange={({ target }) => handleChange("merchant", target.value)}
                    label="Merchant"
                    placeholder="e.g., DMart, Swiggy, Amazon"
                    type="text"
                />

                <Input
                    value={expense.location}
                    onChange={({ target }) => handleChange("location", target.value)}
                    label="Location"
                    placeholder="e.g., Mumbai, Andheri"
                    type="text"
                />
            </div>

            <Input
                value={expense.tags}
                onChange={({ target }) => handleChange("tags", target.value)}
                label="Tags (comma-separated)"
                placeholder="e.g., groceries, monthly, essential"
                type="text"
            />

            {/* Recurring Transaction */}
            <div className="flex items-center gap-4">
                <label className="flex items-center gap-2 cursor-pointer">
                    <input
                        type="checkbox"
                        checked={expense.isRecurring}
                        onChange={({ target }) =>
                            handleChange("isRecurring", target.checked)
                        }
                        className="w-4 h-4 text-purple-600 rounded focus:ring-purple-500"
                    />
                    <span className="text-sm font-medium text-gray-700">
                        Recurring Expense
                    </span>
                </label>
            </div>

            {expense.isRecurring && (
                <div className="grid grid-cols-2 gap-4 bg-gray-50 p-4 rounded-lg">
                    <Input
                        label="Frequency"
                        value={expense.frequency}
                        onChange={({ target }) => handleChange("frequency", target.value)}
                        isSelect={true}
                        options={frequencies}
                    />

                    <Input
                        value={expense.nextDueDate}
                        onChange={({ target }) => handleChange("nextDueDate", target.value)}
                        label="Next Due Date"
                        type="date"
                    />
                </div>
            )}

            <div>
                <label className="block text-sm font-medium text-gray-700 mb-2">
                    Notes (Optional)
                </label>
                <textarea
                    value={expense.notes}
                    onChange={({ target }) => handleChange("notes", target.value)}
                    placeholder="Add any additional notes..."
                    className="w-full px-4 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-purple-500 focus:border-transparent resize-none"
                    rows="3"
                />
            </div>

            <div className="flex justify-end mt-6">
                <button
                    type="button"
                    className="add-btn add-btn-fill"
                    onClick={() => onAddExpense(expense)}
                >
                    Add Expense
                </button>
            </div>
        </div>
    );
};

export default AddExpenseForm;