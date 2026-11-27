package com.backhaulconnect;

import com.backhaulconnect.account.application.PasswordHasher;
import com.backhaulconnect.account.domain.*;
import com.backhaulconnect.account.infrastructure.AdminBootstrap;
import com.backhaulconnect.shared.application.DomainWrites;
import org.junit.jupiter.api.Test;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AdminBootstrapTest {
    private final jakarta.validation.ValidatorFactory validators=jakarta.validation.Validation.buildDefaultValidatorFactory();
    private final com.backhaulconnect.account.application.AccountValidation validation=new com.backhaulconnect.account.application.AccountValidation(validators.getValidator());
    @org.junit.jupiter.api.AfterEach void closeValidatorFactory(){validators.close();}
    DomainWrites direct() {return new DomainWrites() {public <T>T execute(Supplier<T> mutation){return mutation.get();}};}
    @Test void noCredentialsMeansNoProvisioningAndPartialCredentialsFail() {
        var accounts=mock(AccountRepository.class);var passwords=mock(PasswordHasher.class);
        new AdminBootstrap(accounts,passwords,direct(),validation,"","","Administrator","").run(null);
        verifyNoInteractions(accounts,passwords);
        assertThrows(IllegalStateException.class,()->new AdminBootstrap(accounts,passwords,direct(),validation,"admin@example.invalid","","Administrator","").run(null));
        verifyNoInteractions(accounts,passwords);
    }
    @Test void provisionOnlyEnvironmentAdminAndNeverPromoteExistingCarrier() {
        var accounts=mock(AccountRepository.class);var passwords=mock(PasswordHasher.class);
        when(passwords.hash(anyString())).thenReturn("explicit-unit-hash");
        when(accounts.findByEmail(anyString())).thenReturn(Optional.empty());
        new AdminBootstrap(accounts,passwords,direct(),validation,"admin@example.invalid",UUID.randomUUID().toString(),"Administrator","+66812345678").run(null);
        verify(accounts).save(argThat(user->user.role()==Role.ADMINISTRATOR && user.isActive()));
        reset(accounts);
        var carrier=User.restore(1L,"Synthetic carrier","admin@example.invalid","+66812345678","explicit-unit-hash",AccountStatus.ACTIVE,0,Role.CARRIER);
        when(accounts.findByEmail(anyString())).thenReturn(Optional.of(carrier));
        assertThrows(IllegalStateException.class,()->new AdminBootstrap(accounts,passwords,direct(),validation,"admin@example.invalid",UUID.randomUUID().toString(),"Administrator","+66812345678").run(null));
        verify(accounts,never()).save(any());
    }
    @Test void existingAdminIsNeverReactivatedOrPasswordReset() {
        var accounts=mock(AccountRepository.class);var passwords=mock(PasswordHasher.class);
        when(passwords.hash(anyString())).thenReturn("explicit-unit-hash");
        var admin=User.restore(1L,"Synthetic admin","admin@example.invalid","+66812345678","original-unit-hash",AccountStatus.SUSPENDED,0,Role.ADMINISTRATOR);
        when(accounts.findByEmail(anyString())).thenReturn(Optional.of(admin));
        new AdminBootstrap(accounts,passwords,direct(),validation,"admin@example.invalid",UUID.randomUUID().toString(),"Administrator","+66812345678").run(null);
        assertFalse(admin.isActive());assertEquals("original-unit-hash",admin.passwordHash());verify(accounts,never()).save(any());
    }
}
