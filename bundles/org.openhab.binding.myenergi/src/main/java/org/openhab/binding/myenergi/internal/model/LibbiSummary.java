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

import com.google.gson.annotations.SerializedName;

/**
 * The {@link LibbiSummary} is a DTO class used to represent a high level summary of a Libbi battery. It's used to
 * deserialize JSON API results.
 *
 * @author Rene Scherer - Initial contribution
 */
@NonNullByDefault
public class LibbiSummary extends BaseSummary {

    @SerializedName("sta")
    @Nullable
    public Integer status;
    @SerializedName("lmo")
    @Nullable
    public String mode; // STOP, BALANCE or DRAIN
    @SerializedName("soc")
    @Nullable
    public Integer stateOfCharge; // in %
    @SerializedName("mbc")
    @Nullable
    public Integer batterySize; // in Wh
    @SerializedName("mic")
    @Nullable
    public Integer inverterSize; // in W
    @SerializedName("pri")
    @Nullable
    public Integer diverterPriority;
    @SerializedName("grd")
    @Nullable
    public Integer gridPower; // in W
    @SerializedName("gen")
    @Nullable
    public Integer generatedPower; // in W
    @SerializedName("div")
    @Nullable
    public Integer divertedPower; // in W
    @SerializedName("frq")
    @Nullable
    public Float supplyFrequency; // in Hz
    @SerializedName("vol")
    @Nullable
    public Float supplyVoltageInTenthVolt;
    @SerializedName("ectp1")
    @Nullable
    public Integer clampPower1; // in W
    @SerializedName("ectp2")
    @Nullable
    public Integer clampPower2; // in W
    @SerializedName("ectp3")
    @Nullable
    public Integer clampPower3; // in W
    @SerializedName("ectp4")
    @Nullable
    public Integer clampPower4; // in W
    @SerializedName("ectp5")
    @Nullable
    public Integer clampPower5; // in W
    @SerializedName("ectp6")
    @Nullable
    public Integer clampPower6; // in W
    @SerializedName("ectt1")
    @Nullable
    public String clampName1;
    @SerializedName("ectt2")
    @Nullable
    public String clampName2;
    @SerializedName("ectt3")
    @Nullable
    public String clampName3;
    @SerializedName("ectt4")
    @Nullable
    public String clampName4;
    @SerializedName("ectt5")
    @Nullable
    public String clampName5;
    @SerializedName("ectt6")
    @Nullable
    public String clampName6;

    @Override
    public String toString() {
        return "LibbiSummary [serialNumber=" + serialNumber + ", dat=" + dat + ", tim=" + tim + ", firmwareVersion="
                + firmwareVersion + "]";
    }
}
