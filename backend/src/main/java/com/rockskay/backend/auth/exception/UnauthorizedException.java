package com.rockskay.backend.auth.exception;

import lombok.Getter;

@Getter
public class UnauthorizedException extends RuntimeException{


    public UnauthorizedException(String message) {
        super(message);
    }
}
