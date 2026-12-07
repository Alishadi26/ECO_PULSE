package com.smarthome.model;

/**
 * An appliance the home must keep running (e.g. fridge, medical device, router).
 * Protected during blackouts and never switched off by Eco Mode.
 */
public class CriticalAppliance extends Appliance {

    public CriticalAppliance() {
        super("CRIT-000", "Critical Appliance", 0.1);
    }

    public CriticalAppliance(String id, String name, double ratedPowerKw) {
        super(id, name, ratedPowerKw);
    }

    @Override
    public boolean isCritical() {
        return true;
    }
}
