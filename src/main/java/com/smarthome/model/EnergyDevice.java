package com.smarthome.model;

import java.util.Date;
import java.util.Objects;

/**
 * Abstract base blueprint for every on-premise energy device
 * (solar panel, battery bank, appliances).
 *
 * Abstract: a generic "EnergyDevice" makes no sense on its own, so
 * {@code new EnergyDevice()} is not allowed. Each subclass decides
 * how much power it currently produces or consumes.
 *
 * Encapsulation: all fields are private and only change through
 * validated setters. The Date is copied in and out (defensive copy)
 * because java.util.Date is mutable.
 */
public abstract class EnergyDevice {

    private String id;
    private String name;
    private boolean active;
    private Date dateAdded;

    public EnergyDevice() {
        this("DEV-000", "Unnamed Device");
    }

    public EnergyDevice(String id, String name) {
        this(id, name, false);
    }

    protected EnergyDevice(String id, String name, boolean active) {
        setId(id);
        setName(name);
        this.active = active;
        this.dateAdded = new Date();
    }

    // ---------- on / off ----------

    public void turnOn() {
        active = true;
    }

    public void turnOff() {
        active = false;
    }

    public boolean isActive() {
        return active;
    }

    // ---------- getters / setters ----------

    public String getId() {
        return id;
    }

    public void setId(String id) {
        validateText(id, "id");
        this.id = id.trim();
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        validateText(name, "name");
        this.name = name.trim();
    }

    /** Returns a copy so callers can't change our date from outside. */
    public Date getDateAdded() {
        return new Date(dateAdded.getTime());
    }

    /** Stores a copy so later changes to the caller's Date don't affect us. */
    public void setDateAdded(Date dateAdded) {
        if (dateAdded == null) {
            throw new IllegalArgumentException("dateAdded cannot be null");
        }
        this.dateAdded = new Date(dateAdded.getTime());
    }

    /** Power this device is producing or consuming right now, in kW. */
    public abstract double getCurrentPowerKw();

    // ---------- validation ----------

    private void validateText(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(fieldName + " cannot be null or empty");
        }
    }

    // ---------- Object overrides ----------

    @Override
    public String toString() {
        return getClass().getSimpleName()
                + "[id=" + id
                + ", name=" + name
                + ", active=" + active
                + ", dateAdded=" + dateAdded + "]";
    }

    /** Two devices are equal when they are the same type and have the same id. */
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        EnergyDevice other = (EnergyDevice) o;
        return id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
