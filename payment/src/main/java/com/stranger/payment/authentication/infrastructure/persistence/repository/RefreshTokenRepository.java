package com.stranger.payment.authentication.infrastructure.persistence.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.stranger.payment.authentication.infrastructure.persistence.RefreshTokenEntity;

import jakarta.persistence.LockModeType;

public interface RefreshTokenRepository
        extends JpaRepository<RefreshTokenEntity, Long> {

    Optional<RefreshTokenEntity> findByTokenHash(String tokenHash);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
                SELECT t
                FROM RefreshTokenEntity t
                JOIN FETCH t.session s
                JOIN FETCH s.customerIdentity
                JOIN FETCH s.device
                WHERE t.tokenHash = :tokenHash
            """)
    Optional<RefreshTokenEntity> findByTokenHashForUpdate(
            @Param("tokenHash") String tokenHash);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
                SELECT t
                FROM RefreshTokenEntity t
                WHERE t.familyId = :familyId
            """)
    List<RefreshTokenEntity> findFamilyForUpdate(
            @Param("familyId") String familyId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
                SELECT t
                FROM RefreshTokenEntity t
                WHERE t.session.id = :sessionId
            """)
    List<RefreshTokenEntity> findBySessionIdForUpdate(
            @Param("sessionId") Long sessionId);
}