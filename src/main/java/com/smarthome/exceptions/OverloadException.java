package com.smarthome.exceptions;

// Checked exception thrown when total demand exceeds the grid limit
public class OverloadException extends Exception {
    private final double excessLoadKw;

    public OverloadException(String message, double excessLoadKw) {
        super(message);
        this.excessLoadKw = excessLoadKw;
    }

    public double getExcessLoadKw() {
        return excessLoadKw;
    }
}
