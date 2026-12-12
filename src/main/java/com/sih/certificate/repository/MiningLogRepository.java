package com.sih.certificate.repository;

import com.sih.certificate.model.MiningLog;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface MiningLogRepository extends MongoRepository<MiningLog, String> {
    List<MiningLog> findAllByOrderByTimestampMsDesc();
}