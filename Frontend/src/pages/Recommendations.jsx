import { useRef, useEffect, useContext } from "react";
import axios from "axios";
import { API_ENDPOINTS, BASE_URL } from "../util/apiEndpoints";
import Dashboard from "../components/Dashboard";
import { useUser } from "../hooks/useUser";
import ChatMessage from "../components/ChatMessage";
import ChatInputArea from "../components/ChatInputArea";
import { AppContext } from "../context/AppContext";

const getRecentMonths = () => {
  const months = [];
  const date = new Date();
  for (let i = 0; i < 6; i++) {
    const d = new Date(date.getFullYear(), date.getMonth() - i, 1);
    months.push(d.toLocaleString('default', { month: 'long', year: 'numeric' }));
  }
  return months;
};

const Recommendations = () => {
  useUser();

  const { globalChatHistory, setGlobalChatHistory } = useContext(AppContext);
  
  const recentMonths = getRecentMonths();
  const messagesEndRef = useRef(null);
  
  const today = new Date().toLocaleDateString(undefined, { 
    weekday: 'long', year: 'numeric', month: 'long', day: 'numeric' 
  });

  useEffect(() => {
    if (globalChatHistory.length === 0) {
      setGlobalChatHistory([
        {
          role: "model",
          text: `Hello! I'm Bactbot 🤖\nToday is ${today}.`
        },
        {
          role: "model",
          text: "I'm here to help you manage your money better! I can provide personalized spending advice, analyze your trends, and help you stay on track with your financial goals."
        }
      ]);
    }
  }, [globalChatHistory.length, setGlobalChatHistory, today]);

  useEffect(() => {
    messagesEndRef.current?.scrollIntoView({ behavior: "smooth" });
  }, [globalChatHistory]);

  const generateBotResponse = async (history) => {
    const updateLastMessage = (text, isError = false) => {
      setGlobalChatHistory(prev => 
        prev.map((msg, index) => 
          index === prev.length - 1 ? { ...msg, text, isError } : msg
        )
      );
    };

    try {
      const userText = history[history.length - 1].text;

      const res = await axios.post(
        `${BASE_URL}/ai/chat`,
        { 
          question: userText
        }
      );
      
      const botReply = res.data.response || res.data.text || res.data.answer || "";
      updateLastMessage(botReply);
    } catch (err) {
      console.error("Bot Error:", err);
      updateLastMessage("Sorry, I'm having trouble connecting to my brain right now.", true);
    }
  };

  return (
    <Dashboard activeMenu="Recommendations">
      <div className="flex gap-6 p-6 h-[calc(100vh-100px)] bg-gray-50/30">
        
        {/* LEFT SIDE: Chat Interface */}
        <div className="w-[60%] bg-white rounded-3xl shadow-xl flex flex-col overflow-hidden border border-purple-100">
          <div className="px-8 py-5 bg-purple-600 text-white flex justify-between items-center shadow-md">
            <div className="flex items-center gap-3">
              <div className="w-2 h-2 bg-green-400 rounded-full animate-pulse"></div>
              <h2 className="text-xl font-bold tracking-tight">Bactbot AI</h2>
            </div>
          </div>

          <div className="flex-1 p-8 overflow-y-auto scroll-smooth">
            {globalChatHistory.map((chat, index) => (
              <ChatMessage key={index} chat={chat} />
            ))}
            <div ref={messagesEndRef} />
          </div>

          {/* FIXED LINE BELOW */}
          <ChatInputArea 
            chatHistory={globalChatHistory} 
            setChatHistory={setGlobalChatHistory} 
            generateBotResponse={generateBotResponse} 
          />
        </div>

        {/* RIGHT SIDE: Sidebar */}
        <div className="w-[40%] bg-white rounded-3xl shadow-lg border border-purple-100 p-6 flex flex-col">
          <div className="mb-6">
            <h3 className="text-lg font-bold text-gray-800">Financial Records</h3>
            <p className="text-xs text-gray-500">View logs from your previous months</p>
          </div>

          <div className="flex flex-col gap-3 overflow-y-auto pr-2 custom-scrollbar">
            {recentMonths.map((month, idx) => (
              <button 
                key={month} 
                className={`w-full text-left p-4 rounded-xl border transition-all flex justify-between items-center group ${
                  idx === 0 
                    ? 'border-purple-300 bg-purple-50' 
                    : 'border-gray-100 hover:border-purple-200 hover:bg-gray-50'
                }`}
              >
                <span className={`font-semibold ${idx === 0 ? 'text-purple-700' : 'text-gray-700'}`}>
                  {month}
                </span>
                {idx === 0 && (
                  <span className="text-[10px] font-bold bg-purple-600 text-white px-2 py-0.5 rounded-full uppercase">
                    Current
                  </span>
                )}
              </button>
            ))}
          </div>
        </div>
      </div>
    </Dashboard>
  );
};

export default Recommendations;