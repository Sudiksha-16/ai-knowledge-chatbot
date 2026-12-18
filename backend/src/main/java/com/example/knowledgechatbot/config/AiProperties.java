package com.example.knowledgechatbot.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@ConfigurationProperties(prefix = "ai")
public class AiProperties {

    private String provider = "openai";
    private String model = "gpt-4o-mini";
    private String embeddingModel = "text-embedding-3-small";
    private int embeddingDimensions = 1536;
    private String vectorIndexName = "knowledge_chunks_vector_index";
    private String apiKey = "";
    private String baseUrl = "https://api.openai.com/v1";
    private int connectTimeoutSeconds = 10;
    private int readTimeoutSeconds = 30;
    private int maxInputTokens = 4000;
    private int maxOutputTokens = 500;
    private int maxContextChunks = 5;
    private int maxHistoryTokens = 1200;

    private Retrieval retrieval = new Retrieval();
    private Memory memory = new Memory();
    private Baseline baseline = new Baseline();
    private Ingestion ingestion = new Ingestion();
    private Pricing pricing = new Pricing();
    private Budget budget = new Budget();
    private RateLimit rateLimit = new RateLimit();

    public static class Retrieval {
        private int topK = 5;
        private int numCandidates = 50;
        private int chunkSize = 500;
        private int chunkOverlap = 50;
        private double minSimilarity = 0.25;
        private double overlapThreshold = 0.70;

        public int getTopK() {
            return topK;
        }

        public void setTopK(int topK) {
            this.topK = topK;
        }

        public int getNumCandidates() {
            return numCandidates;
        }

        public void setNumCandidates(int numCandidates) {
            this.numCandidates = numCandidates;
        }

        public int getChunkSize() {
            return chunkSize;
        }

        public void setChunkSize(int chunkSize) {
            this.chunkSize = chunkSize;
        }

        public int getChunkOverlap() {
            return chunkOverlap;
        }

        public void setChunkOverlap(int chunkOverlap) {
            this.chunkOverlap = chunkOverlap;
        }

        public double getMinSimilarity() {
            return minSimilarity;
        }

        public void setMinSimilarity(double minSimilarity) {
            this.minSimilarity = minSimilarity;
        }

        public double getOverlapThreshold() {
            return overlapThreshold;
        }

        public void setOverlapThreshold(double overlapThreshold) {
            this.overlapThreshold = overlapThreshold;
        }
    }

    public static class Memory {
        private int recentExchanges = 5;

        public int getRecentExchanges() {
            return recentExchanges;
        }

        public void setRecentExchanges(int recentExchanges) {
            this.recentExchanges = recentExchanges;
        }
    }

    public static class Baseline {
        private int topK = 12;
        private int maxContextChunks = 12;
        private int maxHistoryTokens = 2500;
        private int maxInputTokens = 8000;
        private int maxOutputTokens = 800;
        private int recentExchanges = 20;
        private boolean deduplicationEnabled = false;
        private boolean summarizationEnabled = false;

        public int getTopK() {
            return topK;
        }

        public void setTopK(int topK) {
            this.topK = topK;
        }

        public int getMaxContextChunks() {
            return maxContextChunks;
        }

        public void setMaxContextChunks(int maxContextChunks) {
            this.maxContextChunks = maxContextChunks;
        }

        public int getMaxHistoryTokens() {
            return maxHistoryTokens;
        }

        public void setMaxHistoryTokens(int maxHistoryTokens) {
            this.maxHistoryTokens = maxHistoryTokens;
        }

        public int getMaxInputTokens() {
            return maxInputTokens;
        }

        public void setMaxInputTokens(int maxInputTokens) {
            this.maxInputTokens = maxInputTokens;
        }

        public int getMaxOutputTokens() {
            return maxOutputTokens;
        }

        public void setMaxOutputTokens(int maxOutputTokens) {
            this.maxOutputTokens = maxOutputTokens;
        }

        public int getRecentExchanges() {
            return recentExchanges;
        }

        public void setRecentExchanges(int recentExchanges) {
            this.recentExchanges = recentExchanges;
        }

        public boolean isDeduplicationEnabled() {
            return deduplicationEnabled;
        }

        public void setDeduplicationEnabled(boolean deduplicationEnabled) {
            this.deduplicationEnabled = deduplicationEnabled;
        }

        public boolean isSummarizationEnabled() {
            return summarizationEnabled;
        }

        public void setSummarizationEnabled(boolean summarizationEnabled) {
            this.summarizationEnabled = summarizationEnabled;
        }
    }

    public static class Ingestion {
        private String knowledgeBasePath = "../knowledge-base";
        private boolean runOnStartup = true;
        private boolean failFast = false;
        private List<String> allowedFiles = new ArrayList<>();

        public String getKnowledgeBasePath() {
            return knowledgeBasePath;
        }

        public void setKnowledgeBasePath(String knowledgeBasePath) {
            this.knowledgeBasePath = knowledgeBasePath;
        }

        public boolean isRunOnStartup() {
            return runOnStartup;
        }

        public void setRunOnStartup(boolean runOnStartup) {
            this.runOnStartup = runOnStartup;
        }

        public boolean isFailFast() {
            return failFast;
        }

        public void setFailFast(boolean failFast) {
            this.failFast = failFast;
        }

        public List<String> getAllowedFiles() {
            return allowedFiles;
        }

        public void setAllowedFiles(List<String> allowedFiles) {
            this.allowedFiles = allowedFiles;
        }
    }

