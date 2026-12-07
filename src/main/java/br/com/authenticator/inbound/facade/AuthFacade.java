package br.com.authenticator.inbound.facade;

import br.com.authenticator.core.application.port.inbound.TokenResult;
import br.com.authenticator.core.application.usecase.Login;
import br.com.authenticator.core.application.usecase.Logout;
import br.com.authenticator.core.application.usecase.RefreshTokenUseCase;
import br.com.authenticator.core.application.usecase.RegisterUser;
import br.com.authenticator.core.domain.entity.User;
import br.com.authenticator.inbound.dto.request.LoginRequest;
import br.com.authenticator.inbound.dto.request.LogoutRequest;
import br.com.authenticator.inbound.dto.request.RefreshRequest;
import br.com.authenticator.inbound.dto.request.RegisterRequest;
import br.com.authenticator.inbound.dto.response.TokenResponse;
import br.com.authenticator.inbound.dto.response.UserResponse;
import br.com.authenticator.inbound.mapper.AuthMapper;
import br.com.authenticator.inbound.mapper.UserMapper;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@AllArgsConstructor
public class AuthFacade {

    private final RegisterUser registerUser;
    private final Login login;
    private final RefreshTokenUseCase refreshTokenUseCase;
    private final Logout logout;

    private final AuthMapper authMapper;
    private final UserMapper userMapper;

    public UserResponse register(RegisterRequest request) {
        var user = registerUser.execute(authMapper.toCommand(request));
        return userMapper.toResponse(user);
    }

    public TokenResponse login(LoginRequest request) {
        var token = login.execute(authMapper.toCommand(request));
        return authMapper.toResponse(token);
    }

    public TokenResponse refresh(RefreshRequest request) {
        var token = refreshTokenUseCase.execute(authMapper.toCommand(request));
        return authMapper.toResponse(token);
    }

    public void logout(LogoutRequest request) {
        logout.execute(authMapper.toCommand(request));
    }

}
