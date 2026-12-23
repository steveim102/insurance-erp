package com.insuranceerp.frmk.core.entity;

import java.time.LocalDateTime;

/**
 * 엔티티의 부모. 업무 테이블의 감사 컬럼 4개와 1:1로 대응한다 (db.md 규칙 1, code.md §3.1).
 *
 * <p>엔티티는 식별자(PK)로 구별되는 업무 대상이다. 테이블 한 행에 대응하고, 감사 컬럼은 그 생애(누가 만들고 바꿨나)를 기록한다. API 요청·응답은
 * 엔티티가 아니라 {@code core.dto}의 DTO로 받는다 (code.md §3.2).
 *
 * <p>JPA {@code @Entity}가 아니다. MyBatis가 SQL로 읽고 쓰며, 지연 로딩·영속성 컨텍스트가 없다.
 *
 * <p>필드 이름은 컬럼 이름(frst_cret_user_id 등)의 camelCase다. 값은 등록·수정 시 frmk가 채운다.
 */
public abstract class BaseEntity {

    /** 최초 생성자 ID (frst_cret_user_id) */
    private String frstCretUserId;

    /** 최초 생성 일시 (frst_cret_dtm) */
    private LocalDateTime frstCretDtm;

    /** 최종 변경자 ID (last_chng_user_id) */
    private String lastChngUserId;

    /** 최종 변경 일시 (last_chng_dtm) */
    private LocalDateTime lastChngDtm;

    public String getFrstCretUserId() {
        return frstCretUserId;
    }

    public void setFrstCretUserId(String frstCretUserId) {
        this.frstCretUserId = frstCretUserId;
    }

    public LocalDateTime getFrstCretDtm() {
        return frstCretDtm;
    }

    public void setFrstCretDtm(LocalDateTime frstCretDtm) {
        this.frstCretDtm = frstCretDtm;
    }

    public String getLastChngUserId() {
        return lastChngUserId;
    }

    public void setLastChngUserId(String lastChngUserId) {
        this.lastChngUserId = lastChngUserId;
    }

    public LocalDateTime getLastChngDtm() {
        return lastChngDtm;
    }

    public void setLastChngDtm(LocalDateTime lastChngDtm) {
        this.lastChngDtm = lastChngDtm;
    }
}
