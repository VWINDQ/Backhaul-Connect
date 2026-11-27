package com.backhaulconnect.account.application;

import com.backhaulconnect.shared.domain.Checks;
import com.backhaulconnect.shared.domain.DomainFailure;
import jakarta.validation.Validator;
import jakarta.validation.constraints.Email;
import org.springframework.stereotype.Service;

/** Shared registration/bootstrap syntax checks; domain stays framework independent. */
@Service
public final class AccountValidation {
    private final Validator validator;
    private record EmailCandidate(@Email String email) {}
    public AccountValidation(Validator validator) { this.validator=validator; }
    public String canonicalEmail(String input) {
        String email=Checks.email(input);
        if(!validator.validate(new EmailCandidate(email)).isEmpty())
            throw DomainFailure.invalid("email","Invalid email format");
        return email;
    }
}
