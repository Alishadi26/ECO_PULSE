package com.smarthome.model;

/**
 * "Can-do" contract for anything in the home that draws power.
 * An interface (not a class) because consuming power is a capability,
 * not an "is-a" identity.
 */
public interface PowerConsumer {

    /** @return the power this consumer is drawing right now, in kW. */
    double consumePowerKw();
}
