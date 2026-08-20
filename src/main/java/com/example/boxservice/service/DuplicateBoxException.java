package com.example.boxservice.service;

public class DuplicateBoxException extends RuntimeException {
    public DuplicateBoxException(String txref) {
        super("A box with txref '" + txref + "' already exists");
    }
}
