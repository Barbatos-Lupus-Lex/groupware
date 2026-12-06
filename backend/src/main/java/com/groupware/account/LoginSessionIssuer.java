package com.groupware.account;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextHolderStrategy;
import org.springframework.security.web.authentication.session.ChangeSessionIdAuthenticationStrategy;
import org.springframework.security.web.authentication.session.CompositeSessionAuthenticationStrategy;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfAuthenticationStrategy;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
class LoginSessionIssuer {
    private final SecurityContextHolderStrategy securityContextHolderStrategy = SecurityContextHolder.getContextHolderStrategy();
    private final SecurityContextRepository securityContextRepository;
    private final SessionAuthenticationStrategy sessionAuthenticationStrategy;


    LoginSessionIssuer(SecurityContextRepository securityContextRepository, CsrfTokenRepository csrfTokenRepository) {
        this.securityContextRepository = securityContextRepository;
        // 로그인하면 지난 CSRF 토큰을 지운다. 새 토큰은 로그인 응답이 아니라 다음 GET 응답에서 받는다((토큰-나)).
        // Spring의 SPA용 처리기를 넣지 않은 것은 윗줄 때문이다.
        this.sessionAuthenticationStrategy = new CompositeSessionAuthenticationStrategy(
                List.of(
                        new ChangeSessionIdAuthenticationStrategy(),
                        new CsrfAuthenticationStrategy(csrfTokenRepository)
                )
        );
    }

    void issue(AuthenticatedAccount authenticatedAccount,
               HttpServletRequest request,
               HttpServletResponse response
               ) {
        Authentication authentication =
                UsernamePasswordAuthenticationToken.authenticated(authenticatedAccount, null, List.of()); //비밀번호 확인은 이미 LoginService가 끝냈음 그래서 issue는 결과물을 만드는 단계부터 시작함
        sessionAuthenticationStrategy.onAuthentication(authentication, request, response);
        SecurityContext securityContext = securityContextHolderStrategy.createEmptyContext();
        securityContext.setAuthentication(authentication);

        securityContextHolderStrategy.setContext(securityContext);
        securityContextRepository.saveContext(securityContext, request, response);
    }
}
