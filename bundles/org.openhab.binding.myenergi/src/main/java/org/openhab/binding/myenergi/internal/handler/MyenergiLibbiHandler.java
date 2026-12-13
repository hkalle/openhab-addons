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
package org.openhab.binding.myenergi.internal.handler;

import static org.openhab.binding.myenergi.internal.MyenergiBindingConstants.*;
import static org.openhab.core.library.unit.Units.HERTZ;
import static org.openhab.core.library.unit.Units.KILOWATT_HOUR;
import static org.openhab.core.library.unit.Units.VOLT;
import static org.openhab.core.library.unit.Units.WATT;

import java.util.Collection;
import java.util.Collections;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;
import org.openhab.binding.myenergi.internal.exception.ApiException;
import org.openhab.binding.myenergi.internal.exception.RecordNotFoundException;
import org.openhab.binding.myenergi.internal.model.LibbiMode;
import org.openhab.binding.myenergi.internal.model.LibbiSummary;
import org.openhab.core.library.types.DecimalType;
import org.openhab.core.thing.ChannelUID;
import org.openhab.core.thing.Thing;
import org.openhab.core.thing.binding.ThingHandlerService;
import org.openhab.core.types.Command;
import org.openhab.core.types.RefreshType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The {@link MyenergiLibbiHandler} is responsible for handling things created to represent Libbi batteries.
 *
 * @author Rene Scherer - Initial contribution
 */
@NonNullByDefault
public class MyenergiLibbiHandler extends MyenergiBaseDeviceHandler {

    private final Logger logger = LoggerFactory.getLogger(MyenergiLibbiHandler.class);

    public MyenergiLibbiHandler(Thing thing) {
        super(thing);
    }

    @Override
    public Collection<Class<? extends ThingHandlerService>> getServices() {
        return Collections.singleton(MyenergiLibbiActions.class);
    }

    @Override
    public void handleCommand(ChannelUID channelUID, Command command) {
        if (command instanceof RefreshType) {
            updateThingCache.getValue();
        } else if (LIBBI_CHANNEL_OPERATING_MODE.equals(channelUID.getId())) {
            setOperatingMode(command.toString());
        } else if (LIBBI_CHANNEL_DIVERTER_PRIORITY.equals(channelUID.getId())
                && command instanceof DecimalType number) {
            setPriority(number.intValue());
        }
    }

    @Override
    protected @Nullable String getHistoryPrefix() {
        return "L";
    }

    void setOperatingMode(String value) {
        LibbiMode mode = LibbiMode.parse(value);
        MyenergiBridgeHandler bh = getBridgeHandler();
        if (mode == null || bh == null) {
            logger.warn("Couldn't set operating mode '{}'", value);
            return;
        }
        try {
            bh.setLibbiMode(serialNumber, mode);
        } catch (ApiException e) {
            logger.warn("Couldn't set operating mode - {}", e.getMessage());
        }
    }

    void setPriority(int priority) {
        MyenergiBridgeHandler bh = getBridgeHandler();
        if (priority < 1 || bh == null) {
            logger.warn("Couldn't set priority {}", priority);
            return;
        }
        try {
            bh.setLibbiPriority(serialNumber, priority);
        } catch (ApiException e) {
            logger.warn("Couldn't set priority - {}", e.getMessage());
        }
    }

    @Override
    protected void updateThing() {
        MyenergiBridgeHandler bh = getBridgeHandler();
        if (bh == null) {
            logger.warn("No bridge handler available");
            return;
        }
        try {
            LibbiSummary device = bh.getData().getLibbiBySerialNumber(serialNumber);
            updateDateTimeState(LIBBI_CHANNEL_LAST_UPDATED_TIME, device.getLastUpdateTime());
            updateFrequencyState(LIBBI_CHANNEL_SUPPLY_FREQUENCY, device.supplyFrequency, HERTZ);
            updateStringState(LIBBI_CHANNEL_OPERATING_MODE, device.mode);
            updateStringState(LIBBI_CHANNEL_STATUS, device.status);
            updatePercentageState(LIBBI_CHANNEL_STATE_OF_CHARGE, device.stateOfCharge);
            updatePowerState(LIBBI_CHANNEL_INVERTER_SIZE, device.inverterSize, WATT);
            updateIntegerState(LIBBI_CHANNEL_DIVERTER_PRIORITY, device.diverterPriority);
            updatePowerState(LIBBI_CHANNEL_GRID_POWER, device.gridPower, WATT);
            updatePowerState(LIBBI_CHANNEL_GENERATED_POWER, device.generatedPower, WATT);
            updatePowerState(LIBBI_CHANNEL_DIVERTED_POWER, device.divertedPower, WATT);
            updateStringState(LIBBI_CHANNEL_CLAMP_NAME_1, device.clampName1);
            updatePowerState(LIBBI_CHANNEL_CLAMP_POWER_1, device.clampPower1, WATT);
            updateStringState(LIBBI_CHANNEL_CLAMP_NAME_2, device.clampName2);
            updatePowerState(LIBBI_CHANNEL_CLAMP_POWER_2, device.clampPower2, WATT);
            updateStringState(LIBBI_CHANNEL_CLAMP_NAME_3, device.clampName3);
            updatePowerState(LIBBI_CHANNEL_CLAMP_POWER_3, device.clampPower3, WATT);
            updateStringState(LIBBI_CHANNEL_CLAMP_NAME_4, device.clampName4);
            updatePowerState(LIBBI_CHANNEL_CLAMP_POWER_4, device.clampPower4, WATT);
            updateStringState(LIBBI_CHANNEL_CLAMP_NAME_5, device.clampName5);
            updatePowerState(LIBBI_CHANNEL_CLAMP_POWER_5, device.clampPower5, WATT);
            updateStringState(LIBBI_CHANNEL_CLAMP_NAME_6, device.clampName6);
            updatePowerState(LIBBI_CHANNEL_CLAMP_POWER_6, device.clampPower6, WATT);
            Float supplyVoltageInTenthVolt = device.supplyVoltageInTenthVolt;
            if (supplyVoltageInTenthVolt != null) {
                updateElectricPotentialState(LIBBI_CHANNEL_SUPPLY_VOLTAGE, supplyVoltageInTenthVolt / 10.0f, VOLT);
            }
            Integer batterySize = device.batterySize;
            if (batterySize != null) {
                updateEnergyState(LIBBI_CHANNEL_BATTERY_SIZE, batterySize / 1000.0, KILOWATT_HOUR);
            }
        } catch (RecordNotFoundException e) {
            logger.warn("Trying to update unknown device: {}", thing.getUID().getId());
        }
    }

    @Override
    protected void refreshMeasurements() throws ApiException {
        MyenergiBridgeHandler bh = getBridgeHandler();
        if (bh == null) {
            throw new ApiException("No bridge handler available");
        }
        try {
            bh.updateLibbiSummary(serialNumber);
        } catch (RecordNotFoundException e) {
            logger.warn("invalid serial number: {}", serialNumber, e);
        }
    }
}
