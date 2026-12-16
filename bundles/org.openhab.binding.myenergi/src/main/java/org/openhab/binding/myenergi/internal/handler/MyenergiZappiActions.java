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

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Map;
import java.util.regex.Pattern;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;
import org.openhab.binding.myenergi.internal.exception.ApiException;
import org.openhab.binding.myenergi.internal.model.ZappiBoostMode;
import org.openhab.binding.myenergi.internal.model.ZappiChargingMode;
import org.openhab.core.automation.annotation.ActionInput;
import org.openhab.core.automation.annotation.RuleAction;
import org.openhab.core.thing.binding.ThingActions;
import org.openhab.core.thing.binding.ThingActionsScope;
import org.openhab.core.thing.binding.ThingHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The {@link MyenergiZappiActions} class implements actions on the Zappi EV
 * charger
 *
 * @author Rene Scherer - Initial contribution
 */
@ThingActionsScope(name = "myenergi")
@NonNullByDefault
public class MyenergiZappiActions implements ThingActions {

    private static final Pattern TIME_PATTERN = Pattern.compile("([01]\\d|2[0-3]):([0-5]\\d)");

    private final Logger logger = LoggerFactory.getLogger(MyenergiZappiActions.class);

    private @Nullable MyenergiZappiHandler handler;

    @Override
    public void setThingHandler(ThingHandler handler) {
        this.handler = (MyenergiZappiHandler) handler;
    }

    @Override
    public @Nullable ThingHandler getThingHandler() {
        return handler;
    }

    @RuleAction(label = "setChargingMode", description = "Sets the Zappi charging mode.")
    public void setChargingMode(
            @ActionInput(name = "chargingMode", label = "Charging Mode", description = "The new mode (BOOST, FAST, ECO, ECO+, STOP).") ZappiChargingMode chargingMode) {
        try {
            logger.debug("setChargingMode({})", chargingMode);
            MyenergiZappiHandler h = handler;
            if (h != null) {
                logger.debug("calling setChargingMode({},{})", h.serialNumber, chargingMode);
                MyenergiBridgeHandler bh = h.getBridgeHandler();
                if (bh == null) {
                    logger.warn("No bridge handler available");
                    throw new ApiException("No bridge handler available");
                }
                bh.setZappiChargingMode(h.serialNumber, chargingMode);
            }
        } catch (ApiException e) {
            logger.warn("Couldn't set boost - {}", e.getMessage());
        }
    }

    @RuleAction(label = "startBoost", description = "Starts a manual boost of the given energy (only effective in Eco and Eco+ mode).")
    public void startBoost(
            @ActionInput(name = "energyKiloWattHours", label = "Energy (kWh)", description = "Energy to add in kWh.") int energyKiloWattHours) {
        sendBoost(ZappiBoostMode.NORMAL, energyKiloWattHours, null);
    }

    @RuleAction(label = "startSmartBoost", description = "Starts a smart boost: adds the given energy by the departure time (only effective in Eco and Eco+ mode).")
    public void startSmartBoost(
            @ActionInput(name = "energyKiloWattHours", label = "Energy (kWh)", description = "Energy to add in kWh.") int energyKiloWattHours,
            @ActionInput(name = "departureTime", label = "Departure time", description = "Time of day (HH:mm) by which the energy must be added.") String departureTime) {
        if (!TIME_PATTERN.matcher(departureTime).matches()) {
            logger.warn("Invalid departure time '{}', expected HH:mm", departureTime);
            return;
        }
        sendBoost(ZappiBoostMode.SMART, energyKiloWattHours, departureTime.replace(":", ""));
    }

    @RuleAction(label = "stopBoost", description = "Stops the current boost.")
    public void stopBoost() {
        sendBoost(ZappiBoostMode.STOP, 0, null);
    }

    @RuleAction(label = "setMinimumGreenLevel", description = "Sets the minimum green level in percent (Eco+ mode).")
    public void setMinimumGreenLevel(
            @ActionInput(name = "level", label = "Level (%)", description = "0 to 100.") int level) {
        MyenergiZappiHandler h = handler;
        if (h != null) {
            h.setMinimumGreenLevel(level);
        }
    }

    @RuleAction(label = "setPriority", description = "Sets the diverter priority of the Zappi.")
    public void setPriority(
            @ActionInput(name = "priority", label = "Priority", description = "1 is the highest priority.") int priority) {
        MyenergiZappiHandler h = handler;
        if (h != null) {
            h.setPriority(priority);
        }
    }

    @RuleAction(label = "setPhaseSetting", description = "Selects single phase, three phase or automatic switching.")
    public void setPhaseSetting(
            @ActionInput(name = "phaseSetting", label = "Phase setting", description = "1, 3 or auto.") String phaseSetting) {
        MyenergiZappiHandler h = handler;
        if (h != null) {
            h.setPhaseSetting(phaseSetting);
        }
    }

