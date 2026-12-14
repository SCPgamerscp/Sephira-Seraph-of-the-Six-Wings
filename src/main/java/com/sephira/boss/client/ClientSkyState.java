package com.sephira.boss.client;

import net.minecraft.util.Mth;

/**
 * Client-side state for the Golden Sky, Golden Fog, overhead Golden Doors of Guf, and Boss BGM.
 */
public final class ClientSkyState {
    private static boolean serverActive = false;
    private static int phase = 1;
    private static double bossX = 0.0D;
    private static double bossY = 180.0D;
    private static double bossZ = 0.0D;
    private static float pulseIntensity = 0.0f;
    private static float blendFactor = 0.0f;
    private static int ticksSinceUpdate = 999;

    private ClientSkyState() {}

    public static void updateFromServer(boolean active, int newPhase, double x, double y, double z, float pulse) {
        serverActive = active;
        phase = Mth.clamp(newPhase, 1, 3);
        bossX = x;
        bossY = y;
        bossZ = z;
        pulseIntensity = Math.max(pulseIntensity, pulse);
        ticksSinceUpdate = 0;
    }

    public static void tick() {
        ticksSinceUpdate++;
        if (ticksSinceUpdate > 40) {
            serverActive = false;
        }
        float target = serverActive ? 1.0f : 0.0f;
        blendFactor = Mth.lerp(0.06f, blendFactor, target);
        if (blendFactor < 0.004f && !serverActive) {
            blendFactor = 0.0f;
        }
        pulseIntensity = Math.max(0.0f, pulseIntensity - 0.025f);
    }

    public static void reset() {
        serverActive = false;
        blendFactor = 0.0f;
        pulseIntensity = 0.0f;
        ticksSinceUpdate = 999;
    }

    public static boolean isServerActive() {
        return serverActive;
    }

    public static boolean isVisible() {
        return blendFactor > 0.005f;
    }

    public static float getBlendFactor() {
        return blendFactor;
    }

    public static int getPhase() {
        return phase;
    }

    public static double getBossX() {
        return bossX;
    }

    public static double getBossY() {
        return bossY;
    }

    public static double getBossZ() {
        return bossZ;
    }

    public static float getPulseIntensity() {
        return pulseIntensity;
    }
}
