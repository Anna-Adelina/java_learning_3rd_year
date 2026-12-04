package com.booktracker.booktracker.batch;

public class InvalidRowException extends RuntimeException {

    private final int lineNumber;
    private final String reason;

    public InvalidRowException(int lineNumber, String reason) {
        super("line " + lineNumber + ": " + reason);
        this.lineNumber = lineNumber;
        this.reason = reason;
    }

    public int getLineNumber() {
        return lineNumber;
    }

    public String getReason() {
        return reason;
    }
}