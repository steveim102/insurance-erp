package com.insuranceerp.frmk.web.json;

import java.math.BigDecimal;
import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ser.std.StdSerializer;

/**
 * {@link BigDecimal}을 JSON 문자열로 쓴다: {@code "1250000.10"} (api.md §1.4).
 *
 * <p>JSON 숫자는 JavaScript가 double로 읽어 자릿수·정밀도가 바뀔 수 있다. 지수 표기({@code 1E+3}) 없이 쓰고, 소수 자릿수는
 * 값 그대로 둔다.
 */
public class BigDecimalAsStringSerializer extends StdSerializer<BigDecimal> {

    public BigDecimalAsStringSerializer() {
        super(BigDecimal.class);
    }

    @Override
    public void serialize(BigDecimal value, JsonGenerator gen, SerializationContext context) {
        gen.writeString(value.toPlainString());
    }
}
