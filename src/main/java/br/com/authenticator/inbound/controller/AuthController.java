package br.com.authenticator.inbound.controller;

import br.com.authenticator.inbound.dto.request.LoginRequest;
import br.com.authenticator.inbound.dto.request.LogoutRequest;
import br.com.authenticator.inbound.dto.request.RefreshRequest;
import br.com.authenticator.inbound.dto.request.RegisterRequest;
import br.com.authenticator.inbound.dto.response.TokenResponse;
import br.com.authenticator.inbound.dto.response.UserResponse;
import br.com.authenticator.inbound.facade.AuthFacade;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@AllArgsConstructor
@RequestMapping("/auth")
public class AuthController {

    private final AuthFacade authFacade;

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(@Valid @RequestBody RegisterRequest request) {
        return authFacade.register(request);
    }

    @PostMapping("/login")
    public TokenResponse login(@Valid @RequestBody LoginRequest request) {
        return authFacade.login(request);
    }

    @PostMapping("/refresh")
    public TokenResponse refresh(@Valid @RequestBody RefreshRequest request) {
        return authFacade.refresh(request);
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@Valid @RequestBody LogoutRequest request) {
        authFacade.logout(request);
    }

}
