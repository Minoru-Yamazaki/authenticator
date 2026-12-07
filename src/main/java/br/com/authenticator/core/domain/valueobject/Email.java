package br.com.authenticator.core.domain.valueobject;

import br.com.authenticator.core.domain.exceptions.DomainException;
import jakarta.persistence.Embeddable;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.Locale;
import java.util.regex.Pattern;

@Getter
@Embeddable
@NoArgsConstructor
@EqualsAndHashCode
public class Email {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private String value;

    private Email(String raw) {
        if (raw == null || raw.isBlank()) {
            throw DomainException.invalidEmailFormat();
        }
        String normalized = raw.trim().toLowerCase(Locale.ROOT);
        if (!EMAIL_PATTERN.matcher(normalized).matches()) {
            throw DomainException.invalidEmailFormat();
        }
        this.value = normalized;
    }

    public static Email of(String raw) {
        return new Email(raw);
    }

    @Override
    public String toString() {
        return value;
    }

}
