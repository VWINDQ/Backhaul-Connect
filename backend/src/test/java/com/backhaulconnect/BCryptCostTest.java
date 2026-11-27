package com.backhaulconnect;

import com.backhaulconnect.account.infrastructure.BCryptHasher;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;
import java.nio.file.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class BCryptCostTest {
    @Test void NFR06_cost10MeasuredWithoutRecordingCredentials() throws Exception {
        var hasher=new BCryptHasher();String password=UUID.randomUUID().toString();
        hasher.hash(password);var samples=new ArrayList<Long>();var hashes=new HashSet<String>();
        for(int i=0;i<6;i++) {
            long start=System.nanoTime();String hash=hasher.hash(password);samples.add(System.nanoTime()-start);
            assertTrue(hash.startsWith("$2a$10$") || hash.startsWith("$2b$10$"));hashes.add(hash);
        }
        assertEquals(6,hashes.size());String hash=hashes.iterator().next();
        assertTrue(hasher.matches(password,hash));assertFalse(hasher.matches(UUID.randomUUID().toString(),hash));
        var report=Map.of("cost",10,"samplesNanos",samples,"jdk",System.getProperty("java.version"),"architecture",System.getProperty("os.arch"),
                "availableProcessors",Runtime.getRuntime().availableProcessors(),"scope","Six local component samples after one warmup; not API p95 or a load benchmark");
        Files.writeString(Path.of("target/bcrypt-cost.json"),JsonMapper.builder().build().writeValueAsString(report));
    }
}
