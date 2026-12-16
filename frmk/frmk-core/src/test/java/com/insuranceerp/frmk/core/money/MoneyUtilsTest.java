package com.insuranceerp.frmk.core.money;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class MoneyUtilsTest {

    private static BigDecimal bd(String value) {
        return new BigDecimal(value);
    }

    @Nested
    @DisplayName("multiply")
    class Multiply {

        @ParameterizedTest(name = "{0} × {1} → {2}자리 {3} = {4}")
        @CsvSource({
            "1234567, 0.035, 0, DOWN,      43209",
            "1234567, 0.035, 0, HALF_UP,   43210",
            "1234567, 0.035, 2, HALF_UP,   43209.85",
            "1234567, 0.035, 2, HALF_EVEN, 43209.84",
            "1234567, 0.035, 0, UP,        43210",
            "-1000,   0.0333, 0, DOWN,     -33",
            "-1000,   0.0333, 0, FLOOR,    -34"
        })
        void 곱한_뒤_지정한_자리와_방식으로_맞춘다(String a, String b, int scale, RoundingMode mode, String expected) {
            assertThat(MoneyUtils.multiply(bd(a), bd(b), scale, mode)).isEqualTo(bd(expected));
        }

        @Test
        void 반올림_방식이_null이면_실패한다() {
            assertThatThrownBy(() -> MoneyUtils.multiply(bd("100"), bd("0.1"), 0, null))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessageContaining("반올림 방식");
        }

        @Test
        void 금액이_null이면_실패한다() {
            assertThatThrownBy(() -> MoneyUtils.multiply(null, bd("0.1"), 0, RoundingMode.DOWN))
                    .isInstanceOf(NullPointerException.class);
        }
    }

    @Nested
    @DisplayName("divide")
    class Divide {

        @ParameterizedTest(name = "{0} ÷ {1} → {2}자리 {3} = {4}")
        @CsvSource({
            "10000, 3, 0, DOWN,    3333",
            "10000, 3, 2, HALF_UP, 3333.33",
            "20000, 3, 0, HALF_UP, 6667",
            "20000, 3, 0, DOWN,    6666"
        })
        void 무한소수도_지정한_자리에서_끊는다(String a, String b, int scale, RoundingMode mode, String expected) {
            assertThat(MoneyUtils.divide(bd(a), bd(b), scale, mode)).isEqualTo(bd(expected));
        }

        @Test
        void 영으로_나누면_실패한다() {
            assertThatThrownBy(() -> MoneyUtils.divide(bd("100"), BigDecimal.ZERO, 0, RoundingMode.DOWN))
                    .isInstanceOf(ArithmeticException.class);
        }
    }

    @Nested
    @DisplayName("round / toWon")
    class Round {

        @Test
        void 문자열로_만든_값은_double_오차_없이_반올림된다() {
            // double 1.005는 1.00499...라 HALF_UP으로도 1.00이 된다. 문자열로 받으면 1.01이다.
            assertThat(MoneyUtils.round(bd("1.005"), 2, RoundingMode.HALF_UP)).isEqualTo(bd("1.01"));
        }

        @ParameterizedTest(name = "{0} {1} → {2}")
        @CsvSource({
            "1234.5, HALF_UP, 1235",
            "1234.5, HALF_EVEN, 1234",
            "1234.5, DOWN,    1234",
            "1234.1, UP,      1235",
            "1234,   DOWN,    1234"
        })
        void 원_단위로_맞춘다(String amount, RoundingMode mode, String expected) {
            assertThat(MoneyUtils.toWon(bd(amount), mode)).isEqualTo(bd(expected));
        }
    }

    @Nested
    @DisplayName("roundToUnit")
    class RoundToUnit {

        @ParameterizedTest(name = "{0}을 {1}원 단위 {2} = {3}")
        @CsvSource({
            "12345,    10,   DOWN,    12340",
            "12345,    10,   HALF_UP, 12350",
            "12345,    1000, DOWN,    12000",
            "12345.67, 10,   DOWN,    12340",
            "12340,    10,   UP,      12340",
            "-12345,   10,   DOWN,    -12340",
            "-12345,   10,   FLOOR,   -12350"
        })
        void 지정한_원_단위로_맞춘다(String amount, long unit, RoundingMode mode, String expected) {
            assertThat(MoneyUtils.roundToUnit(bd(amount), unit, mode)).isEqualTo(bd(expected));
        }

        @ParameterizedTest
        @ValueSource(longs = {0, -10})
        void 단위가_1보다_작으면_실패한다(long unit) {
            assertThatThrownBy(() -> MoneyUtils.roundToUnit(bd("100"), unit, RoundingMode.DOWN))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("sum")
    class Sum {

        @Test
        void 합계를_구한다() {
            assertThat(MoneyUtils.sum(List.of(bd("100"), bd("200.50"), bd("300"))))
                    .isEqualTo(bd("600.50"));
        }

        @Test
        void 빈_목록은_0이다() {
            assertThat(MoneyUtils.sum(List.of())).isEqualTo(BigDecimal.ZERO);
        }

        @Test
        void null_요소가_있으면_실패한다() {
            List<BigDecimal> amounts = new ArrayList<>(Arrays.asList(bd("100"), null));
            assertThatThrownBy(() -> MoneyUtils.sum(amounts)).isInstanceOf(NullPointerException.class);
        }
    }

    @Test
    void nullToZero는_null만_0으로_바꾼다() {
        assertThat(MoneyUtils.nullToZero(null)).isEqualTo(BigDecimal.ZERO);
        assertThat(MoneyUtils.nullToZero(bd("5"))).isEqualTo(bd("5"));
    }

    @Test
    void isSameAmount는_자릿수가_달라도_같은_값이면_true다() {
        assertThat(bd("100").equals(bd("100.00"))).isFalse();
        assertThat(MoneyUtils.isSameAmount(bd("100"), bd("100.00"))).isTrue();
        assertThat(MoneyUtils.isSameAmount(bd("100"), bd("100.01"))).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {"multiply", "divide", "round", "toWon", "roundToUnit", "sum"})
    void 계산_메서드에는_MoneyCalc가_붙어_있다(String methodName) {
        assertThat(Arrays.stream(MoneyUtils.class.getMethods())
                        .filter(m -> m.getName().equals(methodName)))
                .isNotEmpty()
                .allMatch(m -> m.isAnnotationPresent(MoneyCalc.class));
    }
}
