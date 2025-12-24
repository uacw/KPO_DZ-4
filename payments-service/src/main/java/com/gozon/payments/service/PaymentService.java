package com.gozon.payments.service;

import com.gozon.payments.domain.Account;
import com.gozon.payments.repository.AccountRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final AccountRepository accountRepository;
    private static final int MONEY_SCALE = 2;

    @Transactional
    public Account deposit(Long userId, BigDecimal amount) {
        // Нормализуем BigDecimal к 2 знакам
        BigDecimal normalizedAmount = amount.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
        
        log.info("Depositing {} to user {}", normalizedAmount, userId);
        Account account = accountRepository.findById(userId)
                .orElseGet(() -> new Account(userId, BigDecimal.ZERO));
        
        BigDecimal newBalance = account.getBalance().add(normalizedAmount);
        account.setBalance(newBalance.setScale(MONEY_SCALE, RoundingMode.HALF_UP));
        return accountRepository.save(account);
    }

    @Transactional(readOnly = true)
    public BigDecimal getBalance(Long userId) {
        return accountRepository.findById(userId)
                .map(Account::getBalance)
                .orElse(BigDecimal.ZERO);
    }
}
