import React, { useState, useRef, useEffect } from 'react';
import { Send, Bot, User, MessageSquare } from 'lucide-react';
import { chatWithAI } from '../services/aiService';
import toast from 'react-hot-toast';

const AIAssistantPage = () => {
    const [messages, setMessages] = useState([
        { id: 1, sender: 'ai', text: 'Hello! I am your AI financial assistant. How can I help you manage your money today?' }
    ]);
    const [inputText, setInputText] = useState('');
    const [isLoading, setIsLoading] = useState(false);
    const messagesEndRef = useRef(null);

    // Auto-scroll to bottom
    const scrollToBottom = () => {
        messagesEndRef.current?.scrollIntoView({ behavior: "smooth" });
    };

    useEffect(() => {
        scrollToBottom();
    }, [messages, isLoading]);

    const handleSendMessage = async (e) => {
        e.preventDefault();
        if (!inputText.trim()) return;

        const userMessage = {
            id: Date.now(),
            sender: 'user',
            text: inputText
        };

        setMessages(prev => [...prev, userMessage]);
        setInputText('');
        setIsLoading(true);

        try {
            // Replace with actual profile ID from auth context if available
            const profileId = "user123";
            const response = await chatWithAI(profileId, userMessage.text);

            const aiMessage = {
                id: Date.now() + 1,
                sender: 'ai',
                text: response.reply || "I'm sorry, I couldn't process that request."
            };
            setMessages(prev => [...prev, aiMessage]);
        } catch (error) {
            toast.error("Failed to get response from AI");
            console.error(error);
            const errorMessage = {
                id: Date.now() + 1,
                sender: 'ai',
                text: "Sorry, I'm having trouble connecting to the server. Please try again later."
            };
            setMessages(prev => [...prev, errorMessage]);
        } finally {
            setIsLoading(false);
        }
    };

    return (
        <div className="flex h-screen bg-gray-50 text-gray-900 font-sans overflow-hidden">
            {/* Sidebar - Hidden on mobile, visible on medium screens and up */}
            <div className="hidden md:flex w-80 bg-white border-r border-gray-200 flex-col">
                <div className="p-6 border-b border-gray-200 flex items-center gap-3">
                    <div className="w-10 h-10 rounded-full bg-blue-600 flex items-center justify-center">
                        <Bot className="w-6 h-6 text-white" />
                    </div>
                    <h1 className="font-bold text-xl text-gray-800">AI Assistant</h1>
                </div>

                <div className="flex-1 overflow-y-auto p-4">
                    <div className="text-xs font-semibold text-gray-400 mb-3 uppercase tracking-wider">Today</div>
                    <div className="p-3 bg-blue-50 text-blue-700 rounded-lg flex items-center gap-3 mb-2 cursor-pointer border border-blue-100">
                        <MessageSquare className="w-4 h-4" />
                        <span className="text-sm font-medium truncate">Financial Analysis</span>
                    </div>
                </div>
            </div>

            {/* Main Chat Area */}
            <div className="flex-1 flex flex-col h-full relative relative">
                {/* Mobile Header */}
                <div className="md:hidden p-4 bg-white border-b border-gray-200 flex items-center gap-3 shadow-sm z-10">
                    <div className="w-8 h-8 rounded-full bg-blue-600 flex items-center justify-center">
                        <Bot className="w-5 h-5 text-white" />
                    </div>
                    <h1 className="font-bold text-lg text-gray-800">AI Assistant</h1>
                </div>

                {/* Messages Container */}
                <div className="flex-1 overflow-y-auto p-4 md:p-8 bg-gray-50 scroll-smooth">
                    <div className="max-w-3xl mx-auto space-y-6">
                        {messages.map((msg) => (
                            <div
                                key={msg.id}
                                className={`flex gap-4 ${msg.sender === 'user' ? 'justify-end' : 'justify-start'}`}
                            >
                                {msg.sender === 'ai' && (
                                    <div className="w-8 h-8 md:w-10 md:h-10 rounded-full bg-blue-600 flex items-center justify-center flex-shrink-0 shadow-md">
                                        <Bot className="w-5 h-5 md:w-6 md:h-6 text-white" />
                                    </div>
                                )}

                                <div
                                    className={`max-w-[75%] md:max-w-[70%] p-3 md:p-4 rounded-2xl shadow-sm leading-relaxed ${msg.sender === 'user'
                                            ? 'bg-blue-600 text-white rounded-tr-none'
                                            : 'bg-white text-gray-800 border border-gray-100 rounded-tl-none'
                                        }`}
                                >
                                    <p className="text-sm md:text-base whitespace-pre-wrap">{msg.text}</p>
                                </div>

                                {msg.sender === 'user' && (
                                    <div className="w-8 h-8 md:w-10 md:h-10 rounded-full bg-gray-200 flex items-center justify-center flex-shrink-0 shadow-md">
                                        <User className="w-5 h-5 md:w-6 md:h-6 text-gray-600" />
                                    </div>
                                )}
                            </div>
                        ))}

                        {isLoading && (
                            <div className="flex gap-4 justify-start">
                                <div className="w-8 h-8 md:w-10 md:h-10 rounded-full bg-blue-600 flex items-center justify-center flex-shrink-0 shadow-md">
                                    <Bot className="w-5 h-5 md:w-6 md:h-6 text-white" />
                                </div>
                                <div className="bg-white p-4 rounded-2xl rounded-tl-none border border-gray-100 shadow-sm flex items-center gap-1">
                                    <div className="w-2 h-2 bg-blue-400 rounded-full animate-bounce" style={{ animationDelay: '0ms' }}></div>
                                    <div className="w-2 h-2 bg-blue-400 rounded-full animate-bounce" style={{ animationDelay: '150ms' }}></div>
                                    <div className="w-2 h-2 bg-blue-400 rounded-full animate-bounce" style={{ animationDelay: '300ms' }}></div>
                                </div>
                            </div>
                        )}
                        <div ref={messagesEndRef} />
                    </div>
                </div>

                {/* Input Area */}
                <div className="p-4 bg-white border-t border-gray-200">
                    <div className="max-w-3xl mx-auto">
                        <form onSubmit={handleSendMessage} className="relative flex items-center gap-2">
                            <input
                                type="text"
                                value={inputText}
                                onChange={(e) => setInputText(e.target.value)}
                                placeholder="Ask about your finances..."
                                className="w-full pl-5 pr-14 py-3 md:py-4 rounded-full border border-gray-300 focus:outline-none focus:border-blue-500 focus:ring-2 focus:ring-blue-100 transition-all bg-gray-50 text-gray-900 placeholder-gray-400 shadow-sm"
                                disabled={isLoading}
                            />
                            <button
                                type="submit"
                                disabled={!inputText.trim() || isLoading}
                                className="absolute right-2 p-2 bg-blue-600 hover:bg-blue-700 disabled:opacity-50 disabled:hover:bg-blue-600 rounded-full transition-colors duration-200 shadow-sm"
                            >
                                <Send className="w-5 h-5 text-white" />
                            </button>
                        </form>
                        <div className="text-center mt-2">
                            <p className="text-xs text-gray-400">AI can make mistakes. Consider checking important information.</p>
                        </div>
                    </div>
                </div>
            </div>
        </div>
    );
};

export default AIAssistantPage;
