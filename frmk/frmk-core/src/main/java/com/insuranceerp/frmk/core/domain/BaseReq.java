package com.insuranceerp.frmk.core.domain;

/**
 * 등록·수정·비페이징 조회 요청의 부모 (code.md §3.1).
 *
 * <p>{@code requestUserId}는 클라이언트가 보내는 값이 아니다. frmk-web이 인증된 사용자 정보로 채우고,
 * 요청 본문에 같은 이름의 값이 와도 덮어쓴다. 서비스는 이 값을 감사 컬럼(생성자·변경자)에 쓴다.
 */
public abstract class BaseReq {

    /** 요청자 ID */
    private String requestUserId;

    public String getRequestUserId() {
        return requestUserId;
    }

    public void setRequestUserId(String requestUserId) {
        this.requestUserId = requestUserId;
    }
}
