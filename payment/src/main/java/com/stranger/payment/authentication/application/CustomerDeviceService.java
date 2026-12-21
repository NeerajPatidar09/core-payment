package com.stranger.payment.authentication.application;


import com.stranger.payment.authentication.infrastructure.persistence.CustomerDeviceEntity;
import com.stranger.payment.authentication.infrastructure.persistence.CustomerIdentityEntity;
import com.stranger.payment.authentication.infrastructure.persistence.enums.CustomerDeviceStatus;
import com.stranger.payment.authentication.infrastructure.persistence.repository.CustomerDeviceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class CustomerDeviceService {

    private final CustomerDeviceRepository repository;

    public CustomerDeviceService(CustomerDeviceRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public CustomerDeviceEntity registerDevice(
            CustomerIdentityEntity identity,
            String fingerprint,
            String deviceName,
            String platform
    ) {

        if (identity == null
                || fingerprint == null
                || fingerprint.isBlank()) {
            throw new IllegalArgumentException(
                    "Invalid device registration."
            );
        }

        var existing = repository
                .findByCustomerIdentity_IdAndDeviceFingerprint(
                        identity.getId(),
                        fingerprint
                );

        if (existing.isPresent()) {

            CustomerDeviceEntity device = existing.get();

            if (device.getStatus() != CustomerDeviceStatus.ACTIVE) {
                throw new IllegalStateException(
                        "Device is not eligible for registration."
                );
            }

            return device;
        }

        CustomerDeviceEntity device =
                CustomerDeviceEntity.create(
                        UUID.randomUUID().toString(),
                        identity,
                        fingerprint,
                        deviceName,
                        platform
                );

        return repository.save(device);
    }
}