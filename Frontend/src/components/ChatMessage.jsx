import ChatbotIcon from "./ChatbotIcon";

const ChatMessage = ({ chat }) => {
  const isBot = chat.role === "model";
  return (
    <div className={`flex gap-3 items-start mb-4 ${isBot ? '' : 'flex-row-reverse'}`}>
      {isBot && <ChatbotIcon />}
      <div
        className={`max-w-[85%] p-4 rounded-2xl text-sm whitespace-pre-wrap shadow-sm ${
          isBot
            ? 'bg-white text-gray-800 rounded-tl-none border border-purple-100'
            : 'bg-purple-600 text-white rounded-tr-none'
        } ${chat.isError ? 'text-red-500 border-red-200' : ''}`}
      >
        {chat.text}
      </div>
    </div>
  );
};

export default ChatMessage;