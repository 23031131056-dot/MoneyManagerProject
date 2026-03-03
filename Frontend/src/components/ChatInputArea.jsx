import { useRef } from "react";

const ChatInputArea = ({ chatHistory, setChatHistory, generateBotResponse }) => {
  const inputRef = useRef();

  const handleFormSubmit = (e) => {
    e.preventDefault();
    const userMessage = inputRef.current.value.trim();
    if (!userMessage) return;

    inputRef.current.value = "";
    const updatedHistoryWithUser = [...chatHistory, { role: "user", text: userMessage }];
    setChatHistory(updatedHistoryWithUser);

    setTimeout(() => {
      setChatHistory(prev => [...prev, { role: "model", text: "Analyzing data..." }]);
      generateBotResponse(updatedHistoryWithUser);
    }, 600);
  };

  return (
    <form onSubmit={handleFormSubmit} className="p-6 bg-white border-t border-gray-100">
      <div className="flex items-center rounded-2xl border-2 border-purple-100 px-5 py-2 bg-gray-50 focus-within:border-purple-600 focus-within:bg-white transition-all">
        <input
          ref={inputRef}
          type="text"
          placeholder="Ask Bactbot..."
          className="flex-1 border-none outline-none bg-transparent text-base py-3"
          required
        />
        <button
          type="submit"
          className="ml-4 px-6 py-2 rounded-xl bg-purple-600 text-white font-bold hover:bg-purple-700 shadow-md transition-all"
        >
          Send
        </button>
      </div>
    </form>
  );
};

export default ChatInputArea;