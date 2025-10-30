package com.ringme.superapp.api.helper;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.interfaces.DecodedJWT;
import com.auth0.jwt.interfaces.JWTVerifier;
import com.ringme.superapp.api.dao.mysql.entity.User;
import com.ringme.superapp.api.dao.mysql.entity.UsersLumicare;
import com.ringme.superapp.api.exception.NotAuthenException;
import com.ringme.superapp.api.service.AuthenticationService;
import com.ringme.superapp.api.service.UserInfoService;
import com.ringme.superapp.api.service.lumicare.LumicareService;
import com.ringme.superapp.api.utils.SecurityUtil;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Enumeration;

@Component
@Log4j2
public class JwtFilter extends OncePerRequestFilter {
    @Autowired
    LumicareService lumicareService;
    @Autowired
    UserInfoService userInfoService;
    @Autowired
    private AuthenticationService authService;

    @Value("${superapp.jwt.secret.key}")
    String jwtKey;

    @Autowired
    @Qualifier("handlerExceptionResolver")
    HandlerExceptionResolver resolver;

    @Override
    protected void doFilterInternal(HttpServletRequest httpServletRequest, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        String authorization = httpServletRequest.getHeader(HttpHeaders.AUTHORIZATION);
        //log.info(httpServletRequest.getServletPath() + " --> Authorization : " + authorization);
        String jwtToken = null;

        if (authorization != null && authorization.startsWith("Bearer ")) {
            try {
                jwtToken = authorization.split(" ")[1].trim();
            } catch (Exception ex) {
                showHeader(httpServletRequest);
                resolver.resolveException(httpServletRequest, response, null, new NotAuthenException(401, "Bearer is invalid"));
                return;
            }
            UserDetails userDetails = null;
            String appName = "";
            try {
                userDetails = SecurityUtil.validateJWT(jwtToken, jwtKey);

                appName = getAppNameFromJwtToken(jwtToken);
                String tokenCli = getTokenFromJwtToken(jwtToken);
                String msisdn = getUserNameFromHttpRequest(jwtToken);

                if("lumicare".equalsIgnoreCase(appName)) {
                    UsersLumicare user = lumicareService.getUserInfoLumicare(msisdn);
                    String token = user.getToken();
                    if (tokenCli == null || token == null || !tokenCli.equals(token)) {
                        log.warn("token on jwtToken lumicare is invalid|tokenCli: {}, token: {}", tokenCli, token);
                        showHeader(httpServletRequest);
                        resolver.resolveException(httpServletRequest, response, null, new NotAuthenException(401, "Bearer lumicare is invalid (logout)"));
                        return;
                    }
                } else {
                    User user = userInfoService.getUserInfo(msisdn);
                    String token = user.getToken();
                    if (tokenCli == null || token == null || !tokenCli.equals(token)) {
                        log.warn("token on jwtToken myLumitel is invalid|tokenCli: {}, token: {}", tokenCli, token);
                        showHeader(httpServletRequest);
                        resolver.resolveException(httpServletRequest, response, null, new NotAuthenException(401, "Bearer myLumitel is invalid (logout)"));
                        return;
                    }
                }
            } catch (JWTVerificationException jwt) {
                resolver.resolveException(httpServletRequest, response, null, new NotAuthenException(403, jwt.getMessage()));
                return;
            }

            RingmeAuthenticationUser usernamePasswordAuthenticationToken
                    = new RingmeAuthenticationUser(userDetails, null, userDetails.getAuthorities());

            usernamePasswordAuthenticationToken.setAppName(appName);

            usernamePasswordAuthenticationToken.setDetails(
                    new WebAuthenticationDetailsSource().buildDetails(httpServletRequest)
            );
            SecurityContextHolder.getContext().setAuthentication(usernamePasswordAuthenticationToken);
            filterChain.doFilter(httpServletRequest, response);
        } else {
            showHeader(httpServletRequest);
            resolver.resolveException(httpServletRequest, response, null, new NotAuthenException(401, "Bearer header not found "));
        }
    }

    private void showHeader(HttpServletRequest httpServletRequest) {
        Enumeration<String> headers = httpServletRequest.getHeaderNames();
        StringBuilder builder = new StringBuilder();
        while (headers.hasMoreElements()) {
            String headerName = headers.nextElement();
            builder.append(headerName).append(": ").append(httpServletRequest.getHeader(headerName)).append(", ");
        }
        log.warn("HEADERS (" + builder + ") ==> Path: " + httpServletRequest.getServletPath());
        //log.info("paramMap: {} ==> Path: {}", httpServletRequest.getParameterMap(), httpServletRequest.getServletPath());
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) throws ServletException {
        String path = request.getServletPath();
        if (path.startsWith("/without-bearer/") ||
                path.startsWith("/mini-app-web-cli/") ||
                path.startsWith("/genotp/") ||
                path.startsWith("/charging-service") ||
                path.startsWith("/ws") ||
                path.startsWith("/actuator/") ||
                path.startsWith("/swagger/") ||
                path.startsWith("/internal/") ||
                path.startsWith("/v3/api-docs") ||
                path.startsWith("/swagger-ui") ||
                path.startsWith("/websocket") ||
                path.startsWith("/game/luckywheel/reload-config") ||
                path.startsWith("/banner/clearCache") ||
                path.startsWith("/homepage/clearCache") ||
                path.startsWith("/clear-cache-homepage-v2") ||
                path.startsWith("/thumbnail/download") ||
                path.startsWith("/gamehtml5/getscore") ||
                path.startsWith("/mission/receive-gift-data") ||
                path.startsWith("/gamehtml5/submitscore")) {
            log.debug(path + " shouldNotFilter: true");
            return true;
        }
        return false;
    }

    private String getTokenFromJwtToken(String jwtToken) {
        try {
            Algorithm algorithm = Algorithm.HMAC256(jwtKey);
            JWTVerifier verifier = JWT.require(algorithm).build();
            DecodedJWT decodedJWT = verifier.verify(jwtToken);

            String data = decodedJWT.getClaim("data").asString();

            String plainText = SecurityUtil.rsaDecrypt(data);

            String[] parts = plainText.split("@@");
            if (parts.length == 3)
                return parts[2];
            else
                return null;
        } catch (Exception e) {
            log.error("Error {}", e.getMessage(), e);
        }
        return null;
    }

    private String getUserNameFromHttpRequest(String jwtToken) {
        Algorithm algorithm = Algorithm.HMAC256(jwtKey);
        JWTVerifier verifier = JWT.require(algorithm).build();
        DecodedJWT decodedJWT = verifier.verify(jwtToken);

        return decodedJWT.getSubject();
    }

    private String getAppNameFromJwtToken(String jwtToken) {
        try {
            Algorithm algorithm = Algorithm.HMAC256(jwtKey);
            JWTVerifier verifier = JWT.require(algorithm).build();
            DecodedJWT decodedJWT = verifier.verify(jwtToken);

            return decodedJWT.getClaim("app").asString();
        } catch (Exception e) {
            log.error("Error {}", e.getMessage(), e);
        }
        return null;
    }
}
