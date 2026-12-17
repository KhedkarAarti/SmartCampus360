package com.smartcampus.backend.auth.exception;

import org.springframework.security.core.AuthenticationException;

public class RoleMismatchException extends AuthenticationException {
    private static final long serialVersionUID = 1L;

    public RoleMismatchException() {
        super("Selected role does not match this account. Please choose the role assigned to your account.");
    }
}
