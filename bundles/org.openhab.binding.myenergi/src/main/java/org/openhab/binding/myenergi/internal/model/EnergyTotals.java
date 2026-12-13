/*
 * Copyright (c) 2010-2025 Contributors to the openHAB project
 *
 * See the NOTICE file(s) distributed with this work for additional
 * information.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * http://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.openhab.binding.myenergi.internal.model;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.jdt.annotation.NonNullByDefault;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/**
 * The {@link EnergyTotals} sums up the slots of the energy history of a device.
 *
 * @author Rene Scherer - Initial contribution
 */
@NonNullByDefault
public class EnergyTotals {

    private static final double WATT_SECONDS_PER_KILOWATT_HOUR = 3_600_000.0;

    private final Map<String, Long> wattSeconds = new HashMap<>();

    public EnergyTotals(JsonArray slots) {
        for (JsonElement slot : slots) {
            if (slot instanceof JsonObject values) {
                for (Map.Entry<String, JsonElement> value : values.entrySet()) {
                    JsonElement number = value.getValue();
                    if (number.isJsonPrimitive() && number.getAsJsonPrimitive().isNumber()) {
                        wattSeconds.merge(value.getKey(), number.getAsLong(), Long::sum);
                    }
                }
            }
        }
    }

    /**
     * @return the sum of the given history values in kWh, missing values count as zero
     */
    public double getKiloWattHours(List<String> keys) {
        long sum = 0;
        for (String key : keys) {
            sum += wattSeconds.getOrDefault(key, 0L);
        }
        return sum / WATT_SECONDS_PER_KILOWATT_HOUR;
    }
}
