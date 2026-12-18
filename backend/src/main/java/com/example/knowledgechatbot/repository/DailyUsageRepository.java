package com.example.knowledgechatbot.repository;

import com.example.knowledgechatbot.entity.DailyUsage;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.LocalDate;
import java.util.Optional;

public interface DailyUsageRepository extends MongoRepository<DailyUsage, String> {

    Optional<DailyUsage> findByUserIdAndUsageDate(String userId, LocalDate usageDate);
}
