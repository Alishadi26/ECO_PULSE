public abstract class SolarPanel {
    private String panelId;
    private double ratedWattage;
    private double surfaceArea;
    private double baseEfficiency;
    private double tiltAngle;
    private double dustLossPercent;
    protected double temperatureCoefficient;

    public SolarPanel(String panelId, double ratedWattage, double surfaceArea, double baseEfficiency, double tiltAngle, double temperatureCoefficient) {
        this.panelId = panelId;
        this.ratedWattage = ratedWattage;
        this.surfaceArea = surfaceArea;
        this.baseEfficiency = baseEfficiency;
        this.temperatureCoefficient = temperatureCoefficient;
        this.dustLossPercent = 0.0;
        setTiltAngle(tiltAngle);
    }

    public abstract double calculateDCOutputKW(double irradiance, double ambientTemp);
    public abstract String getPanelTechnology();

    public void accumulateDust(double dailyDustRate) {
        if (dailyDustRate > 0) {
            dustLossPercent = dustLossPercent + dailyDustRate;
            if (dustLossPercent > 0.50) {
                dustLossPercent = 0.50;
            }
        }
    }

    public void cleanPanel() {
        dustLossPercent = 0.0;
    }

    public void setTiltAngle(double tiltAngle) {
        if (tiltAngle < 0) {
            this.tiltAngle = 0;
        } else if (tiltAngle > 90) {
            this.tiltAngle = 90;
        } else {
            this.tiltAngle = tiltAngle;
        }
    }

    public String getPanelId() {
        return panelId;
    }

    public double getRatedWattage() {
        return ratedWattage;
    }

    public double getSurfaceArea() {
        return surfaceArea;
    }

    public double getBaseEfficiency() {
        return baseEfficiency;
    }

    public double getTiltAngle() {
        return tiltAngle;
    }

    public double getDustLossPercent() {
        return dustLossPercent;
    }
}
