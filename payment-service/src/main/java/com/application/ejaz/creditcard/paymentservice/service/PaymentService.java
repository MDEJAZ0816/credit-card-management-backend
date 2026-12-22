package com.application.ejaz.creditcard.paymentservice.service;

import com.application.ejaz.creditcard.paymentservice.dto.PaymentDetailResponse;
import com.application.ejaz.creditcard.paymentservice.dto.PaymentResponse;
import com.application.ejaz.creditcard.paymentservice.entity.PaymentIntent;
import com.application.ejaz.creditcard.paymentservice.repository.PaymentHistoryRepository;
import com.application.ejaz.creditcard.paymentservice.repository.PaymentRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PaymentService {
    private final PaymentRepository payments;
    private final PaymentHistoryRepository history;

    public PaymentService(PaymentRepository payments, PaymentHistoryRepository history) {
        this.payments = payments;
        this.history = history;
    }

    @Transactional(readOnly = true)
    public Page<PaymentResponse> list(String owner, int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid page or size");
        }
        return payments.findByOwner(owner, PageRequest.of(page, size,
                Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")))).map(PaymentResponse::from);
    }

    @Transactional(readOnly = true)
    public PaymentDetailResponse get(String owner, String id) {
        PaymentIntent payment = payments.findByIdAndOwner(id, owner)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found"));
        return new PaymentDetailResponse(PaymentResponse.from(payment),
                history.findByPaymentIdOrderByOccurredAtAscIdAsc(id).stream()
                        .map(PaymentDetailResponse.StatusEvent::from).toList());
    }
}
