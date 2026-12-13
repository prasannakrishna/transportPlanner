package com.bhagwat.scm.transportPlanner.config;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.filter.CorsFilter;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

/** The browser's preflight is answered for the portal's origin, and only for the origins that are listed. */
class CorsConfigTest {
    private MockHttpServletResponse preflight(String origin) throws Exception {
        CorsFilter f = new CorsConfig().corsFilter(List.of("http://localhost:5173", "http://localhost:5174"));
        MockHttpServletRequest req = new MockHttpServletRequest("OPTIONS", "/api/v1/transport/plans");
        req.addHeader("Origin", origin);
        req.addHeader("Access-Control-Request-Method", "GET");
        req.addHeader("Access-Control-Request-Headers", "authorization");
        MockHttpServletResponse res = new MockHttpServletResponse();
        f.doFilter(req, res, new MockFilterChain());
        return res;
    }

    @Test void thePortalOriginIsAllowedWithItsAuthorizationHeader() throws Exception {
        MockHttpServletResponse res = preflight("http://localhost:5173");
        assertEquals(200, res.getStatus());
        assertEquals("http://localhost:5173", res.getHeader("Access-Control-Allow-Origin"));
        assertTrue(res.getHeader("Access-Control-Allow-Headers").toLowerCase().contains("authorization"));
        assertTrue(res.getHeader("Access-Control-Allow-Methods").contains("PATCH"));
    }

    @Test void anOriginThatIsNotListedIsRefused() throws Exception {
        MockHttpServletResponse res = preflight("http://evil.example");
        assertEquals(403, res.getStatus());
        assertNull(res.getHeader("Access-Control-Allow-Origin"));
    }
}
