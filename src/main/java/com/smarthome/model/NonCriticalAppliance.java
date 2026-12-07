package com.smarthome.model;

/**
 * An appliance the home can live without for a while (e.g. AC, washing machine, TV).
 * Auto-disconnected during blackouts and targeted by Eco Mode.
 */
public class NonCriticalAppliance extends Appliance {

    public NonCriticalAppliance() {
        super("NONCRIT-000", "Non-Critical Appliance", 0.1);
    }

    public NonCriticalAppliance(String id, String name, double ratedPowerKw) {
        super(id, name, ratedPowerKw);
    }

    @Override
    public boolean isCritical() {
        return false;
    }
}
