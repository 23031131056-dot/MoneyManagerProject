import logo from "./logo.png";
import login_bg from "./login-bg.png";
import landing from "./landing.png";
import { Coins, FunnelPlus, LayoutDashboard, List, Wallet, MessageCircleDashed, Calendar, PiggyBank, Store, BarChart3 } from "lucide-react";

export const assets = {
    logo,
    login_bg,
    landing,
}

export const SIDE_BAR_DATA = [
    {
        id: "01",
        label: "Dashboard",
        icon: LayoutDashboard,
        path: "/dashboard",
    },
    {
        id: "02",
        label: "Category",
        icon: List,
        path: "/category",
    },
    {
        id: "03",
        label: "Income",
        icon: Wallet,
        path: "/income",
    },
    {
        id: "04",
        label: "Expense",
        icon: Coins,
        path: "/expense",
    },
    {
        id: "05",
        label: "Filters",
        icon: FunnelPlus,
        path: "/filter",
    },
    {
        id: "06",
        label: "Seasonal Analysis",
        icon: Calendar,
        path: "/seasonal-analysis",
    },
    {
        id: "07",
        label: "Budget Planner",
        icon: PiggyBank,
        path: "/budget-planner",
    },
    {
        id: "08",
        label: "Merchants",
        icon: Store,
        path: "/merchants",
    },
    {
        id: "09",
        label: "Category Analytics",
        icon: BarChart3,
        path: "/category-analytics",
    },
    {
        id: "10",
        label: "Recommendations",
        icon: MessageCircleDashed,
        path: "/recommendations",
    },
];