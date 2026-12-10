package com.smarthome.model;

import java.util.Date;
import java.util.Objects;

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

    public void turnOn() {
        active = true;
    }

    public void turnOff() {
        active = false;
    }

    public boolean isActive() {
        return active;
    }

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

    public Date getDateAdded() {
        return new Date(dateAdded.getTime());
    }

    public void setDateAdded(Date dateAdded) {
        if (dateAdded == null) {
            throw new IllegalArgumentException("dateAdded cannot be null");
        }
        this.dateAdded = new Date(dateAdded.getTime());
    }

    public abstract double getCurrentPowerKw();

    private void validateText(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(fieldName + " cannot be null or empty");
        }
    }

    @Override
    public String toString() {
        return getClass().getSimpleName()
                + "[id=" + id
                + ", name=" + name
                + ", active=" + active
                + ", dateAdded=" + dateAdded + "]";
    }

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
