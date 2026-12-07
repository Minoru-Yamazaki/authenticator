package br.com.authenticator.inbound.mapper;

import br.com.authenticator.core.application.port.inbound.LoginCommand;
import br.com.authenticator.core.application.port.inbound.LogoutCommand;
import br.com.authenticator.core.application.port.inbound.RefreshTokenCommand;
import br.com.authenticator.core.application.port.inbound.RegisterUserCommand;
import br.com.authenticator.core.application.port.inbound.TokenResult;
import br.com.authenticator.inbound.dto.request.LoginRequest;
import br.com.authenticator.inbound.dto.request.LogoutRequest;
import br.com.authenticator.inbound.dto.request.RefreshRequest;
import br.com.authenticator.inbound.dto.request.RegisterRequest;
import br.com.authenticator.inbound.dto.response.TokenResponse;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface AuthMapper {

    RegisterUserCommand toCommand(RegisterRequest request);

    LoginCommand toCommand(LoginRequest request);

    RefreshTokenCommand toCommand(RefreshRequest request);

    LogoutCommand toCommand(LogoutRequest request);

    TokenResponse toResponse(TokenResult result);

}
