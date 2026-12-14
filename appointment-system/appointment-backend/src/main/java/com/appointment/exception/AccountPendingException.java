package com.appointment.exception;
public class AccountPendingException extends RuntimeException {
    private static final long serialVersionUID = 1L;
    public AccountPendingException(String m) { super(m); }
}
