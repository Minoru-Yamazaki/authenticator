package br.com.authenticator.core.domain.valueobject;

import br.com.authenticator.core.domain.exceptions.DomainException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

class EmailTest {

    @Test
    void validEmail_createsNormalizedObject() {
        Email email = Email.of("User@Example.COM");
        assertThat(email.getValue()).isEqualTo("user@example.com");
    }

    @Test
    void missingAtSign_throws() {
        assertThatThrownBy(() -> Email.of("invalido"))
                .isInstanceOf(DomainException.class);
    }

    @Test
    void missingDomain_throws() {
        assertThatThrownBy(() -> Email.of("user@"))
                .isInstanceOf(DomainException.class);
    }

    @Test
    void missingLocal_throws() {
        assertThatThrownBy(() -> Email.of("@domain.com"))
                .isInstanceOf(DomainException.class);
    }

    @Test
    void blank_throws() {
        assertThatThrownBy(() -> Email.of("  "))
                .isInstanceOf(DomainException.class);
    }

    @Test
    void nullValue_throws() {
        assertThatThrownBy(() -> Email.of(null))
                .isInstanceOf(DomainException.class);
    }

    @Test
    void minimalValidFormat_passes() {
        assertThatCode(() -> Email.of("a@b.c")).doesNotThrowAnyException();
    }

}
