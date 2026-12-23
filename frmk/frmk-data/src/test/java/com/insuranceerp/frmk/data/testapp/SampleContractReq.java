package com.insuranceerp.frmk.data.testapp;

import com.insuranceerp.frmk.core.dto.BasePageReq;

public class SampleContractReq extends BasePageReq {

    /** 대리점 이름 앞부분 */
    private String agntNm;

    public String getAgntNm() {
        return agntNm;
    }

    public void setAgntNm(String agntNm) {
        this.agntNm = agntNm;
    }
}
