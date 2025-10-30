package com.ringme.superapp.api.exception;

import com.auth0.jwt.exceptions.JWTDecodeException;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.exceptions.TokenExpiredException;
import com.ringme.superapp.api.dto.ResponseDto;
import lombok.extern.log4j.Log4j2;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import javax.servlet.http.HttpServletRequest;
import java.io.IOException;

@Log4j2
@RestControllerAdvice
public class MyExceptionHandler {

    @ExceptionHandler(
            value = {IOException.class,
                    RuntimeException.class})  // Có thể bắt nhiều loại exception
    public ResponseEntity<?> handleExceptionA(HttpServletRequest request,Exception e) {

        log.error(e.getMessage() + " " + request.getRequestURI() + " User-Agent: " + request.getHeader("User-Agent"), e);
        ResponseDto response = ResponseDto.builder()
                .code("404")
//                .message(e.getMessage())
                .message("Not Found")
                .build();
        return ResponseEntity.status(404).body(response);
    }

    @ExceptionHandler(
            value = {NotAuthenException.class,
                    InsufficientAuthenticationException.class,
                    JWTDecodeException.class,
                    JWTVerificationException.class,
                    TokenExpiredException.class, ReengNotAuthorizedException.class})
    public ResponseEntity<?> handleExceptionB(HttpServletRequest request, Exception e) {
        log.error(e.getMessage() + " " + request.getRequestURI() + " User-Agent: " + request.getHeader("User-Agent"));
        ResponseDto response = ResponseDto.builder()
                .code("403")
//                .message(e.getMessage())
                .message("Forbidden")
                .build();
        return ResponseEntity.status(403).body(response);
    }
    @ExceptionHandler(
            value = {IllegalArgumentException.class,
                    MissingServletRequestParameterException.class})  // Có thể bắt nhiều loại exception
    public ResponseEntity<?> handleExceptionC(HttpServletRequest request,Exception e) {

        log.error(e.getMessage() + " " + request.getRequestURI() + " User-Agent: " + request.getHeader("User-Agent"), e);
        ResponseDto response = ResponseDto.builder()
                .code("400")
//                .message(e.getMessage())
                .message("Bad Request")
                .build();
        return ResponseEntity.status(400).body(response);
    }
    @ExceptionHandler(Exception.class)
    public ResponseEntity<?> handleUnwantedException(HttpServletRequest request,Exception e) {
        log.error(e.getMessage() + " " + request.getRequestURI() + " User-Agent: " + request.getHeader("User-Agent"), e);
        ResponseDto response = ResponseDto.builder()
                .code("500")
                .message("INTERNAL ERROR")
                .build();
        return ResponseEntity.status(500).body(response);
    }
}
