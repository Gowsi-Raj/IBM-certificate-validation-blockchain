package com.sih.certificate.repository;

import com.sih.certificate.model.Certificate;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface CertificateRepository extends MongoRepository<Certificate, String> {

    Optional<Certificate> findByCertificateHash(String certificateHash);

    List<Certificate> findByStudentName(String studentName);

    List<Certificate> findByStudentIdAndCourseIdAndInstitutionNameOrderByIssueDateDesc(
            String studentId, String courseId, String institutionName
    );

    List<Certificate> findByStudentNameAndCourseNameAndInstitutionNameOrderByIssueDateDesc(
            String studentName, String courseName, String institutionName
    );

    List<Certificate> findByStatusOrderByCreatedAtIsoDesc(String status);

    // ✅ NEW: all certificates by studentId
    List<Certificate> findByStudentId(String studentId);

    // ✅ NEW: exact studentId + studentName + courseId check
    List<Certificate> findByStudentIdAndStudentNameAndCourseId(
            String studentId, String studentName, String courseId
    );
}