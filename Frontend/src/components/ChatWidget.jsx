import React, { useState, useRef, useEffect, useContext } from 'react';
import { Send, MessageSquare, X, Minus, Maximize2, RotateCcw, Bot, User, ChevronDown, Settings } from 'lucide-react';
import { chatWithAI } from '../services/aiService';
import { AppContext } from '../context/AppContext';
import ChatbotIcon from './ChatbotIcon';
import toast from 'react-hot-toast';

const ChatWidget = () => {
    const [isOpen, setIsOpen] = useState(false);
    const [messages, setMessages] = useState([]);
    const [inputText, setInputText] = useState('');
    const [isLoading, setIsLoading] = useState(false);
    const messagesEndRef = useRef(null);
    const { user } = useContext(AppContext);

    // Initial welcome message
    useEffect(() => {
        if (messages.length === 0) {
            setMessages([
                {
                    id: 'welcome',
                    sender: 'ai',
                    text: 'Hey, welcome! How can I assist you?',
                },
            ]);
        }
    }, []);

    const scrollToBottom = () => {
        messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' });
    };

    useEffect(() => {
        if (isOpen) {
            scrollToBottom();
        }
    }, [messages, isOpen, isLoading]);

    const toggleChat = () => {
        setIsOpen(!isOpen);
    };

    const handleSendMessage = async (e) => {
        e.preventDefault();
        if (!inputText.trim()) return;

        const userMessage = {
            id: Date.now(),
            sender: 'user',
            text: inputText,
        };

        setMessages((prev) => [...prev, userMessage]);
        setInputText('');
        setIsLoading(true);

        try {
            // Fallback to a default ID if user is not yet loaded or available
            const profileId = user?.id || user?.profileId || 'default-user';
            const response = await chatWithAI(profileId, userMessage.text);

            const aiMessage = {
                id: Date.now() + 1,
                sender: 'ai',
                text: response.reply || "I'm sorry, I couldn't process that request.",
            };
            setMessages((prev) => [...prev, aiMessage]);
        } catch (error) {
            console.error(error);
            const errorMessage = {
                id: Date.now() + 1,
                sender: 'ai',
                text: "Sorry, I'm having trouble connecting. Please try again later.",
                isError: true,
            };
            setMessages((prev) => [...prev, errorMessage]);
        } finally {
            setIsLoading(false);
        }
    };

    const clearChat = () => {
        setMessages([
            {
                id: Date.now(),
                sender: 'ai',
                text: 'Chat history cleared. How can I help you now?',
            },
        ]);
    };

    return (
        <>
            {/* Floating Action Button */}
            {!isOpen && (
                <button
                    onClick={toggleChat}
                    className="fixed bottom-10 right-10 w-20 h-20 bg-gradient-to-r from-blue-600 to-cyan-500 rounded-full shadow-lg flex items-center justify-center hover:scale-110 transition-transform duration-300 z-50 group"
                    aria-label="Open Chat"
                >
                    <ChatbotIcon size={40} />
                    <span className="absolute -top-10 scale-0 group-hover:scale-100 transition-transform bg-gray-800 text-white text-xs py-1 px-2 rounded opacity-0 group-hover:opacity-100 whitespace-nowrap">
                        Chat with AI
                    </span>
                </button>
            )}

            {/* Chat Window */}
            {isOpen && (
                <div className="fixed bottom-10 right-10 w-[380px] h-[600px] max-h-[80vh] bg-white rounded-xl shadow-2xl flex flex-col z-50 overflow-hidden border border-gray-200 font-sans animate-fade-in-up">
                    {/* Header */}
                    <div className="bg-[#0b0c2a] text-white p-3 flex items-center justify-between shrink-0">
                        <div className="flex items-center gap-2">
                            {/* Placeholder for logo if needed, using text for now or icon */}
                            <Bot size={20} className="text-cyan-400" />
                            <span className="font-semibold text-sm">Digital Assistant</span>
                        </div>
                        <div className="flex items-center gap-3 text-gray-300">
                            <button className="hover:text-white"><Maximize2 size={16} /></button>
                            <button className="hover:text-white"><ChevronDown size={18} /></button>
                            <button className="hover:text-white" onClick={clearChat} title="Clear Chat"><Settings size={16} /></button>
                            <button className="hover:text-white" onClick={toggleChat}><Minus size={18} /></button>
                        </div>
                    </div>

                    {/* Messages Area */}
                    <div className="flex-1 overflow-y-auto p-4 bg-[#f0f2f5] relative">
                        {/* Disclaimer */}
                        <div className="bg-cyan-50 border border-cyan-100 p-3 rounded-lg text-xs text-gray-600 mb-4 leading-relaxed">
                            Digital Assistant strives for accuracy but is still learning, so please use discretion with its recommendations. Avoid entering personal information unrelated to business purposes. To discuss new topics, start a new conversation for best results.
                        </div>

                        <div className="space-y-4">
                            {messages.map((msg) => (
                                <div
                                    key={msg.id}
                                    className={`flex items-end gap-2 ${msg.sender === 'user' ? 'justify-end' : 'justify-start'
                                        }`}
                                >
                                    {msg.sender === 'ai' && (
                                        <div className="w-8 h-8 rounded-full overflow-hidden flex-shrink-0 bg-white border border-gray-200">
                                            <ChatbotIcon />
                                        </div>
                                    )}

                                    <div
                                        className={`max-w-[80%] p-3 text-sm shadow-sm ${msg.sender === 'user'
                                            ? 'bg-[#0b0c2a] text-white rounded-2xl rounded-tr-none'
                                            : 'bg-white text-gray-800 rounded-2xl rounded-tl-none border border-gray-100'
                                            } ${msg.isError ? 'border-red-300 bg-red-50 text-red-600' : ''}`}
                                    >
                                        {msg.text}
                                    </div>
                                </div>
                            ))}

                            {isLoading && (
                                <div className="flex items-end gap-2 justify-start">
                                    <div className="w-8 h-8 rounded-full overflow-hidden flex-shrink-0 bg-white border border-gray-200">
                                        <ChatbotIcon />
                                    </div>
                                    <div className="bg-white p-3 rounded-2xl rounded-tl-none border border-gray-100 shadow-sm flex gap-1 items-center h-10">
                                        <div className="w-1.5 h-1.5 bg-gray-400 rounded-full animate-bounce [animation-delay:-0.3s]"></div>
                                        <div className="w-1.5 h-1.5 bg-gray-400 rounded-full animate-bounce [animation-delay:-0.15s]"></div>
                                        <div className="w-1.5 h-1.5 bg-gray-400 rounded-full animate-bounce"></div>
                                    </div>
                                </div>
                            )}
                            <div ref={messagesEndRef} />
                        </div>
                    </div>

                    {/* Input Area */}
                    <div className="bg-white p-3 border-t border-gray-100">
                        <form onSubmit={handleSendMessage} className="relative flex items-center gap-2">
                            <input
                                type="text"
                                value={inputText}
                                onChange={(e) => setInputText(e.target.value)}
                                placeholder="Ask Zoiee"
                                className="w-full pl-4 pr-12 py-2.5 rounded border border-gray-200 focus:outline-none focus:border-blue-400 focus:ring-1 focus:ring-blue-100 text-sm text-gray-700 placeholder-gray-400"
                                disabled={isLoading}
                            />
                            <div className="absolute right-2 flex items-center gap-1">
                                <button
                                    type="submit"
                                    disabled={!inputText.trim() || isLoading}
                                    className="p-1.5 text-blue-600 hover:text-blue-800 disabled:opacity-40 disabled:hover:text-blue-600 transition-colors"
                                >
                                    <Send size={18} />
                                </button>
                                <button
                                    type="button"
                                    onClick={clearChat}
                                    className="p-1.5 bg-[#0b0c2a] text-white rounded hover:bg-slate-800 transition-colors"
                                    title="Restart Conversation"
                                >
                                    <RotateCcw size={16} />
                                </button>
                            </div>
                        </form>
                    </div>
                </div>
            )}
        </>
    );
};

export default ChatWidget;
