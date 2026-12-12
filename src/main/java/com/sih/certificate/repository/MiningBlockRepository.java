package com.sih.certificate.repository;

import com.sih.certificate.model.MiningBlock;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface MiningBlockRepository extends MongoRepository<MiningBlock, String> {
    Optional<MiningBlock> findFirstByOrderByBlockNumberDesc();
}