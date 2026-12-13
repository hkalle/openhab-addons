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
 * The {@link LibbiMode} enumerates the operating modes of a Libbi which can be set through the API.
 *
 * @author Rene Scherer - Initial contribution
 */
@NonNullByDefault
public enum LibbiMode {

    STOP(0),
    BALANCE(1),
    DRAIN(5);

    private final int intValue;

    LibbiMode(int intValue) {
        this.intValue = intValue;
    }

    public int getIntValue() {
        return intValue;
    }

    /**
     * Accepts the API names as well as "stopped", "normal" and "export".
     *
     * @return the mode or null if the value is unknown
     */
    public static @Nullable LibbiMode parse(String value) {
        return switch (value.trim().toUpperCase()) {
            case "STOP", "STOPPED" -> STOP;
            case "BALANCE", "NORMAL" -> BALANCE;
            case "DRAIN", "EXPORT" -> DRAIN;
            default -> null;
        };
    }
}
