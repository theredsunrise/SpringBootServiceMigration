package com.example.servicea.auth.application.exception;

public class TooManyLoginsException extends RuntimeException {

    public TooManyLoginsException(int count) {
        super("Too many logins for " + count + " for a user.");
    }
}
