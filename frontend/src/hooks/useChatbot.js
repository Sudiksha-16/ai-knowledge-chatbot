import { useCallback, useEffect, useState } from 'react';
import { apiClient, extractApiError } from '../services/apiClient';

export function useChatbot() {
  const [conversations, setConversations] = useState([]);
  const [activeConversationId, setActiveConversationId] = useState(null);
  const [messages, setMessages] = useState([]);
  const [usage, setUsage] = useState(null);
  const [health, setHealth] = useState(null);
  const [mode, setMode] = useState('OPTIMIZED');
  const [activeView, setActiveView] = useState('chat');
  const [sending, setSending] = useState(false);
  const [loadingUsage, setLoadingUsage] = useState(false);
  const [errorMessage, setErrorMessage] = useState('');
  const [experimentResult, setExperimentResult] = useState(null);
  const [runningExperiment, setRunningExperiment] = useState(false);

  const refreshConversations = useCallback(async () => {
    try {
      const list = await apiClient.listConversations();
      setConversations(Array.isArray(list) ? list : []);
    } catch (err) {
      setErrorMessage(extractApiError(err));
    }
  }, []);

  const refreshUsage = useCallback(async () => {
    setLoadingUsage(true);
    try {
      const data = await apiClient.getUsage();
      setUsage(data);
    } catch (err) {
      setErrorMessage(extractApiError(err));
    } finally {
      setLoadingUsage(false);
    }
  }, []);

  const refreshHealth = useCallback(async () => {
    try {
      const data = await apiClient.getHealth();
      setHealth(data);
    } catch {
      setHealth({ status: 'DOWN', database: 'DOWN', knowledgeBaseChunks: 0 });
    }
  }, []);

  useEffect(() => {
    refreshConversations();
    refreshUsage();
    refreshHealth();
  }, [refreshConversations, refreshUsage, refreshHealth]);

  const startNewChat = useCallback(async () => {
    setErrorMessage('');
    try {
      const created = await apiClient.createConversation();
      setActiveConversationId(created.conversationId);
      setMessages([]);
      setActiveView('chat');
      await refreshConversations();
    } catch (err) {
      setErrorMessage(extractApiError(err));
    }
  }, [refreshConversations]);

  const openConversation = useCallback(async (conversationId) => {
    setErrorMessage('');
    try {
      const detail = await apiClient.getConversation(conversationId);
      setActiveConversationId(detail.conversationId);
      setMessages(Array.isArray(detail.messages) ? detail.messages : []);
      setActiveView('chat');
    } catch (err) {
      setErrorMessage(extractApiError(err));
    }
  }, []);

  const deleteConversation = useCallback(async (conversationId) => {
    setErrorMessage('');
    try {
      await apiClient.deleteConversation(conversationId);
      if (activeConversationId === conversationId) {
        setActiveConversationId(null);
        setMessages([]);
      }
      await refreshConversations();
    } catch (err) {
      setErrorMessage(extractApiError(err));
    }
  }, [activeConversationId, refreshConversations]);

  const sendMessage = useCallback(async (text) => {
    const trimmed = text.trim();
    if (!trimmed) {
      setErrorMessage('Please enter a question before sending.');
      return;
    }

    setErrorMessage('');
    setSending(true);
    setActiveView('chat');

    const optimisticUserMessage = {
      messageId: `temp-user-${Date.now()}`,
      role: 'USER',
      content: trimmed,
      sources: [],
      timestamp: new Date().toISOString(),
      tokenUsage: null
    };
    setMessages((prev) => [...prev, optimisticUserMessage]);

    try {
      const response = await apiClient.sendMessage({
        conversationId: activeConversationId,
        message: trimmed,
        mode
      });

      setActiveConversationId(response.conversationId);
      const assistantMessage = {
        messageId: `assistant-${Date.now()}`,
        role: 'ASSISTANT',
        content: response.answer,
        sources: response.sources || [],
        timestamp: new Date().toISOString(),
        tokenUsage: response.usage
      };
      setMessages((prev) => [...prev, assistantMessage]);

      await Promise.all([refreshConversations(), refreshUsage()]);
    } catch (err) {
      setMessages((prev) => prev.filter((m) => m.messageId !== optimisticUserMessage.messageId));
      setErrorMessage(extractApiError(err));
      await refreshUsage();
    } finally {
      setSending(false);
    }
  }, [activeConversationId, mode, refreshConversations, refreshUsage]);

  const runExperiment = useCallback(async () => {
    setErrorMessage('');
    setRunningExperiment(true);
    try {
      const result = await apiClient.runExperimentComparison();
      setExperimentResult(result);
      await refreshUsage();
    } catch (err) {
      setErrorMessage(extractApiError(err));
    } finally {
      setRunningExperiment(false);
    }
  }, [refreshUsage]);

  return {
    conversations,
    activeConversationId,
    messages,
    usage,
    health,
    mode,
    setMode,
    activeView,
    setActiveView,
    sending,
    loadingUsage,
    errorMessage,
    setErrorMessage,
    experimentResult,
    runningExperiment,
    startNewChat,
    openConversation,
    deleteConversation,
    sendMessage,
    refreshUsage,
    runExperiment
  };
}
