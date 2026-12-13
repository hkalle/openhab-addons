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

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;
import org.openhab.core.automation.annotation.ActionInput;
import org.openhab.core.automation.annotation.RuleAction;
import org.openhab.core.thing.binding.ThingActions;
import org.openhab.core.thing.binding.ThingActionsScope;
import org.openhab.core.thing.binding.ThingHandler;

/**
 * The {@link MyenergiLibbiActions} provides the rule actions of a Libbi.
 *
 * @author Rene Scherer - Initial contribution
 */
@ThingActionsScope(name = "myenergi")
@NonNullByDefault
public class MyenergiLibbiActions implements ThingActions {

    private @Nullable MyenergiLibbiHandler handler;

    @Override
    public void setThingHandler(@Nullable ThingHandler handler) {
        this.handler = (MyenergiLibbiHandler) handler;
    }

    @Override
    public @Nullable ThingHandler getThingHandler() {
        return handler;
    }

    @RuleAction(label = "setOperatingMode", description = "Sets the operating mode of the Libbi.")
    public void setOperatingMode(
            @ActionInput(name = "mode", label = "Mode", description = "STOP, BALANCE or DRAIN.") String mode) {
        MyenergiLibbiHandler h = handler;
        if (h != null) {
            h.setOperatingMode(mode);
        }
    }

    public static void setOperatingMode(@Nullable ThingActions actions, String mode) {
        if (actions instanceof MyenergiLibbiActions device) {
            device.setOperatingMode(mode);
        } else {
            throw new IllegalArgumentException("Instance is not a MyenergiLibbiActions class.");
        }
    }

    @RuleAction(label = "setPriority", description = "Sets the diverter priority of the Libbi.")
    public void setPriority(
            @ActionInput(name = "priority", label = "Priority", description = "1 is the highest priority.") int priority) {
        MyenergiLibbiHandler h = handler;
        if (h != null) {
            h.setPriority(priority);
        }
    }

    public static void setPriority(@Nullable ThingActions actions, int priority) {
        if (actions instanceof MyenergiLibbiActions device) {
            device.setPriority(priority);
        } else {
            throw new IllegalArgumentException("Instance is not a MyenergiLibbiActions class.");
        }
    }
}
