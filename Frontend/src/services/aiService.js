import axiosConfig from '../util/axiosConfig';

export const chatWithAI = async (profileId, message) => {
  try {
    const response = await axiosConfig.post('/api/ai/chat', {
      question: message,
    });
    
    // Transform backend response to match frontend expectations
    return {
      reply: response.data.answer,
      suggestions: response.data.suggestions
    };
  } catch (error) {
    console.error('Error chatting with AI:', error);
    throw error;
  }
};
