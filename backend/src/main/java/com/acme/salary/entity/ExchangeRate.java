package com.acme.salary.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Table(name = "exchange_rates", uniqueConstraints = {
    @UniqueConstraint(name = "uq_source_target_currency", columnNames = {"source_currency", "target_currency"})
}, indexes = {
    @Index(name = "idx_fx_source_target", columnList = "source_currency, target_currency")
})
public class ExchangeRate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Source currency is required")
    @Size(min = 3, max = 3, message = "Source currency must be a 3-letter ISO code")
    @Column(name = "source_currency", nullable = false, length = 3)
    private String sourceCurrency;

    @NotBlank(message = "Target currency is required")
    @Size(min = 3, max = 3, message = "Target currency must be a 3-letter ISO code")
    @Column(name = "target_currency", nullable = false, length = 3)
    private String targetCurrency;

    @NotNull(message = "Exchange rate is required")
    @DecimalMin(value = "0.00000001", message = "Exchange rate must be positive")
    @Column(name = "rate", nullable = false, precision = 18, scale = 8)
    private BigDecimal rate;

    @NotNull(message = "Effective date is required")
    @Column(name = "effective_date", nullable = false)
    private LocalDate effectiveDate;

    @Column(name = "last_updated_at", nullable = false)
    private LocalDateTime lastUpdatedAt;

    public ExchangeRate() {
    }

    public ExchangeRate(String sourceCurrency, String targetCurrency, BigDecimal rate, LocalDate effectiveDate) {
        this.sourceCurrency = sourceCurrency;
        this.targetCurrency = targetCurrency;
        this.rate = rate;
        this.effectiveDate = effectiveDate;
    }

    @PrePersist
    @PreUpdate
    protected void onSave() {
        this.lastUpdatedAt = LocalDateTime.now();
        if (this.effectiveDate == null) {
            this.effectiveDate = LocalDate.now();
        }
    }

    // Getters and Setters

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getSourceCurrency() {
        return sourceCurrency;
    }

    public void setSourceCurrency(String sourceCurrency) {
        this.sourceCurrency = sourceCurrency;
    }

    public String getTargetCurrency() {
        return targetCurrency;
    }

    public void setTargetCurrency(String targetCurrency) {
        this.targetCurrency = targetCurrency;
    }

    public BigDecimal getRate() {
        return rate;
    }

    public void setRate(BigDecimal rate) {
        this.rate = rate;
    }

    public LocalDate getEffectiveDate() {
        return effectiveDate;
    }

    public void setEffectiveDate(LocalDate effectiveDate) {
        this.effectiveDate = effectiveDate;
    }

    public LocalDateTime getLastUpdatedAt() {
        return lastUpdatedAt;
    }

    public void setLastUpdatedAt(LocalDateTime lastUpdatedAt) {
        this.lastUpdatedAt = lastUpdatedAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ExchangeRate that)) return false;
        return Objects.equals(sourceCurrency, that.sourceCurrency) &&
               Objects.equals(targetCurrency, that.targetCurrency);
    }

    @Override
    public int hashCode() {
        return Objects.hash(sourceCurrency, targetCurrency);
    }

    @Override
    public String toString() {
        return "ExchangeRate{" +
                "id=" + id +
                ", sourceCurrency='" + sourceCurrency + '\'' +
                ", targetCurrency='" + targetCurrency + '\'' +
                ", rate=" + rate +
                ", effectiveDate=" + effectiveDate +
                '}';
    }
}
