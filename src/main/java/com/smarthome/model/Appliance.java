package com.smarthome.model;

public abstract class Appliance extends EnergyDevice
        implements PowerConsumer, Comparable<Appliance>, Cloneable {
    private static final double MAX_RATED_POWER_KW = 1000.0;

    private double ratedPowerKw;
    private boolean autoDisconnected;

    public Appliance() {
        this("APP-000", "Unnamed Appliance", 0.1);
    }

    public Appliance(String id, String name, double ratedPowerKw) {
        super(id, name);
        setRatedPowerKw(ratedPowerKw);
        this.autoDisconnected = false;
    }

    public double getRatedPowerKw() {
        return ratedPowerKw;
    }

    public void setRatedPowerKw(double ratedPowerKw) {
        validateRatedPower(ratedPowerKw);
        this.ratedPowerKw = ratedPowerKw;
    }

    public boolean isAutoDisconnected() {
        return autoDisconnected;
    }

    public void setAutoDisconnected(boolean autoDisconnected) {
        this.autoDisconnected = autoDisconnected;
    }

    @Override
    public double consumePowerKw() {
        if (isActive() && !autoDisconnected) {
            return ratedPowerKw;
        }
        return 0.0;
    }

    @Override
    public double getCurrentPowerKw() {
        return consumePowerKw();
    }

    public abstract boolean isCritical();

    @Override
    public int compareTo(Appliance other) {
        return Double.compare(this.ratedPowerKw, other.ratedPowerKw);
    }

    @Override
    public Object clone() {
        try {
            Appliance copy = (Appliance) super.clone();
            copy.setDateAdded(this.getDateAdded());
            return copy;
        } catch (CloneNotSupportedException e) {
            throw new AssertionError("Appliance should be cloneable", e);
        }
    }

    private void validateRatedPower(double powerKw) {
        if (Double.isNaN(powerKw) || powerKw <= 0 || powerKw > MAX_RATED_POWER_KW) {
            throw new IllegalArgumentException(
                    "ratedPowerKw must be > 0 and <= " + MAX_RATED_POWER_KW + " kW, got " + powerKw);
        }
    }

    @Override
    public String toString() {
        return getClass().getSimpleName()
                + "[id=" + getId()
                + ", name=" + getName()
                + ", ratedPowerKw=" + ratedPowerKw
                + ", active=" + isActive()
                + ", autoDisconnected=" + autoDisconnected
                + ", critical=" + isCritical() + "]";
    }
}
