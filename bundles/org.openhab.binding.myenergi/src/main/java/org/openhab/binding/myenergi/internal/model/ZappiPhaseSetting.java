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

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;

/**
 * The {@link ZappiPhaseSetting} enumerates the phase settings of a three phase Zappi.
 *
 * @author Rene Scherer - Initial contribution
 */
@NonNullByDefault
public enum ZappiPhaseSetting {

    SINGLE_PHASE(0),
    THREE_PHASE(1),
    AUTO(2);

    private final int intValue;

    ZappiPhaseSetting(int intValue) {
        this.intValue = intValue;
    }

    public int getIntValue() {
        return intValue;
    }

    /**
     * Accepts the enum names as well as "1", "3" and "auto".
     *
     * @return the phase setting or null if the value is unknown
     */
    public static @Nullable ZappiPhaseSetting parse(String value) {
        return switch (value.trim().toUpperCase()) {
            case "1", "SINGLE_PHASE" -> SINGLE_PHASE;
            case "3", "THREE_PHASE" -> THREE_PHASE;
            case "AUTO" -> AUTO;
            default -> null;
        };
    }
}
