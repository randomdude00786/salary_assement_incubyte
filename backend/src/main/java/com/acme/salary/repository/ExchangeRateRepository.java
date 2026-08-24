package com.acme.salary.repository;

import com.acme.salary.entity.ExchangeRate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ExchangeRateRepository extends JpaRepository<ExchangeRate, Long> {

    Optional<ExchangeRate> findBySourceCurrencyIgnoreCaseAndTargetCurrencyIgnoreCase(
            String sourceCurrency, String targetCurrency);

    List<ExchangeRate> findByTargetCurrencyIgnoreCase(String targetCurrency);

    boolean existsBySourceCurrencyIgnoreCaseAndTargetCurrencyIgnoreCase(
            String sourceCurrency, String targetCurrency);
}
