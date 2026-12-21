package com.stranger.payment.payment.application;

import com.stranger.payment.payment.api.request.ProcessInternalPaymentCommand;
import com.stranger.payment.payment.infrastructure.persistence.PaymentEntity;
import com.stranger.payment.payment.infrastructure.persistence.PaymentRepository;
import com.stranger.payment.payment.infrastructure.persistence.enums.PaymentStatus;
import com.stranger.payment.payment.infrastructure.persistence.enums.PaymentType;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;

    public PaymentService(PaymentRepository paymentRepository) {
        this.paymentRepository = paymentRepository;
    }

    @Transactional
    public PaymentEntity createPayment(String idempotencyKey,String customerRef,String senderWalletRef,String receiverWalletRef,BigDecimal amount,String currency,PaymentType paymentType) {
        String fingerprint = generateFingerprint(customerRef,senderWalletRef,receiverWalletRef,amount,currency,paymentType);
        var existing = paymentRepository.findByCustomerRefAndIdempotencyKey(customerRef,idempotencyKey);
        if (existing.isPresent()) {
            PaymentEntity payment = existing.get();
            if (!payment.getRequestFingerprint().equals(fingerprint)) {
                throw new IllegalStateException("Idempotency key already used with different payment details");
            }
            // Same request: return the original payment.
            return payment;
        }
        PaymentEntity payment = PaymentEntity.create(idempotencyKey,fingerprint,customerRef,senderWalletRef,receiverWalletRef,amount,currency,paymentType);
        return paymentRepository.save(payment);
    }

    @Transactional(readOnly = true)
    public PaymentEntity getPayment(String paymentRef) {
        return paymentRepository.findByPaymentRef(paymentRef)
                .orElseThrow(() ->
                        new IllegalArgumentException("Payment not found")
                );
    }

    @Transactional
    public PaymentEntity updatePaymentStatus(
            String paymentRef,
            PaymentStatus nextStatus) {

        PaymentEntity payment = paymentRepository
                .findByPaymentRef(paymentRef)
                .orElseThrow(() ->
                        new IllegalArgumentException("Payment not found")
                );

        payment.transitionTo(nextStatus);

        return payment;
    }

    private String generateFingerprint(
            String customerRef,
            String senderWalletRef,
            String receiverWalletRef,
            BigDecimal amount,
            String currency,
            PaymentType paymentType) {

        String canonicalRequest = String.join("|",
                customerRef,
                senderWalletRef,
                receiverWalletRef,
                amount.toPlainString(),
                currency,
                paymentType.name()
        );

        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    canonicalRequest.getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(
                    "SHA-256 algorithm unavailable",
                    exception
            );
        }
    }

    public PaymentEntity createOrGet(ProcessInternalPaymentCommand command) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'createOrGet'");
    }
}
