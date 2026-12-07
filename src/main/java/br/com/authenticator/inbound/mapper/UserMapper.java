package br.com.authenticator.inbound.mapper;

import br.com.authenticator.core.application.port.inbound.UserResult;
import br.com.authenticator.core.domain.entity.User;
import br.com.authenticator.inbound.dto.response.UserResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface UserMapper {

    /** User (domínio) → UserResult (porta inbound). */
    @Mapping(source = "email.value", target = "email")
    UserResult toResult(User user);

    /** UserResult (porta inbound) → UserResponse (DTO HTTP). */
    UserResponse toResponse(UserResult result);

    /** User (domínio) → UserResponse (DTO HTTP) direto, sem intermediário. */
    @Mapping(source = "email.value", target = "email")
    UserResponse toResponse(User user);

}
