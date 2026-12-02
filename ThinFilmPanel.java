public class ThinFilmPanel extends SolarPanel {

    public ThinFilmPanel(String panelId, double ratedWattage, double surfaceArea, double tiltAngle) {
        super(panelId, ratedWattage, surfaceArea, 0.12, tiltAngle, -0.0020);
    }

    @Override
    public double calculateDCOutputKW(double irradiance, double ambientTemp) {
        if (irradiance <= 0) {
            return 0.0;
        }

        double ratedKW = getRatedWattage() / 1000.0;
        double sunlightRatio = irradiance / 1000.0;
        double cleanFactor = 1.0 - getDustLossPercent();

        double outputKW = ratedKW * sunlightRatio * cleanFactor;

        if (ambientTemp > 25.0) {
            outputKW = outputKW * 0.98;
        }

        if (irradiance >= 50 && irradiance <= 300) {
            outputKW = outputKW * 1.05;
        }

        return outputKW;
    }

    @Override
    public String getPanelTechnology() {
        return "Thin-Film";
    }
}
