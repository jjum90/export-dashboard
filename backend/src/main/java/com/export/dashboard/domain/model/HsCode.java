package com.export.dashboard.domain.model;

import com.export.dashboard.domain.exception.InvalidValueObjectException;
import jakarta.persistence.Embeddable;

import java.util.Objects;

/**
 * HS Code(Harmonized System Code)를 나타내는 Value Object
 * 2-10자리 숫자로 구성된 품목 분류 코드
 *
 * Java record 대신 일반 클래스로 구현 - Hibernate 6.3의 record 컴포넌트 순서 버그 회피
 */
@Embeddable
public class HsCode {

    private static final String HS_CODE_PATTERN = "^\\d{2,10}$";

    private String value;
    private Integer level;

    protected HsCode() {
        // JPA 전용 - Hibernate가 DB에서 로딩 시 사용
    }

    private HsCode(String value, Integer level) {
        if (value == null || value.trim().isEmpty()) {
            throw new InvalidValueObjectException("HS 코드는 필수입니다.");
        }

        String trimmedValue = value.trim();
        if (!trimmedValue.matches(HS_CODE_PATTERN)) {
            throw new InvalidValueObjectException(
                "HS 코드는 2-10자리 숫자여야 합니다. 입력값: " + value
            );
        }

        if (level == null || level < 1 || level > 6) {
            throw new InvalidValueObjectException(
                "HS 코드 레벨은 1-6 사이여야 합니다. 입력값: " + level
            );
        }

        int expectedLength = level * 2;
        if (trimmedValue.length() != expectedLength) {
            throw new InvalidValueObjectException(
                String.format("HS 코드 레벨 %d는 %d자리여야 합니다. 입력값: %s (%d자리)",
                    level, expectedLength, value, trimmedValue.length())
            );
        }

        this.value = trimmedValue;
        this.level = level;
    }

    public static HsCode from(String code, Integer level) {
        return new HsCode(code, level);
    }

    public static HsCode of(String code, Integer level) {
        return new HsCode(code, level);
    }

    public String value() {
        return value;
    }

    public Integer level() {
        return level;
    }

    public HsCode getParent() {
        if (level <= 1) {
            throw new InvalidValueObjectException("레벨 1 HS 코드는 상위 코드가 없습니다.");
        }
        int parentLength = (level - 1) * 2;
        return HsCode.from(value.substring(0, parentLength), level - 1);
    }

    public HsCode getChapter() {
        if (level == 1) {
            return this;
        }
        return HsCode.from(value.substring(0, 2), 1);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        HsCode other = (HsCode) obj;
        return Objects.equals(value, other.value) && Objects.equals(level, other.level);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value, level);
    }

    @Override
    public String toString() {
        return value;
    }
}
