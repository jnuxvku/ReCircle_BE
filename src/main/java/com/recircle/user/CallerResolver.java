package com.recircle.user;

import com.recircle.common.ApiException;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

/**
 * Supplies the {@link AppUser} parameter of controller methods: the account that belongs to the key in
 * {@code Authorization: Bearer <key>}, in the role named by {@code X-Role}.
 */
@Component
public class CallerResolver implements HandlerMethodArgumentResolver {
    private static final String BEARER = "Bearer ";

    private final UserRepository users;

    CallerResolver(UserRepository users) {
        this.users = users;
    }

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.getParameterType() == AppUser.class;
    }

    @Override
    public AppUser resolveArgument(
            MethodParameter parameter, ModelAndViewContainer mav, NativeWebRequest request, WebDataBinderFactory binder) {
        String role = request.getHeader("X-Role");
        Role wanted = switch (role == null ? "resident" : role) {
            case "resident" -> Role.RESIDENT;
            case "collector" -> Role.COLLECTOR;
            default -> throw ApiException.badRequest("INVALID_ROLE", "X-Role must be resident or collector.");
        };
        String auth = request.getHeader("Authorization");
        if (auth == null || !auth.startsWith(BEARER)) throw noAccount();
        return users.findByKeyHashAndRole(AccountKey.hash(auth.substring(BEARER.length())), wanted).orElseThrow(CallerResolver::noAccount);
    }

    private static ApiException noAccount() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "NO_ACCOUNT", "This key belongs to no account. Create one with POST /accounts.");
    }
}
