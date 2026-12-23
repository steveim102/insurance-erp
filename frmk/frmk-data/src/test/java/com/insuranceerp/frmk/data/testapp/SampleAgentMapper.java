package com.insuranceerp.frmk.data.testapp;

import com.insuranceerp.frmk.data.mapper.BaseMapper;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface SampleAgentMapper extends BaseMapper<SampleAgent> {

    /** BaseMapper의 default 메서드를 다시 선언해 XML의 한 문장 SQL을 쓴다 */
    @Override
    int insertList(List<SampleAgent> agents);

    int updateName(@Param("agent") SampleAgent agent, @Param("reason") String reason);

    /** 없는 테이블을 조회한다. 제약 위반이 아닌 DB 오류는 바꾸지 않는지 본다 */
    int selectBroken();
}