    public static class Pricing {
        private BigDecimal inputCostPer1kTokens = BigDecimal.ZERO;
        private BigDecimal outputCostPer1kTokens = BigDecimal.ZERO;
        private BigDecimal embeddingCostPer1kTokens = BigDecimal.ZERO;
        private String currency = "INR";

        public BigDecimal getInputCostPer1kTokens() {
            return inputCostPer1kTokens;
        }

        public void setInputCostPer1kTokens(BigDecimal inputCostPer1kTokens) {
            this.inputCostPer1kTokens = inputCostPer1kTokens;
        }

        public BigDecimal getOutputCostPer1kTokens() {
            return outputCostPer1kTokens;
        }

        public void setOutputCostPer1kTokens(BigDecimal outputCostPer1kTokens) {
            this.outputCostPer1kTokens = outputCostPer1kTokens;
        }

        public BigDecimal getEmbeddingCostPer1kTokens() {
            return embeddingCostPer1kTokens;
        }

        public void setEmbeddingCostPer1kTokens(BigDecimal embeddingCostPer1kTokens) {
            this.embeddingCostPer1kTokens = embeddingCostPer1kTokens;
        }

        public String getCurrency() {
            return currency;
        }

        public void setCurrency(String currency) {
            this.currency = currency;
        }
    }

    public static class Budget {
        private long maxDailyTokensPerUser = 10000L;
        private BigDecimal maxDailyCostPerUser = new BigDecimal("0.10");

        public long getMaxDailyTokensPerUser() {
            return maxDailyTokensPerUser;
        }

        public void setMaxDailyTokensPerUser(long maxDailyTokensPerUser) {
            this.maxDailyTokensPerUser = maxDailyTokensPerUser;
        }

        public BigDecimal getMaxDailyCostPerUser() {
            return maxDailyCostPerUser;
        }

        public void setMaxDailyCostPerUser(BigDecimal maxDailyCostPerUser) {
            this.maxDailyCostPerUser = maxDailyCostPerUser;
        }
    }

    public static class RateLimit {
        private int requestsPerMinute = 10;
        private int refillPeriodSeconds = 60;

        public int getRequestsPerMinute() {
            return requestsPerMinute;
        }

        public void setRequestsPerMinute(int requestsPerMinute) {
            this.requestsPerMinute = requestsPerMinute;
        }

        public int getRefillPeriodSeconds() {
            return refillPeriodSeconds;
        }

        public void setRefillPeriodSeconds(int refillPeriodSeconds) {
            this.refillPeriodSeconds = refillPeriodSeconds;
        }
    }

    public String getProvider() {
        return provider;
    }

    public void setProvider(String provider) {
        this.provider = provider;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public String getEmbeddingModel() {
        return embeddingModel;
    }

    public void setEmbeddingModel(String embeddingModel) {
        this.embeddingModel = embeddingModel;
    }

    public int getEmbeddingDimensions() {
        return embeddingDimensions;
    }

    public void setEmbeddingDimensions(int embeddingDimensions) {
        this.embeddingDimensions = embeddingDimensions;
    }

    public String getVectorIndexName() {
        return vectorIndexName;
    }

    public void setVectorIndexName(String vectorIndexName) {
        this.vectorIndexName = vectorIndexName;
    }

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public int getConnectTimeoutSeconds() {
        return connectTimeoutSeconds;
    }

    public void setConnectTimeoutSeconds(int connectTimeoutSeconds) {
        this.connectTimeoutSeconds = connectTimeoutSeconds;
    }

    public int getReadTimeoutSeconds() {
        return readTimeoutSeconds;
    }

    public void setReadTimeoutSeconds(int readTimeoutSeconds) {
        this.readTimeoutSeconds = readTimeoutSeconds;
    }

    public int getMaxInputTokens() {
        return maxInputTokens;
    }

    public void setMaxInputTokens(int maxInputTokens) {
        this.maxInputTokens = maxInputTokens;
    }

    public int getMaxOutputTokens() {
        return maxOutputTokens;
    }

    public void setMaxOutputTokens(int maxOutputTokens) {
        this.maxOutputTokens = maxOutputTokens;
    }

    public int getMaxContextChunks() {
        return maxContextChunks;
    }

    public void setMaxContextChunks(int maxContextChunks) {
        this.maxContextChunks = maxContextChunks;
    }

    public int getMaxHistoryTokens() {
        return maxHistoryTokens;
    }

    public void setMaxHistoryTokens(int maxHistoryTokens) {
        this.maxHistoryTokens = maxHistoryTokens;
    }

    public Retrieval getRetrieval() {
        return retrieval;
    }

    public void setRetrieval(Retrieval retrieval) {
        this.retrieval = retrieval;
    }

    public Memory getMemory() {
        return memory;
    }

    public void setMemory(Memory memory) {
        this.memory = memory;
    }

    public Baseline getBaseline() {
        return baseline;
    }

    public void setBaseline(Baseline baseline) {
        this.baseline = baseline;
    }

    public Ingestion getIngestion() {
        return ingestion;
    }

    public void setIngestion(Ingestion ingestion) {
        this.ingestion = ingestion;
    }

    public Pricing getPricing() {
        return pricing;
    }

    public void setPricing(Pricing pricing) {
        this.pricing = pricing;
    }

    public Budget getBudget() {
        return budget;
    }

    public void setBudget(Budget budget) {
        this.budget = budget;
    }

    public RateLimit getRateLimit() {
        return rateLimit;
    }

    public void setRateLimit(RateLimit rateLimit) {
        this.rateLimit = rateLimit;
    }
}
