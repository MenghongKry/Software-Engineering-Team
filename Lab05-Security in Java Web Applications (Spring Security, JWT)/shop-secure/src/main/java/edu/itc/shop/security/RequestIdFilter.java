package edu.itc.shop.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Gives every request an id: taken from the X-Request-Id header when it looks safe, otherwise a new
 * random one. It is put into the MDC under "rid" (the log pattern prints %X{rid}) and echoed back in
 * the response, so a client error report can be matched to the server log lines.
 *
 * <p>Deliberately NOT a @Component: it is added to the security filter chains with
 * addFilterBefore(...), and a @Component filter would be registered a second time by Boot.
 */
public class RequestIdFilter extends OncePerRequestFilter {

    public static final String HEADER = "X-Request-Id";
    public static final String MDC_KEY = "rid";

    /** Only short ids of letters, digits and dashes: a client cannot inject newlines into our logs. */
    private static final Pattern SAFE = Pattern.compile("[A-Za-z0-9-]{1,64}");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String incoming = request.getHeader(HEADER);
        String rid = (incoming != null && SAFE.matcher(incoming).matches())
                ? incoming
                : UUID.randomUUID().toString().substring(0, 8);
        MDC.put(MDC_KEY, rid);
        response.setHeader(HEADER, rid);
        try {
            chain.doFilter(request, response);
        } finally {
            MDC.remove(MDC_KEY);       // threads are pooled: never leak an id into the next request
        }
    }
}
