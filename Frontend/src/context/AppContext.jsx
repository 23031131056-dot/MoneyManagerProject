import {createContext, useState} from "react";

export const AppContext = createContext();

export const AppContextProvider = ({children}) => {

    const [globalChatHistory, setGlobalChatHistory] = useState([{
        role: 'model',
        text: "Hello! I'm JustKidding 🤖\nHow can I assist you with your financial data today?"
    }]);

    const [user, setUser] = useState(null);

    const clearUser = () => {
        setUser(null);
        setGlobalChatHistory([])
    }

    const contextValue = {
        user,
        setUser,
        clearUser,
        globalChatHistory,
        setGlobalChatHistory

    }

    return (
        <AppContext.Provider value={contextValue}>
            {children}
        </AppContext.Provider>
    )
}