package com.codefingers.FaceAuth.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.UNAUTHORIZED)
public class InvalidPasswordException extends RuntimeException {

    public InvalidPasswordException() {
        super("Invalid password provided");
    }

    public InvalidPasswordException(String message) {
        super(message);
    }
}
