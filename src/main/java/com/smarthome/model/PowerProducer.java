package com.smarthome.model;

public interface PowerProducer {
    double generatePowerKw(int hour, String weather);

}
