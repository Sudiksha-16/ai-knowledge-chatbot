package com.example.knowledgechatbot.repository;

import com.example.knowledgechatbot.entity.UsageRecord;
import com.example.knowledgechatbot.model.ExecutionMode;
import com.example.knowledgechatbot.model.RequestStatus;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface UsageRepository extends MongoRepository<UsageRecord, String> {

    List<UsageRecord> findByUserId(String userId);

    List<UsageRecord> findByUserIdAndExecutionModeAndRequestStatus(
            String userId,
            ExecutionMode executionMode,
            RequestStatus requestStatus
    );
}
