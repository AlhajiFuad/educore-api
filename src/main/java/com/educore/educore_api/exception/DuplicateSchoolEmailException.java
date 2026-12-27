package com.educore.educore_api.exception;

public class DuplicateSchoolEmailException extends RuntimeException {

    public DuplicateSchoolEmailException(String message) {
        super(message);
    }
}