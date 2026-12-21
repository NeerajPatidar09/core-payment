package com.stranger.payment.authentication.infrastructure.persistence.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.stranger.payment.authentication.infrastructure.persistence.CustomerIdentityEntity;

public interface CustomerIdentityRepository
        extends JpaRepository<CustomerIdentityEntity, Long> {

    Optional<CustomerIdentityEntity> findByFtsCustomerRef(
            String ftsCustomerRef);

    Optional<CustomerIdentityEntity> findByIdentityRef(
            String identityRef);

    boolean existsByFtsCustomerRef(String ftsCustomerRef);

}
