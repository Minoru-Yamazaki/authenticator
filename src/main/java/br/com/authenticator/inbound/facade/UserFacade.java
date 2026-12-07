package br.com.authenticator.inbound.facade;

import br.com.authenticator.core.application.usecase.GetCurrentUser;
import br.com.authenticator.inbound.dto.response.UserResponse;
import br.com.authenticator.inbound.mapper.UserMapper;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@AllArgsConstructor
public class UserFacade {

    private final GetCurrentUser getCurrentUser;
    private final UserMapper userMapper;

    public UserResponse getCurrentUser(UUID userId) {
        return userMapper.toResponse(getCurrentUser.execute(userId));
    }

}
