package com.smarthome.model;

/**
 * Abstract home appliance.
 *
 * - extends EnergyDevice       (is-a device: id, name, on/off, date)
 * - implements PowerConsumer   (can consume power)
 * - implements Comparable      (sort by rated power, lightest first)
 * - implements Cloneable       (deep copy, see clone())
 *
 * Abstract because every appliance must say whether it is critical
 * or not, and only the subclasses know that.
 */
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

    // ---------- getters / setters ----------

    public double getRatedPowerKw() {
        return ratedPowerKw;
    }

    public void setRatedPowerKw(double ratedPowerKw) {
        validateRatedPower(ratedPowerKw);
        this.ratedPowerKw = ratedPowerKw;
    }

    /** True when the system (blackout / load shedding) switched it off automatically. */
    public boolean isAutoDisconnected() {
        return autoDisconnected;
    }

    public void setAutoDisconnected(boolean autoDisconnected) {
        this.autoDisconnected = autoDisconnected;
    }

    // ---------- power ----------

    /** Draws its rated power only when switched on and not auto-disconnected. */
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

    /**
     * CriticalAppliance returns true (kept on in a blackout, skipped by Eco Mode).
     * NonCriticalAppliance returns false (cut in a blackout, targeted by Eco Mode).
     */
    public abstract boolean isCritical();

    // ---------- Comparable ----------

    /** Ascending by rated power, so after Collections.sort() the heaviest is last. */
    @Override
    public int compareTo(Appliance other) {
        return Double.compare(this.ratedPowerKw, other.ratedPowerKw);
    }

    // ---------- Cloneable (deep copy) ----------

    /**
     * super.clone() makes a shallow copy: primitives are copied, but the
     * Date field would still point to the SAME Date object as the original.
     * We then give the copy its own new Date (deep copy), so changing the
     * clone never changes the original.
     */
    @Override
    public Object clone() {
        try {
            Appliance copy = (Appliance) super.clone();
            // getDateAdded() returns a new Date and setDateAdded() stores
            // another new Date, so the copy gets its own independent object.
            copy.setDateAdded(this.getDateAdded());
            return copy;
        } catch (CloneNotSupportedException e) {
            // Cannot happen: Appliance implements Cloneable.
            throw new AssertionError("Appliance should be cloneable", e);
        }
    }

    // ---------- validation ----------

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
