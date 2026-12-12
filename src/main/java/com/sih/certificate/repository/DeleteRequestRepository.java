package com.sih.certificate.repository;

import com.sih.certificate.model.DeleteRequest;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface DeleteRequestRepository extends MongoRepository<DeleteRequest, String> {

    List<DeleteRequest> findAllByStatusOrderByCreatedAtMsDesc(String status);

    Optional<DeleteRequest> findFirstByCertificateIdAndStatusOrderByCreatedAtMsDesc(
            String certificateId, String status
    );

    // ✅ NEW: latest request for a certificate (ANY status)
    Optional<DeleteRequest> findFirstByCertificateIdOrderByCreatedAtMsDesc(String certificateId);
}       