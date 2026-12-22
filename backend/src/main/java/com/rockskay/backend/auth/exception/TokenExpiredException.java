package com.rockskay.backend.auth.exception;

import lombok.Getter;

@Getter
public class TokenExpiredException extends RuntimeException{


    public TokenExpiredException(String message) {
        super(message);
    }
}
