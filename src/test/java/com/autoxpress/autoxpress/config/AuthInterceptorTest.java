package com.autoxpress.autoxpress.config;

import com.autoxpress.autoxpress.model.User;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;

import static org.assertj.core.api.Assertions.assertThat;

class AuthInterceptorTest {

    private final SessionAuthInterceptor interceptor = new SessionAuthInterceptor();

    private final User user = new User(1, "admin", "System Admin", "Admin");

    // Builds a fake request for a path; a null user means "not logged in"
    private MockHttpServletRequest request(String path, User user) {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", path);
        if (user != null) {
            MockHttpSession session = new MockHttpSession();
            session.setAttribute("user", user);
            request.setSession(session);
        }
        return request;
    }

    @Test
    void loggedOutVisitorIsSentToTheLoginPage() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();

        boolean allowed = interceptor.preHandle(request("/dashboard", null), response, new Object());

        assertThat(allowed).isFalse();
        assertThat(response.getRedirectedUrl()).isEqualTo("/login");
    }

    @Test
    void loggedOutApiCallGetsA401() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();

        boolean allowed = interceptor.preHandle(
                request("/api/dashboard/charts", null), response, new Object());

        assertThat(allowed).isFalse();
        assertThat(response.getStatus()).isEqualTo(401);
    }

    @Test
    void loggedInUserCanOpenAProtectedPage() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();

        boolean allowed = interceptor.preHandle(request("/dashboard", user), response, new Object());

        assertThat(allowed).isTrue();
    }
}
