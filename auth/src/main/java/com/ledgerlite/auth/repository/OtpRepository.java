//repository/OtpRepository
package com.ledgerlite.auth.repository;

import com.ledgerlite.auth.entity.OtpEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface OtpRepository extends JpaRepository<OtpEntity, UUID> {
    Optional<OtpEntity> findTopByUserIdAndPurposeOrderByExpiresAtDesc(UUID userId, String purpose);
}