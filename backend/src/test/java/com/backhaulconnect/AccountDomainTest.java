package com.backhaulconnect;

import com.backhaulconnect.account.domain.*;
import com.backhaulconnect.shared.domain.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import java.time.*;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

class AccountDomainTest {
    User user(Role role) { return User.restore(1L,"Synthetic user","TEST@example.invalid","081-234-5678","explicit-unit-hash",AccountStatus.ACTIVE,0,role); }
    @Test void RD01_roleHierarchyImplementsExistingCapabilityMatrix() {
        for(Role role:Role.values()) {
            User user=user(role); assertEquals(role,user.role()); assertTrue(user.allows(Permission.PROFILE));
            for(Permission permission:Permission.values()) {
                boolean expected=switch(role) {
                    case CARRIER -> Set.of(Permission.PROFILE,Permission.MANAGE_VEHICLES,Permission.MANAGE_TRIPS,Permission.REVIEW_BOOKING,Permission.CANCEL_BOOKING,Permission.TRACK_SHIPMENT,Permission.UPDATE_SHIPMENT,Permission.VIEW_OWN_IMPACT).contains(permission);
                    case SHIPPER -> Set.of(Permission.PROFILE,Permission.MANAGE_REQUESTS,Permission.SUBMIT_BOOKING,Permission.CANCEL_BOOKING,Permission.TRACK_SHIPMENT,Permission.VIEW_OWN_IMPACT).contains(permission);
                    case ADMINISTRATOR -> Set.of(Permission.PROFILE,Permission.ADMINISTER_ACCOUNTS,Permission.MONITOR_OPERATIONS,Permission.VIEW_SYSTEM_IMPACT).contains(permission);
                };
                assertEquals(expected,user.allows(permission));
                if(expected) assertDoesNotThrow(()->user.requirePermission(permission));
                else assertEquals("FORBIDDEN",assertThrows(DomainFailure.class,()->user.requirePermission(permission)).code());
            }
        }
    }
    @Test void AC11_profileAndAccountInvariantsAreEncapsulated() {
        var user=user(Role.CARRIER); user.updateProfile(" Updated ","+44 1234-567890");
        assertEquals("Updated",user.name());assertEquals("+441234567890",user.phone());assertEquals("test@example.invalid",user.email());
        assertEquals(1L,user.id());assertEquals(0,user.rowVersion());assertEquals("explicit-unit-hash",user.passwordHash());
        user.suspend();assertFalse(user.isActive());assertEquals(AccountStatus.SUSPENDED,user.status());
        assertEquals("UNAUTHENTICATED",assertThrows(DomainFailure.class,()->user.requirePermission(Permission.PROFILE)).code());
        user.reactivate();assertTrue(user.isActive());user.requireActive();
    }
    @Test void invalidPersistenceIdentityCannotConstructAccount() {
        assertThrows(IllegalArgumentException.class,()->User.restore(0L,"a","a@example.invalid","+66812345678","hash",AccountStatus.ACTIVE,0,Role.CARRIER));
        assertThrows(IllegalArgumentException.class,()->User.restore(1L,"a","a@example.invalid","+66812345678","hash",AccountStatus.ACTIVE,-1,Role.CARRIER));
        assertThrows(IllegalArgumentException.class,()->User.restore(1L,"a","a@example.invalid","+66812345678","hash",null,0,Role.CARRIER));
    }
    @ParameterizedTest @NullAndEmptySource @ValueSource(strings={" ","a@b","a@@b.invalid","a b@example.invalid",".a@example.invalid","a..b@example.invalid"})
    void AC01_emailInputValidation(String input) {assertThrows(DomainFailure.class,()->Checks.email(input));}
    @ParameterizedTest @NullAndEmptySource @ValueSource(strings={"+012345678","12345678","+66812345678 ext1","08a1234567","+1"})
    void TC08_phoneInvalid(String input) {assertThrows(DomainFailure.class,()->Checks.phone(input));}
    @Test void TC08_phoneAndTextNormalization() {
        assertEquals("+66812345678",Checks.phone("(081) 234-5678"));assertEquals("+6621234567",Checks.phone("02-123-4567"));
        assertEquals("+66812345678",Checks.phone("+66812345678"));assertEquals("x",Checks.text(" x ","name",1));
        var error=assertThrows(DomainFailure.class,()->Checks.text("xx","name",1));assertEquals("name",error.field());
        assertEquals("VALIDATION_ERROR",error.code());assertThrows(DomainFailure.class,()->Checks.text(null,"name",1));
        assertThrows(DomainFailure.class,()->Checks.text(" ","name",1));
    }
    @Test void TC08_passwordCodePointsAndBcryptByteLimit() {
        Checks.password("12345678");Checks.password("ก".repeat(8));
        assertThrows(DomainFailure.class,()->Checks.password(null));assertThrows(DomainFailure.class,()->Checks.password("short"));
        assertThrows(DomainFailure.class,()->Checks.password("ก".repeat(25)));
    }
    @Test void TC09_versionsAndIdsStrictAndBounded() {
        assertEquals(Long.MAX_VALUE,Checks.identifier(Long.toString(Long.MAX_VALUE),"id",false));
        assertEquals(0,Checks.identifier("0","rowVersion",true));assertEquals(1,Checks.identifier("1","id",false));
        for(String bad:new String[]{"0","-1","01","1.0","1e2","9223372036854775808"}) assertThrows(DomainFailure.class,()->Checks.identifier(bad,"id",false));
        assertThrows(DomainFailure.class,()->Checks.identifier(null,"id",false));
        Checks.version(2,2);assertEquals("VERSION_CONFLICT",assertThrows(DomainFailure.class,()->Checks.version(1,2)).code());
    }
    @Test void TC02_inputDecimalsRejectScaleOverflowAndNoncanonicalSyntax() {
        assertEquals("1.200",Checks.decimal("1.2","weight",12,3,false).toPlainString());
        assertEquals("0.00",Checks.decimal("0","money",14,2,true).toPlainString());
        for(String bad:new String[]{"0","-1","01","1e2","1.0000","1000000000"}) assertThrows(DomainFailure.class,()->Checks.decimal(bad,"weight",12,3,false));
        assertThrows(DomainFailure.class,()->Checks.decimal(null,"weight",12,3,false));
    }
    @Test void TC10_offsetConversionMicrosecondsAndClock() {
        assertEquals(Instant.parse("2026-12-10T01:00:00.123456Z"),Checks.timestamp("2026-12-10T08:00:00.123456+07:00","time"));
        assertEquals(Instant.parse("2026-01-01T00:00:00.123456Z"),Checks.now(Clock.fixed(Instant.parse("2026-01-01T00:00:00.123456789Z"),ZoneOffset.UTC)));
        for(String bad:new String[]{"2026-02-30T00:00:00Z","2026-01-01T00:00:00","2026-01-01T00:00:00.1234567Z","2026-01-01T00:00:60Z","0001-01-01T00:00:00Z"}) assertThrows(DomainFailure.class,()->Checks.timestamp(bad,"time"));
        assertThrows(DomainFailure.class,()->Checks.timestamp(null,"time"));
    }
}
