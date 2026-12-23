package com.insuranceerp.frmk.data.testapp;

import com.insuranceerp.frmk.data.mapper.BaseMapper;
import com.insuranceerp.frmk.data.mapper.BaseSearchMapper;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface SampleContractMapper
        extends BaseMapper<SampleContract>, BaseSearchMapper<SampleContractReq, SampleContractRes> {}
