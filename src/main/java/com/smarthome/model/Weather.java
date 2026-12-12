package com.smarthome.model;

public final class Weather {
    public static final String SUNNY = "SUNNY";
    public static final String CLOUDY = "CLOUDY";
    public static final String RAINY = "RAINY";
    public static final double SUNNY_MULTIPLIER = 1.0;
    public static final double CLOUDY_MULTIPLIER = 0.45;
    public static final double RAINY_MULTIPLIER = 0.15;

    private Weather(){}

    public static double getMultiplier(String weather){
        if(weather == null){throw new IllegalArgumentException("Invalid weather: " + weather);}
        switch (weather){
            case SUNNY:
                return SUNNY_MULTIPLIER;
            case CLOUDY:
                return CLOUDY_MULTIPLIER;
            case RAINY:
                return RAINY_MULTIPLIER;
            default:
                throw new IllegalArgumentException("Invalid weather: " + weather);
        }
    }

    public static String getDisplayName(String weather){
        if(weather == null){throw new IllegalArgumentException("Invalid weather: " + weather);}
        switch (weather){
            case SUNNY:
                return "Sunny";
            case CLOUDY:
                return "Cloudy";
            case RAINY:
                return "Rainy";
            default:
                throw new IllegalArgumentException("Invalid weather: " + weather);
        }
    }

    public static boolean isValid(String weather){
        return SUNNY.equals(weather) || CLOUDY.equals(weather) || RAINY.equals(weather);
    }

    public static String[] values(){
        return new String[]{SUNNY,CLOUDY,RAINY};
    }
}
