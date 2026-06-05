package com.ajaros.cinema.application;

/** Requested entity does not exist — surfaced as HTTP 404. */
public class NotFoundException extends RuntimeException {
    public NotFoundException(String message) {
        super(message);
    }
}
