package me.jumanji144.jvmtp.gui;

import me.jumanji144.jvmtp.config.Configuration;

final class TrialDetection {
    


    private static final boolean TRIAL = TrialDetection.detect();

    


    private TrialDetection() {
    }

    


    static boolean isTrial() {
        return TRIAL;
    }

    


    private static boolean detect() {
        if (Boolean.getBoolean("jvmtp.gui.simulateTrial")) {
            return true;
        }
        try {
            Configuration configuration = Configuration.builder().set("obfuscation.enable", true).build();
            return !configuration.obfuscationEnabled();
        }
        catch (Throwable exception) {
            return false;
        }
    }
}
