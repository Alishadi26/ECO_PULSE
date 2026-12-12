package com.smarthome.exceptions;

// Checked exception thrown when battery charge is too low to supply power
public class BatteryDepletedException extends Exception {
    public BatteryDepletedException(String message) {
        super(message);
    }
}
