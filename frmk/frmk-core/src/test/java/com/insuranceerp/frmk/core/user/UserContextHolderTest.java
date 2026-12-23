package com.insuranceerp.frmk.core.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.insuranceerp.frmk.core.error.BaseErrorCode;
import com.insuranceerp.frmk.core.error.BusinessException;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class UserContextHolderTest {

    @AfterEach
    void clear() {
        UserContextHolder.clear();
    }

    @Test
    void 넣은_사용자를_꺼낸다() {
        UserContextHolder.set(new UserContext("A0011", Set.of("AGENT")));

        assertThat(UserContextHolder.require().userId()).isEqualTo("A0011");
        assertThat(UserContextHolder.requireRole("AGENT").userId()).isEqualTo("A0011");
    }

    @Test
    void 사용자가_없으면_UNAUTHORIZED다() {
        assertThat(UserContextHolder.get()).isEmpty();
        assertThatThrownBy(UserContextHolder::require)
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(BaseErrorCode.UNAUTHORIZED));
    }

    @Test
    void 역할이_없으면_ACCESS_DENIED다() {
        UserContextHolder.set(new UserContext("A0011", Set.of("AGENT")));

        assertThatThrownBy(() -> UserContextHolder.requireRole("MANAGER"))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(BaseErrorCode.ACCESS_DENIED));
    }

    @Test
    void 지우면_비어_있다() {
        UserContextHolder.set(new UserContext("A0011", Set.of()));

        UserContextHolder.clear();

        assertThat(UserContextHolder.get()).isEmpty();
    }
}
