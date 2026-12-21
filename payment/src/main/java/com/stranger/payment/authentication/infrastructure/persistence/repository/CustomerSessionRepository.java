package com.stranger.payment.authentication.infrastructure.persistence.repository;


import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import com.stranger.payment.authentication.infrastructure.persistence.CustomerSessionEntity;
import com.stranger.payment.authentication.infrastructure.persistence.enums.CustomerSessionStatus;

import java.util.List;
import java.util.Optional;

public interface CustomerSessionRepository extends JpaRepository<CustomerSessionEntity, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT s FROM CustomerSessionEntity s JOIN FETCH s.customerIdentity JOIN FETCH s.device WHERE s.sessionRef = :sessionRef
    """)
    Optional<CustomerSessionEntity> findBySessionRefForUpdate(@Param("sessionRef") String sessionRef);
    List<CustomerSessionEntity> findByCustomerIdentity_IdAndStatus(Long identityId,CustomerSessionStatus status);
    List<CustomerSessionEntity> findByDevice_IdAndStatus(Long deviceId,CustomerSessionStatus status);
    @Query("""
        SELECT s FROM CustomerSessionEntity s JOIN FETCH s.customerIdentity ci JOIN FETCH s.device d JOIN FETCH d.customerIdentity di WHERE s.sessionRef = :sessionRef
        """)
    Optional<CustomerSessionEntity> findForValidation(@Param("sessionRef") String sessionRef);
}
