package com.codefingers.FaceAuth.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.LOCKED)
public class UserAccountLockedException extends RuntimeException {

    private final int remainingMinutes;

    public UserAccountLockedException(String email, int remainingMinutes) {
        super(String.format("Account locked for email: %s. Try again in %d minutes",
                email, remainingMinutes));
        this.remainingMinutes = remainingMinutes;
    }

    public int getRemainingMinutes() {
        return remainingMinutes;
    }
}