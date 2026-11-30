package edu.itc.shop.security;

import org.aopalliance.intercept.MethodInvocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.ProviderNotFoundException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.event.AbstractAuthenticationFailureEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.security.authorization.event.AuthorizationDeniedEvent;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * Writes security events to the logger named SECURITY. The request id (rid) comes from the MDC via
 * the log pattern. Never logs a password, a token or a hash: only the username and the exception class.
 */
@Component
public class SecurityEventLogger {

    private static final Logger log = LoggerFactory.getLogger("SECURITY");

    @EventListener
    public void onSuccess(AuthenticationSuccessEvent e) {
        Authentication auth = e.getAuthentication();
        if (auth instanceof UsernamePasswordAuthenticationToken) {
            log.info("login.ok user={} type={}", auth.getName(), auth.getClass().getSimpleName());
        } else {
            // every Bearer request is an "authentication" too: keep it out of the INFO log
            log.debug("token.ok user={}", auth.getName());
        }
    }

    @EventListener
    public void onFailure(AbstractAuthenticationFailureEvent e) {
        if (e.getException() instanceof ProviderNotFoundException) {
            return;   // internal: a manager without a provider for this token type delegated to the next one
        }
        Authentication auth = e.getAuthentication();
        String reason = e.getException().getClass().getSimpleName();
        if (auth instanceof UsernamePasswordAuthenticationToken) {
            log.warn("login.failed user={} reason={}", auth.getName(), reason);
        } else {
            // for a Bearer token getName() IS the raw token: never write it to the log
            log.warn("token.rejected reason={}", reason);
        }
    }

    @EventListener
    public void onDenied(AuthorizationDeniedEvent<?> e) {
        Authentication auth = e.getAuthentication().get();
        if (auth == null || auth instanceof AnonymousAuthenticationToken) {
            return;              // anonymous -> it becomes a 401, not an access-denied incident
        }
        log.warn("access.denied user={} object={}", auth.getName(), describe(e.getSource()));
    }

    /** "OrderService.ship(1)" for method security, "POST /api/orders/1/ship" for URL rules. */
    static String describe(Object source) {
        if (source instanceof MethodInvocation mi) {
            String args = Arrays.stream(mi.getArguments()).map(String::valueOf).collect(Collectors.joining(","));
            return mi.getMethod().getDeclaringClass().getSimpleName() + "." + mi.getMethod().getName() + "(" + args + ")";
        }
        if (source instanceof HttpServletRequest req) {
            return req.getMethod() + " " + req.getRequestURI();
        }
        return String.valueOf(source);
    }
}
