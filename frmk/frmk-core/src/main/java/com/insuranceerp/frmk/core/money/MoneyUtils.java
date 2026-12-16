package com.insuranceerp.frmk.core.money;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;
import java.util.Objects;

/**
 * 금액·요율 계산 유틸 (code.md §4).
 *
 * <ul>
 *   <li>반올림이 생기는 메서드는 {@link RoundingMode}를 반드시 받는다. 기본값을 두지 않는다. 반올림·절사·올림은 상품과 업무마다
 *       다르고, 호출하는 코드에서 보여야 리뷰할 수 있기 때문이다.
 *   <li>{@code double}을 받는 메서드는 두지 않는다. 문자열이나 {@link BigDecimal}로 받는다.
 *   <li>{@code null}을 0으로 바꾸지 않는다. 빠진 금액을 0으로 계산하면 오류가 숨는다. 0으로 볼 때는 {@link #nullToZero}로
 *       드러나게 바꾼다.
 * </ul>
 */
public final class MoneyUtils {

    private MoneyUtils() {}

    /**
     * {@code a × b}를 {@code scale} 자리로 맞춘다. 예: 보험료 × 수수료율 → 원 단위.
     *
     * <pre>{@code
     * MoneyUtils.multiply(premium, rate, 0, RoundingMode.DOWN); // 원 미만 절사
     * }</pre>
     */
    @MoneyCalc
    public static BigDecimal multiply(BigDecimal a, BigDecimal b, int scale, RoundingMode roundingMode) {
        requireAmount(a, "a");
        requireAmount(b, "b");
        return a.multiply(b).setScale(scale, requireMode(roundingMode));
    }

    /**
     * {@code a ÷ b}를 {@code scale} 자리로 계산한다. {@code b}가 0이면 {@link ArithmeticException}.
     *
     * <p>나눈 뒤 반올림하므로 {@code BigDecimal.divide(b)}처럼 무한소수에서 실패하지 않는다.
     */
    @MoneyCalc
    public static BigDecimal divide(BigDecimal a, BigDecimal b, int scale, RoundingMode roundingMode) {
        requireAmount(a, "a");
        requireAmount(b, "b");
        return a.divide(b, scale, requireMode(roundingMode));
    }

    /** {@code scale} 자리로 맞춘다. 예: {@code round(x, 2, HALF_UP)}는 소수 셋째 자리에서 반올림. */
    @MoneyCalc
    public static BigDecimal round(BigDecimal amount, int scale, RoundingMode roundingMode) {
        requireAmount(amount, "amount");
        return amount.setScale(scale, requireMode(roundingMode));
    }

    /** 원 단위(소수 0자리)로 맞춘다. */
    @MoneyCalc
    public static BigDecimal toWon(BigDecimal amount, RoundingMode roundingMode) {
        return round(amount, 0, roundingMode);
    }

    /**
     * {@code unit} 원 단위로 맞춘다. 예: {@code roundToUnit(12_345, 10, DOWN)} → 12,340 (10원 미만 절사).
     *
     * @param unit 1 이상. 10, 100, 1000처럼 쓴다
     */
    @MoneyCalc
    public static BigDecimal roundToUnit(BigDecimal amount, long unit, RoundingMode roundingMode) {
        requireAmount(amount, "amount");
        if (unit < 1) {
            throw new IllegalArgumentException("unit은 1 이상이어야 합니다: " + unit);
        }
        BigDecimal unitValue = BigDecimal.valueOf(unit);
        return amount.divide(unitValue, 0, requireMode(roundingMode)).multiply(unitValue);
    }

    /** 합계. 빈 목록은 0. {@code null} 요소가 있으면 {@link NullPointerException} (빠진 금액을 숨기지 않는다). */
    @MoneyCalc
    public static BigDecimal sum(Collection<BigDecimal> amounts) {
        Objects.requireNonNull(amounts, "amounts");
        BigDecimal total = BigDecimal.ZERO;
        for (BigDecimal amount : amounts) {
            total = total.add(requireAmount(amount, "amounts의 요소"));
        }
        return total;
    }

    /** {@code null}을 0으로 바꾼다. 0으로 봐도 되는 값에만 드러나게 쓴다. */
    public static BigDecimal nullToZero(BigDecimal amount) {
        return amount == null ? BigDecimal.ZERO : amount;
    }

    /**
     * 값이 같은지 비교한다. 자릿수(scale)는 무시한다: {@code 100}과 {@code 100.00}은 같다.
     *
     * <p>{@link BigDecimal#equals}는 자릿수까지 비교해 둘을 다르다고 본다. 금액 비교에는 이 메서드를 쓴다.
     */
    public static boolean isSameAmount(BigDecimal a, BigDecimal b) {
        requireAmount(a, "a");
        requireAmount(b, "b");
        return a.compareTo(b) == 0;
    }

    private static BigDecimal requireAmount(BigDecimal amount, String name) {
        return Objects.requireNonNull(amount, name + "가 null입니다");
    }

    private static RoundingMode requireMode(RoundingMode roundingMode) {
        return Objects.requireNonNull(roundingMode, "roundingMode가 null입니다. 반올림 방식을 명시해야 합니다");
    }
}
