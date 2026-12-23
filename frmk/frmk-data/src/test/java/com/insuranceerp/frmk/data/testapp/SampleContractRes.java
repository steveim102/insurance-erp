package com.insuranceerp.frmk.data.testapp;

/** 계약과 대리점을 조인한 조회 결과 */
public class SampleContractRes {

    private String cntrNo;
    private String agntId;
    private String agntNm;

    public String getCntrNo() {
        return cntrNo;
    }

    public void setCntrNo(String cntrNo) {
        this.cntrNo = cntrNo;
    }

    public String getAgntId() {
        return agntId;
    }

    public void setAgntId(String agntId) {
        this.agntId = agntId;
    }

    public String getAgntNm() {
        return agntNm;
    }

    public void setAgntNm(String agntNm) {
        this.agntNm = agntNm;
    }
}
