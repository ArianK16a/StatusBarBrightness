/*
 * SPDX-FileCopyrightText: The Android Open Source Project
 * SPDX-License-Identifier: Apache-2.0
 */

package io.github.ariank16a.statusbarbrightness;

/**
 * Hybrid log gamma curve from BrightnessUtils in SettingsLib, so that a drag feels the same as
 * the brightness slider. The gamma side ranges from 0 to 1.
 */
final class GammaCurve {

    private static final float R = 0.5f;
    private static final float A = 0.17883277f;
    private static final float B = 0.28466892f;
    private static final float C = 0.55991073f;

    private GammaCurve() {}

    static float toLinear(float gamma, float min, float max) {
        double value = gamma <= R ? Math.pow(gamma / R, 2) : Math.exp((gamma - C) / A) + B;
        // HLG is normalized to [0, 12]
        double normalized = Math.clamp(value, 0.0, 12.0) / 12;
        return (float) (min + (max - min) * normalized);
    }

    static float fromLinear(float linear, float min, float max) {
        if (max <= min) {
            return 0f;
        }
        double value = Math.clamp((linear - min) / (max - min), 0f, 1f) * 12.0;
        double gamma = value <= 1 ? Math.sqrt(value) * R : A * Math.log(value - B) + C;
        return (float) Math.clamp(gamma, 0.0, 1.0);
    }
}
