package com.insuranceerp.frmk.data.testapp;

import com.insuranceerp.frmk.core.entity.BaseEntity;

public class SampleContract extends BaseEntity {

    private String cntrNo;
    private String agntId;

    public SampleContract() {}

    public SampleContract(String cntrNo, String agntId) {
        this.cntrNo = cntrNo;
        this.agntId = agntId;
    }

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
}
