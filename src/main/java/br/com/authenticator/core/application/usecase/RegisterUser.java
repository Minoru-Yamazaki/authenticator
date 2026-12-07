package br.com.authenticator.core.application.usecase;

import br.com.authenticator.core.application.port.inbound.RegisterUserCommand;
import br.com.authenticator.core.application.port.outbound.PasswordEncoder;
import br.com.authenticator.core.application.port.outbound.UserRepository;
import br.com.authenticator.core.domain.entity.User;
import br.com.authenticator.core.domain.enums.Role;
import br.com.authenticator.core.domain.exceptions.DomainException;
import br.com.authenticator.core.domain.valueobject.Email;
import br.com.authenticator.core.domain.valueobject.PasswordHash;
import lombok.AllArgsConstructor;

import java.util.EnumSet;

/**
 * Caso de uso: cadastro público de usuário.
 * Sempre atribui a role USER — cadastros com ADMIN devem ser feitos por endpoints restritos.
 */
@AllArgsConstructor
public class RegisterUser {

    private static final int MIN_PASSWORD_LENGTH = 8;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public User execute(RegisterUserCommand command) {
        Email email = Email.of(command.email());

        if (userRepository.existsByEmail(email)) {
            throw DomainException.emailAlreadyInUse();
        }

        validatePassword(command.password());

        PasswordHash hash = PasswordHash.of(passwordEncoder.encode(command.password()));

        User user = User.builder()
                .name(command.name())
                .email(email)
                .passwordHash(hash)
                .roles(EnumSet.of(Role.USER))
                .build();

        return userRepository.save(user);
    }

    private void validatePassword(String password) {
        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            throw DomainException.passwordPolicyViolation(
                    "Password must be at least " + MIN_PASSWORD_LENGTH + " characters.");
        }
        boolean hasUpper = password.chars().anyMatch(Character::isUpperCase);
        boolean hasDigit = password.chars().anyMatch(Character::isDigit);
        if (!hasUpper || !hasDigit) {
            throw DomainException.passwordPolicyViolation(
                    "Password must contain at least one uppercase letter and one digit.");
        }
    }

}
