package com.rockskay.backend.auth.exception;

import lombok.Getter;

@Getter
public class InvalidTokenException extends RuntimeException{


    public InvalidTokenException(String message) {
        super(message);
    }
}
