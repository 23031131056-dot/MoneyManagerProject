const ChatbotIcon = ({ size = 32, className = "flex-shrink-0" }) => (
  <svg width={size} height={size} viewBox="0 0 128 128" xmlns="http://www.w3.org/2000/svg" className={className}>
    <defs>
      <radialGradient id="bodyGradient" cx="50%" cy="40%" r="60%">
        <stop offset="0%" stopColor="#6FF0E1" />
        <stop offset="100%" stopColor="#1EC7B6" />
      </radialGradient>
      <linearGradient id="visorGradient" x1="0%" y1="0%" x2="0%" y2="100%">
        <stop offset="0%" stopColor="#2E3A46" />
        <stop offset="100%" stopColor="#0F1720" />
      </linearGradient>
    </defs>
    <circle cx="64" cy="55" r="45" fill="url(#bodyGradient)" />
    <rect x="34" y="30" width="60" height="36" rx="18" fill="url(#visorGradient)" />
    <rect x="46" y="42" width="10" height="8" rx="4" fill="#9FF3FF" />
    <rect x="72" y="42" width="10" height="8" rx="4" fill="#9FF3FF" />
    <rect x="52" y="72" width="24" height="20" rx="6" fill="#D9FFFF" opacity="0.85" />
    <circle cx="64" cy="82" r="4" fill="#1EC7B6" />
  </svg>
);

export default ChatbotIcon;