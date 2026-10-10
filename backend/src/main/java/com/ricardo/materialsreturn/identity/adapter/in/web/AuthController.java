package com.ricardo.materialsreturn.identity.adapter.in.web;

import java.security.Principal;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
public class AuthController {

    @GetMapping("/csrf")
    public CsrfResponse csrf(CsrfToken csrfToken) {
        return new CsrfResponse(
                csrfToken.getHeaderName(),
                csrfToken.getParameterName(),
                csrfToken.getToken()
        );
    }

    @GetMapping("/me")
    public CurrentUserResponse me(Principal principal) {
        return new CurrentUserResponse(principal.getName());
    }

    public record CsrfResponse(
            String headerName,
            String parameterName,
            String token
    ) {}

    public record CurrentUserResponse(String username) {}
}
