package com.insuranceerp.frmk.data.testapp;

import com.insuranceerp.frmk.core.entity.BaseEntity;

public class SampleAgent extends BaseEntity {

    private String agntId;
    private String agntNm;

    public SampleAgent() {}

    public SampleAgent(String agntId, String agntNm) {
        this.agntId = agntId;
        this.agntNm = agntNm;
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
