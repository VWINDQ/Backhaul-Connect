package com.backhaulconnect.account.infrastructure;

import com.backhaulconnect.shared.web.ApiErrors;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import tools.jackson.databind.json.JsonMapper;
import java.time.*;
import java.util.concurrent.atomic.*;
import static org.junit.jupiter.api.Assertions.*;

class AuthRateLimitTest {
    @Test void rateLimitRejectsOverflowAndResetsAfterMinute() throws Exception {
        var second=new AtomicLong(Instant.parse("2026-12-01T00:00:00Z").getEpochSecond());
        Clock clock=new Clock() {
            public Instant instant(){return Instant.ofEpochSecond(second.get());}
            public ZoneId getZone(){return ZoneOffset.UTC;}
            public Clock withZone(ZoneId zone){return Clock.fixed(instant(),zone);}
        };
        var json=JsonMapper.builder().build();var filter=new AuthRateLimitFilter(2,clock,new ApiErrors(json));var forwarded=new AtomicInteger();
        for(int i=0;i<3;i++) {
            var request=new MockHttpServletRequest("POST","/api/v1/auth/login");request.setRemoteAddr("127.0.0.1");
            var response=new MockHttpServletResponse();filter.doFilter(request,response,(req,res)->forwarded.incrementAndGet());
            if(i==2) {assertEquals(429,response.getStatus());assertEquals("RATE_LIMITED",json.readTree(response.getContentAsString()).get("code").asString());}
        }
        assertEquals(2,forwarded.get());second.addAndGet(61);
        filter.doFilter(new MockHttpServletRequest("POST","/api/v1/auth/login"),new MockHttpServletResponse(),(req,res)->forwarded.incrementAndGet());
        assertEquals(3,forwarded.get());
    }
}
