package com.recircle.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class AdminLockTest {
    private static String open(AdminLock lock, String password) {
        var request = new MockHttpServletRequest("GET", "/admin/reviews");
        if (password != null) request.addHeader("X-Admin-Password", password);
        ApiException e = catchThrowableOfType(ApiException.class, () -> lock.preHandle(request, new MockHttpServletResponse(), new Object()));
        return e == null ? "open" : e.code();
    }

    @Test
    void staysClosedWithoutAPasswordOnTheServer() {
        assertThat(open(new AdminLock(""), "")).isEqualTo("ADMIN_OFF");
        assertThat(open(new AdminLock(" "), null)).isEqualTo("ADMIN_OFF");
    }

    @Test
    void opensOnlyForTheRightPassword() {
        AdminLock lock = new AdminLock("다낭 a+b%");
        assertThat(open(lock, null)).isEqualTo("ADMIN_ONLY");
        assertThat(open(lock, "no")).isEqualTo("ADMIN_ONLY");
        assertThat(open(lock, "%")).isEqualTo("ADMIN_ONLY");
        assertThat(open(lock, "%EB%8B%A4%EB%82%AD%20a%2Bb%25")).isEqualTo("open");
    }

    @Test
    void stopsGuessing() {
        AdminLock lock = new AdminLock("right");
        String last = "";
        for (int i = 0; i < 2 * AdminLock.MAX_WRONG + 2; i++) last = open(lock, "wrong"); // even if a minute ends in between
        assertThat(last).isEqualTo("TOO_MANY_TRIES");
        assertThat(open(lock, "right")).isEqualTo("TOO_MANY_TRIES");
    }
}
