package com.example.domoupravitel.web;

import com.example.domoupravitel.model.Payment;
import com.example.domoupravitel.service.PaymentService;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/payments")
public class PaymentApiController {
    private final PaymentService paymentService;

    public PaymentApiController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/{apartmentId}")
    public PaymentResponse processPayment(@PathVariable Long apartmentId) {
        Payment payment = paymentService.processPayment(apartmentId);
        return new PaymentResponse(payment.getId(), payment.getAmount(), payment.getPaymentDate());
    }

    public record PaymentResponse(Long id, BigDecimal amount, LocalDateTime paymentDate) {
    }
}
