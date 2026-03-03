import { useEffect, useState } from "react";
import EmojiPickerPopup from "./EmojiPickerPopup.jsx";
import Input from "./Input.jsx";
import { LoaderCircle } from "lucide-react";

const AddIncomeForm = ({ onAddIncome, categories }) => {
    const [income, setIncome] = useState({
        name: '',
        amount: '',
        date: '',
        icon: '',
        categoryId: '',
        // Stage 2: New fields
        source: '',
        sourceType: 'PRIMARY',
        isRecurring: false,
        frequency: 'MONTHLY',
        nextExpectedDate: '',
        notes: ''
    });
    const [loading, setLoading] = useState(false);

    // Source type options
    const sourceTypes = [
        { value: 'PRIMARY', label: 'Primary Income' },
        { value: 'SECONDARY', label: 'Secondary Income' },
        { value: 'OCCASIONAL', label: 'Occasional Income' }
    ];

    // Frequency options
    const frequencies = [
        { value: 'DAILY', label: 'Daily' },
        { value: 'WEEKLY', label: 'Weekly' },
        { value: 'MONTHLY', label: 'Monthly' },
        { value: 'OCCASIONAL', label: 'Occasional' }
    ];

    const categoryOptions = categories && Array.isArray(categories) ? categories.map(category => ({
        value: category.id,
        label: category.name
    })) : [];

    useEffect(() => {
        console.log('AddIncomeForm - Categories received:', categories);
        console.log('AddIncomeForm - Category Options:', categoryOptions);
    }, [categories, categoryOptions]);

    const handleChange = (key, value) => {
        setIncome({ ...income, [key]: value });
    };

    const handleAddIncome = async () => {
        setLoading(true);
        try {
            await onAddIncome(income);
        } finally {
            setLoading(false);
        }
    };

    useEffect(() => {
        if (categories && Array.isArray(categories) && categories.length > 0 && !income.categoryId) {
            setIncome((prev) => ({ ...prev, categoryId: categories[0].id }));
        }
    }, [categories, income.categoryId]);

    return (
        <div className="space-y-4">
            <EmojiPickerPopup
                icon={income.icon}
                onSelect={(selectedIcon) => handleChange('icon', selectedIcon)}
            />

            <Input
                value={income.name}
                onChange={({ target }) => handleChange('name', target.value)}
                label="Income Source"
                placeholder="e.g., Salary, Freelance, Bonus"
                type="text"
            />

            <Input
                label="Category"
                value={income.categoryId}
                onChange={({ target }) => handleChange('categoryId', target.value)}
                isSelect={true}
                options={categoryOptions}
            />

            <div className="grid grid-cols-2 gap-4">
                <Input
                    value={income.amount}
                    onChange={({ target }) => {
                        const val = target.value;
                        if (val === '' || (Number(val) >= 0 && Number(val) <= 1000000)) {
                            handleChange('amount', val);
                        }
                    }}
                    label="Amount"
                    placeholder="e.g., 50000.00"
                    type="number"
                    min="0"
                    max="1000000"
                />

                <Input
                    value={income.date}
                    onChange={({ target }) => handleChange('date', target.value)}
                    label="Date"
                    type="date"
                />
            </div>

            {/* Stage 2: New Fields */}
            <div className="grid grid-cols-2 gap-4">
                <Input
                    value={income.source}
                    onChange={({ target }) => handleChange('source', target.value)}
                    label="Source Details"
                    placeholder="e.g., TCS, Upwork, Client Name"
                    type="text"
                />

                <Input
                    label="Source Type"
                    value={income.sourceType}
                    onChange={({ target }) => handleChange('sourceType', target.value)}
                    isSelect={true}
                    options={sourceTypes}
                />
            </div>

            {/* Recurring Income */}
            <div className="flex items-center gap-4">
                <label className="flex items-center gap-2 cursor-pointer">
                    <input
                        type="checkbox"
                        checked={income.isRecurring}
                        onChange={({ target }) => handleChange('isRecurring', target.checked)}
                        className="w-4 h-4 text-purple-600 rounded focus:ring-purple-500"
                    />
                    <span className="text-sm font-medium text-gray-700">
                        Recurring Income
                    </span>
                </label>
            </div>

            {income.isRecurring && (
                <div className="grid grid-cols-2 gap-4 bg-gray-50 p-4 rounded-lg">
                    <Input
                        label="Frequency"
                        value={income.frequency}
                        onChange={({ target }) => handleChange('frequency', target.value)}
                        isSelect={true}
                        options={frequencies}
                    />

                    <Input
                        value={income.nextExpectedDate}
                        onChange={({ target }) => handleChange('nextExpectedDate', target.value)}
                        label="Next Expected Date"
                        type="date"
                    />
                </div>
            )}

            <div>
                <label className="block text-sm font-medium text-gray-700 mb-2">
                    Notes (Optional)
                </label>
                <textarea
                    value={income.notes}
                    onChange={({ target }) => handleChange('notes', target.value)}
                    placeholder="Add any additional notes..."
                    className="w-full px-4 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-purple-500 focus:border-transparent resize-none"
                    rows="3"
                />
            </div>

            <div className="flex justify-end mt-6">
                <button
                    onClick={handleAddIncome}
                    disabled={loading}
                    className="add-btn add-btn-fill">
                    {loading ? (
                        <>
                            <LoaderCircle className="w-4 h-4 animate-spin" />
                            Adding...
                        </>
                    ) : (
                        <>
                            Add Income
                        </>
                    )}
                </button>
            </div>
        </div>
    );
};

export default AddIncomeForm;