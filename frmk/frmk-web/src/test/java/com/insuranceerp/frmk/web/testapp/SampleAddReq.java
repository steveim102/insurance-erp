package com.insuranceerp.frmk.web.testapp;

import com.insuranceerp.frmk.core.domain.BaseReq;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public class SampleAddReq extends BaseReq {

    @NotBlank
    private String name;

    @NotNull
    private BigDecimal amount;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }
}
