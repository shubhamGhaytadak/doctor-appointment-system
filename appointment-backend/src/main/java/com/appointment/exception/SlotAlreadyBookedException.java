package com.appointment.exception;
public class SlotAlreadyBookedException extends RuntimeException {
    private static final long serialVersionUID = 1L;
    public SlotAlreadyBookedException(String m) { super(m); }
}
