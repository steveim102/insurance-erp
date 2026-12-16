package com.insuranceerp.frmk.core.money;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 금액 계산 메서드 표시. 붙인 메서드는 단위 테스트가 반드시 있어야 한다 (code.md §4 규칙 3, enforcement.md H03).
 *
 * <p>대상: 금액·요율을 받아 금액을 계산하는 메서드. 곱셈·나눗셈·반올림·절사·배분·합산이 들어가면 붙인다. 계산 없이
 * 값을 옮기기만 하는 메서드(조회, 매핑)에는 붙이지 않는다.
 *
 * <p>hook과 ArchUnit이 이 어노테이션으로 금액 계산 메서드를 찾으므로, 실행 시점에도 남긴다(RUNTIME).
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface MoneyCalc {}
