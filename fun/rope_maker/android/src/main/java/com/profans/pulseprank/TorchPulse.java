package com.profans.pulseprank;

import android.content.Context;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.os.Build;
import android.os.Handler;
import android.os.SystemClock;

final class TorchPulse {
    private static final long FLASH_INTERVAL_MS = 550;
    private static final long FLASH_DURATION_MS = 80;
    private static long nextFlashAt;

    private final CameraManager camera;
    private final Handler handler;
    private final String rearFlash;
    private final boolean supportsDimming;
    private final Runnable flashAgain = this::repeat;
    private final Runnable switchOff = this::extinguish;
    private boolean available;
    private boolean externalTorch;
    private boolean litByApp;
    private int offRetries;

    private final CameraManager.TorchCallback torchCallback = new CameraManager.TorchCallback() {
        @Override
        public void onTorchModeUnavailable(String id) {
            if (!id.equals(rearFlash)) return;
            available = false;
            externalTorch = false;
            litByApp = false;
        }

        @Override
        public void onTorchModeChanged(String id, boolean enabled) {
            if (!id.equals(rearFlash)) return;
            available = true;
            externalTorch = enabled && !litByApp;
            if (!enabled) litByApp = false;
        }
    };

    TorchPulse(Context context, Handler handler) {
        this.handler = handler;
        camera = context.getSystemService(CameraManager.class);
        String flashId = null;
        boolean dimming = false;
        if (camera != null) {
            try {
                for (String id : camera.getCameraIdList()) {
                    CameraCharacteristics info = camera.getCameraCharacteristics(id);
                    if (!Integer.valueOf(CameraCharacteristics.LENS_FACING_BACK)
                            .equals(info.get(CameraCharacteristics.LENS_FACING))
                            || !Boolean.TRUE.equals(info.get(CameraCharacteristics.FLASH_INFO_AVAILABLE))) {
                        continue;
                    }
                    flashId = id;
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        Integer max = info.get(CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL);
                        dimming = max != null && max > 1;
                    }
                    break;
                }
            } catch (CameraAccessException | IllegalArgumentException | SecurityException ignored) {
                // Hardware access does not affect the sound, vibration, or display.
            }
        }
        rearFlash = flashId;
        supportsDimming = dimming;
        if (rearFlash != null) camera.registerTorchCallback(torchCallback, handler);
    }

    boolean hasRearFlash() {
        return rearFlash != null;
    }

    void start() {
        if (!hasRearFlash()) return;
        handler.removeCallbacks(flashAgain);
        repeat();
    }

    void preview() {
        if (hasRearFlash()) flash();
    }

    void finishTap() {
        handler.removeCallbacks(flashAgain);
    }

    void stop() {
        handler.removeCallbacks(flashAgain);
        extinguish();
    }

    void close() {
        stop();
        if (hasRearFlash()) camera.unregisterTorchCallback(torchCallback);
    }

    private void repeat() {
        flash();
        long now = SystemClock.uptimeMillis();
        handler.postAtTime(flashAgain, nextFlashAt > now ? nextFlashAt : now + FLASH_INTERVAL_MS);
    }

    private void flash() {
        if (!available || litByApp || externalTorch || SystemClock.uptimeMillis() < nextFlashAt) {
            return;
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && supportsDimming) {
                camera.turnOnTorchWithStrengthLevel(rearFlash, 1);
            } else {
                camera.setTorchMode(rearFlash, true);
            }
            litByApp = true;
            offRetries = 0;
            nextFlashAt = SystemClock.uptimeMillis() + FLASH_INTERVAL_MS;
            handler.postDelayed(switchOff, FLASH_DURATION_MS);
        } catch (CameraAccessException | IllegalArgumentException | SecurityException ignored) {
            // The camera or flashlight may be busy or restricted by the system.
        }
    }

    private void extinguish() {
        handler.removeCallbacks(switchOff);
        if (!litByApp) return;
        try {
            camera.setTorchMode(rearFlash, false);
            litByApp = false;
        } catch (CameraAccessException error) {
            if (offRetries++ < 3) handler.postDelayed(switchOff, FLASH_DURATION_MS);
        } catch (IllegalArgumentException | SecurityException ignored) {
            litByApp = false;
        }
    }
}
