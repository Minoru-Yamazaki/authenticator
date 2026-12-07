package br.com.authenticator.inbound.controller;

import br.com.authenticator.inbound.dto.response.UserResponse;
import br.com.authenticator.inbound.facade.UserFacade;
import lombok.AllArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@AllArgsConstructor
@RequestMapping("/users")
public class UserController {

    private final UserFacade userFacade;

    @GetMapping("/user")
    public UserResponse me(@AuthenticationPrincipal UUID userId) {
        return userFacade.getCurrentUser(userId);
    }

}
