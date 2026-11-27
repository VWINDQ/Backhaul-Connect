package com.backhaulconnect;

import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class UtcPersistenceIT extends PublicMatchingSupport {
    @Test void TC08_isoUtcDatesPersistUnderThaiBuddhistLocaleAndNonUtcTimezone() throws Exception {
        var previousLocale=Locale.getDefault();var previousZone=TimeZone.getDefault();
        try {
            Locale.setDefault(Locale.forLanguageTag("th-TH"));TimeZone.setDefault(TimeZone.getTimeZone("Asia/Bangkok"));
            clock.set(Instant.parse("2026-12-01T00:00:00.123456Z"));var s=scenario();
            assertEquals("2026-12-10 01:00:00.000000",jdbc.queryForObject("SELECT DATE_FORMAT(departure_at,'%Y-%m-%d %H:%i:%s.%f') FROM backhaul_trips WHERE id=?",String.class,s.trip()));
            assertEquals("2026-12-10 04:00:00.000000",jdbc.queryForObject("SELECT DATE_FORMAT(latest_pickup_at,'%Y-%m-%d %H:%i:%s.%f') FROM shipment_requests WHERE id=?",String.class,s.request()));
            assertEquals("2026-12-01 00:00:00.123456",jdbc.queryForObject("SELECT DATE_FORMAT(created_at,'%Y-%m-%d %H:%i:%s.%f') FROM vehicles WHERE id=?",String.class,s.vehicle()));
            String id=publicSubmit(s,publicQuote(s));
            for(String command:List.of("accept","pickup","start-delivery","deliver"))expect(200,call("POST","/api/v1/bookings/"+id+"/"+command,Map.of(),s.carrier()));
            var raw=jdbc.queryForObject("SELECT delivered_at FROM bookings WHERE id=?",LocalDateTime.class,id);
            assertEquals(clock.instant(),raw.toInstant(ZoneOffset.UTC));
            assertEquals(clock.instant(),bookings.findById(Long.parseLong(id)).orElseThrow().deliveredAt());
            assertEquals("2026-12-01 00:00:00.123456",jdbc.queryForObject("SELECT DATE_FORMAT(occurred_at,'%Y-%m-%d %H:%i:%s.%f') FROM booking_status_events WHERE booking_id=? ORDER BY id DESC LIMIT 1",String.class,id));
        } finally {Locale.setDefault(previousLocale);TimeZone.setDefault(previousZone);}
    }
}
