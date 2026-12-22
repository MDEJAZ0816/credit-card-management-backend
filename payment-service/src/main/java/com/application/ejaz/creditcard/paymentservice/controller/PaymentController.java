package com.application.ejaz.creditcard.paymentservice.controller;

import com.application.ejaz.creditcard.paymentservice.dto.PaymentDetailResponse;
import com.application.ejaz.creditcard.paymentservice.dto.PaymentResponse;
import com.application.ejaz.creditcard.paymentservice.service.PaymentService;
import org.springframework.data.domain.Page;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {
    private final PaymentService payments;

    public PaymentController(PaymentService payments) {
        this.payments = payments;
    }

    @GetMapping
    public Page<PaymentResponse> list(Authentication authentication, @RequestParam(defaultValue = "0") int page,
                                      @RequestParam(defaultValue = "20") int size) {
        return payments.list(authentication.getName(), page, size);
    }

    @GetMapping("/{id}")
    public PaymentDetailResponse get(Authentication authentication, @PathVariable String id) {
        return payments.get(authentication.getName(), id);
    }
}
