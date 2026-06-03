package com.export.dashboard.domain.model;

import com.export.dashboard.domain.exception.InvalidValueObjectException;
import jakarta.persistence.Embeddable;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Currency;
import java.util.Objects;

/**
 * 금액을 나타내는 Value Object
 * 통화와 금액을 함께 관리하여 통화 혼용 오류를 방지
 *
 * Java record 대신 일반 클래스로 구현 - Hibernate 6.3의 record 임베더블 버그 회피,
 * 그리고 Currency 타입의 JPA 직렬화 문제 해결 (currency를 String으로 저장)
 */
@Embeddable
public class Money {

    private static final int DEFAULT_SCALE = 2;
    private static final RoundingMode DEFAULT_ROUNDING = RoundingMode.HALF_UP;

    private BigDecimal amount;
    private String currency;  // 'USD', 'KRW' 등 통화 코드 문자열

    protected Money() {
        // JPA 전용 - DB에서 null 컬럼 로딩 시 사용. import_value_usd가 null이면
        // BigDecimal.ZERO으로 초기화하여 NPE 방지
        this.amount = BigDecimal.ZERO;
        this.currency = "USD";
    }

    private Money(BigDecimal amount, String currencyCode) {
        if (amount == null) {
            throw new InvalidValueObjectException("금액은 필수입니다.");
        }
        if (currencyCode == null || currencyCode.trim().isEmpty()) {
            throw new InvalidValueObjectException("통화는 필수입니다.");
        }
        if (amount.compareTo(BigDecimal.ZERO) < 0) {
            throw new InvalidValueObjectException("금액은 0 이상이어야 합니다. 입력값: " + amount);
        }
        this.amount = amount.setScale(DEFAULT_SCALE, DEFAULT_ROUNDING);
        this.currency = currencyCode.trim().toUpperCase();
    }

    public static Money of(BigDecimal amount, Currency currency) {
        if (currency == null) throw new InvalidValueObjectException("통화는 필수입니다.");
        return new Money(amount, currency.getCurrencyCode());
    }

    public static Money usd(BigDecimal amount) {
        return new Money(amount, "USD");
    }

    public static Money krw(BigDecimal amount) {
        return new Money(amount, "KRW");
    }

    public static Money zero(Currency currency) {
        if (currency == null) throw new InvalidValueObjectException("통화는 필수입니다.");
        return new Money(BigDecimal.ZERO, currency.getCurrencyCode());
    }

    public BigDecimal amount() {
        return amount;
    }

    public Currency currency() {
        return Currency.getInstance(currency);
    }

    public Money add(Money other) {
        validateSameCurrency(other);
        return new Money(this.amount.add(other.amount), this.currency);
    }

    public Money subtract(Money other) {
        validateSameCurrency(other);
        BigDecimal result = this.amount.subtract(other.amount);
        if (result.compareTo(BigDecimal.ZERO) < 0) {
            throw new InvalidValueObjectException("결과가 음수가 될 수 없습니다.");
        }
        return new Money(result, this.currency);
    }

    public Money multiply(BigDecimal multiplier) {
        if (multiplier == null) throw new InvalidValueObjectException("승수는 필수입니다.");
        if (multiplier.compareTo(BigDecimal.ZERO) < 0) throw new InvalidValueObjectException("승수는 0 이상이어야 합니다.");
        return new Money(this.amount.multiply(multiplier), this.currency);
    }

    public Money divide(BigDecimal divisor) {
        if (divisor == null) throw new InvalidValueObjectException("제수는 필수입니다.");
        if (divisor.compareTo(BigDecimal.ZERO) <= 0) throw new InvalidValueObjectException("제수는 0보다 커야 합니다.");
        return new Money(this.amount.divide(divisor, DEFAULT_SCALE, DEFAULT_ROUNDING), this.currency);
    }

    public BigDecimal percentageOf(Money total) {
        validateSameCurrency(total);
        if (total.amount.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ZERO;
        return this.amount.divide(total.amount, 4, DEFAULT_ROUNDING).multiply(BigDecimal.valueOf(100));
    }

    public boolean isZero() {
        return amount.compareTo(BigDecimal.ZERO) == 0;
    }

    public boolean isPositive() {
        return amount.compareTo(BigDecimal.ZERO) > 0;
    }

    private void validateSameCurrency(Money other) {
        if (!this.currency.equals(other.currency)) {
            throw new InvalidValueObjectException(
                String.format("통화가 일치하지 않습니다. %s != %s", this.currency, other.currency)
            );
        }
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        Money other = (Money) obj;
        return Objects.equals(amount, other.amount) && Objects.equals(currency, other.currency);
    }

    @Override
    public int hashCode() {
        return Objects.hash(amount, currency);
    }

    @Override
    public String toString() {
        return String.format("%s %s", amount.toPlainString(), currency);
    }
}
