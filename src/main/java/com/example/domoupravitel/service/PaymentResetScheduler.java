package com.example.domoupravitel.service;

import com.example.domoupravitel.repository.ApartmentRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentResetScheduler {
    private final ApartmentRepository apartmentRepository;

    public PaymentResetScheduler(ApartmentRepository apartmentRepository) {
        this.apartmentRepository = apartmentRepository;
    }

    @Transactional
    @Scheduled(cron = "0 0 0 1 * *")
    public void resetPaidStatus() {
        apartmentRepository.resetPaidStatus();
    }
}
