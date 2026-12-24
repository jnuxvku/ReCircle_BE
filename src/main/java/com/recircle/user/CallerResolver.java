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
 * Supplies the {@link AppUser} parameter of controller methods.
 *
 * <p>DEMO ONLY: the X-Role header picks one of two shared accounts, so this is not
 * authentication. When the login method is decided, replace the lookup here; the
 * services already check who owns what.
 */
@Component
public class CallerResolver implements HandlerMethodArgumentResolver {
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
        String id = switch (role == null ? "resident" : role) {
            case "resident" -> AppUser.DEMO_RESIDENT;
            case "collector" -> AppUser.DEMO_COLLECTOR;
            default -> throw ApiException.badRequest("INVALID_ROLE", "X-Role must be resident or collector.");
        };
        return users.findById(id).orElseThrow(
                () -> new ApiException(HttpStatus.UNAUTHORIZED, "NO_ACCOUNT", "There is no account for this role."));
    }
}
