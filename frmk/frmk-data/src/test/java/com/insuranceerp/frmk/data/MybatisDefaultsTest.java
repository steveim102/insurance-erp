package com.insuranceerp.frmk.data;

import static org.assertj.core.api.Assertions.assertThat;

import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.Test;

class MybatisDefaultsTest {

    @Test
    void 설정에서_정한_timeout은_바꾸지_않는다() {
        Configuration configuration = new Configuration();
        configuration.setDefaultStatementTimeout(600);

        new MybatisDefaults().customize(configuration);

        assertThat(configuration.getDefaultStatementTimeout()).isEqualTo(600);
    }
}
