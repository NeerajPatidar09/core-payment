package com.stranger.payment.authentication.infrastructure.persistence.repository;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import com.stranger.payment.authentication.infrastructure.persistence.CustomerDeviceEntity;

import java.util.List;
import java.util.Optional;

public interface CustomerDeviceRepository extends JpaRepository<CustomerDeviceEntity, Long> {

    Optional<CustomerDeviceEntity> findByDeviceRef(String deviceRef);
    Optional<CustomerDeviceEntity> findByCustomerIdentity_IdAndDeviceFingerprint(Long identityId,String fingerprint);
    List<CustomerDeviceEntity> findByCustomerIdentity_Id(Long identityId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT d FROM CustomerDeviceEntity d WHERE d.deviceRef = :deviceRef
    """)
    Optional<CustomerDeviceEntity> findByDeviceRefForUpdate(@Param("deviceRef") String deviceRef);
}