    @RuleAction(label = "unlock", description = "Unlocks a locked Zappi.")
    public void unlock() {
        MyenergiZappiHandler h = handler;
        if (h != null) {
            h.unlock();
        }
    }

    @RuleAction(label = "getEnergyTotals", description = "Returns the energy totals in kWh of one complete day (local time) from the myenergi history. Keys: energy-green, energy-boost, energy-total, grid-import, grid-export, generated, battery-charge, battery-discharge.")
    public @Nullable Map<String, Double> getEnergyTotals(
            @ActionInput(name = "date", label = "Date", description = "The day in the format yyyy-MM-dd.") String date) {
        LocalDate day;
        try {
            day = LocalDate.parse(date);
        } catch (DateTimeParseException e) {
            logger.warn("Invalid date '{}', expected yyyy-MM-dd", date);
            return null;
        }
        MyenergiZappiHandler h = handler;
        if (h == null) {
            return null;
        }
        try {
            return h.getEnergyTotalsForDay(day);
        } catch (ApiException e) {
            logger.warn("Couldn't read the energy totals of {} - {}", date, e.getMessage());
            return null;
        }
    }

    private void sendBoost(ZappiBoostMode mode, int energyKiloWattHours, @Nullable String departureTime) {
        if (energyKiloWattHours < 0 || (mode != ZappiBoostMode.STOP && energyKiloWattHours == 0)) {
            logger.warn("Invalid boost energy {} kWh", energyKiloWattHours);
            return;
        }
        try {
            MyenergiZappiHandler h = handler;
            if (h != null) {
                MyenergiBridgeHandler bh = h.getBridgeHandler();
                if (bh == null) {
                    throw new ApiException("No bridge handler available");
                }
                logger.debug("setZappiBoost({}, {}, {} kWh, {})", h.serialNumber, mode, energyKiloWattHours,
                        departureTime);
                bh.setZappiBoost(h.serialNumber, mode, energyKiloWattHours, departureTime);
            }
        } catch (ApiException e) {
            logger.warn("Couldn't send boost command - {}", e.getMessage());
        }
    }

    public static void startBoost(@Nullable ThingActions actions, int energyKiloWattHours) {
        if (actions instanceof MyenergiZappiActions) {
            ((MyenergiZappiActions) actions).startBoost(energyKiloWattHours);
        } else {
            throw new IllegalArgumentException("Instance is not a MyEnergiZappiActions class.");
        }
    }

    public static void startSmartBoost(@Nullable ThingActions actions, int energyKiloWattHours,
            String departureTime) {
        if (actions instanceof MyenergiZappiActions) {
            ((MyenergiZappiActions) actions).startSmartBoost(energyKiloWattHours, departureTime);
        } else {
            throw new IllegalArgumentException("Instance is not a MyEnergiZappiActions class.");
        }
    }

    public static void stopBoost(@Nullable ThingActions actions) {
        if (actions instanceof MyenergiZappiActions) {
            ((MyenergiZappiActions) actions).stopBoost();
        } else {
            throw new IllegalArgumentException("Instance is not a MyEnergiZappiActions class.");
        }
    }

    public static void setMinimumGreenLevel(@Nullable ThingActions actions, int level) {
        if (actions instanceof MyenergiZappiActions zappi) {
            zappi.setMinimumGreenLevel(level);
        } else {
            throw new IllegalArgumentException("Instance is not a MyEnergiZappiActions class.");
        }
    }

    public static void setPriority(@Nullable ThingActions actions, int priority) {
        if (actions instanceof MyenergiZappiActions zappi) {
            zappi.setPriority(priority);
        } else {
            throw new IllegalArgumentException("Instance is not a MyEnergiZappiActions class.");
        }
    }

    public static void setPhaseSetting(@Nullable ThingActions actions, String phaseSetting) {
        if (actions instanceof MyenergiZappiActions zappi) {
            zappi.setPhaseSetting(phaseSetting);
        } else {
            throw new IllegalArgumentException("Instance is not a MyEnergiZappiActions class.");
        }
    }

    public static void unlock(@Nullable ThingActions actions) {
        if (actions instanceof MyenergiZappiActions zappi) {
            zappi.unlock();
        } else {
            throw new IllegalArgumentException("Instance is not a MyEnergiZappiActions class.");
        }
    }

    public static @Nullable Map<String, Double> getEnergyTotals(@Nullable ThingActions actions, String date) {
        if (actions instanceof MyenergiZappiActions zappi) {
            return zappi.getEnergyTotals(date);
        } else {
            throw new IllegalArgumentException("Instance is not a MyEnergiZappiActions class.");
        }
    }

    public static void setChargingMode(@Nullable ThingActions actions, ZappiChargingMode chargingMode) {
        if (actions instanceof MyenergiZappiActions) {
            ((MyenergiZappiActions) actions).setChargingMode(chargingMode);
        } else {
            throw new IllegalArgumentException("Instance is not a MyEnergiZappiActions class.");
        }
    }
}
