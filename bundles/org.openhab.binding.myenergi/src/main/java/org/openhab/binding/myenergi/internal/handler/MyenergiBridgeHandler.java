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

import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.Collection;
import java.util.Collections;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;
import org.openhab.binding.myenergi.internal.MyenergiApiClient;
import org.openhab.binding.myenergi.internal.MyenergiBridgeConfiguration;
import org.openhab.binding.myenergi.internal.MyenergiDiscoveryService;
import org.openhab.binding.myenergi.internal.exception.ApiException;
import org.openhab.binding.myenergi.internal.exception.AuthenticationException;
import org.openhab.binding.myenergi.internal.exception.RecordNotFoundException;
import org.openhab.binding.myenergi.internal.model.CommandStatus;
import org.openhab.binding.myenergi.internal.model.EddiMode;
import org.openhab.binding.myenergi.internal.model.EddiSummary;
import org.openhab.binding.myenergi.internal.model.EnergyTotals;
import org.openhab.binding.myenergi.internal.model.HarviSummary;
import org.openhab.binding.myenergi.internal.model.LibbiMode;
import org.openhab.binding.myenergi.internal.model.LibbiSummary;
import org.openhab.binding.myenergi.internal.model.MyenergiData;
import org.openhab.binding.myenergi.internal.model.ZappiBoostMode;
import org.openhab.binding.myenergi.internal.model.ZappiChargingMode;
import org.openhab.binding.myenergi.internal.model.ZappiPhaseSetting;
import org.openhab.binding.myenergi.internal.model.ZappiSummary;
import org.openhab.core.config.core.status.ConfigStatusCallback;
import org.openhab.core.config.core.status.ConfigStatusSource;
import org.openhab.core.i18n.TimeZoneProvider;
import org.openhab.core.io.net.http.HttpClientFactory;
import org.openhab.core.thing.Bridge;
import org.openhab.core.thing.ChannelUID;
import org.openhab.core.thing.ThingStatus;
import org.openhab.core.thing.ThingStatusDetail;
import org.openhab.core.thing.ThingUID;
import org.openhab.core.thing.binding.BaseBridgeHandler;
import org.openhab.core.thing.binding.ThingHandlerService;
import org.openhab.core.types.Command;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The {@link MyenergiBridgeHandler} is responsible for handling commands, which
 * are sent to one of the channels.
 *
 * @author Rene Scherer - Initial contribution
 */
@NonNullByDefault
public class MyenergiBridgeHandler extends BaseBridgeHandler implements ConfigStatusCallback {

    private final Logger logger = LoggerFactory.getLogger(MyenergiBridgeHandler.class);

    private final MyenergiApiClient apiClient;
    private final TimeZoneProvider timeZoneProvider;

    private @Nullable ScheduledFuture<?> devicePollingJob = null;

    public MyenergiBridgeHandler(Bridge thing, HttpClientFactory httpClientFactory,
            TimeZoneProvider timeZoneProvider) {
        super(thing);
        this.timeZoneProvider = timeZoneProvider;

        // create a new httpClient, so that we can add our own digest authentication
        apiClient = new MyenergiApiClient(httpClientFactory.createHttpClient("MyenergiBridge"));
    }

    public ThingUID getUID() {
        return thing.getUID();
    }

    @Override
    public void initialize() {
        logger.debug("Initializing MyEnergiBridgeHandler");
        MyenergiBridgeConfiguration config = getConfigAs(MyenergiBridgeConfiguration.class);

        if (config.hubSerialNumber.isEmpty() || config.password.isEmpty()) {
            updateStatus(ThingStatus.OFFLINE, ThingStatusDetail.CONFIGURATION_ERROR,
                    "@text/offline.conf-error-missing-hubSerialNumber-or-password");
            return;
        }
        if (config.refreshInterval < 1) {
            updateStatus(ThingStatus.OFFLINE, ThingStatusDetail.CONFIGURATION_ERROR,
                    "@text/offline.conf-error-invalid-refresh-intervals");
            return;
        }

        updateStatus(ThingStatus.UNKNOWN);

        try {
            logger.debug("Login to MyEnergi API with hubSerialNumber: {}", config.hubSerialNumber);
            apiClient.initialize(config.hubSerialNumber, config.password);
            apiClient.updateTopologyCache();
            logger.debug("Cache update successful, setting bridge status to ONLINE");
            updateStatus(ThingStatus.ONLINE);
        } catch (AuthenticationException e) {
            updateStatus(ThingStatus.OFFLINE, ThingStatusDetail.CONFIGURATION_ERROR,
                    "@text/offline.conf-error-authentication");
            return;
        } catch (ApiException e) {
            updateStatus(ThingStatus.OFFLINE, ThingStatusDetail.COMMUNICATION_ERROR,
                    "@text/offline.comm-error-general");
        }

        ScheduledFuture<?> job = devicePollingJob;
        if (job == null || job.isCancelled()) {
            devicePollingJob = scheduler.scheduleWithFixedDelay(() -> {
                try {
                    refreshDevices();
                    if ((getThing().getStatus() == ThingStatus.OFFLINE) && (getThing().getStatusInfo()
                            .getStatusDetail() == ThingStatusDetail.COMMUNICATION_ERROR)) {
                        // if previous status was COMMUNICATION_ERROR, we now reestablished the comms
                        updateStatus(ThingStatus.ONLINE);
                    }
                } catch (ApiException e) {
                    logger.warn("Exception from API - {}", getThing().getUID(), e);
                    updateStatus(ThingStatus.OFFLINE, ThingStatusDetail.COMMUNICATION_ERROR,
                            "@text/offline.comm-error-general");
                }
            }, config.refreshInterval, config.refreshInterval, TimeUnit.HOURS);
            logger.debug("Bridge device topology polling job every {} hours", config.refreshInterval);
        }
    }

    @Override
    public void handleCommand(ChannelUID channelUID, Command command) {
    }

    @Override
    public Collection<Class<? extends ThingHandlerService>> getServices() {
        return Collections.singleton(MyenergiDiscoveryService.class);
    }

    @Override
    public void dispose() {
        ScheduledFuture<?> job = devicePollingJob;
        if (job != null && !job.isCancelled()) {
            job.cancel(true);
            devicePollingJob = null;
            logger.debug("Stopped MyEnergi device topology job");
        }
        apiClient.stop();
    }

    @Override
    public void configUpdated(@Nullable ConfigStatusSource configStatusSource) {
        logger.debug("Configuration has been updated for bridge");
    }

    public EddiSummary updateEddiSummary(long serialNumber) throws ApiException, RecordNotFoundException {
        return apiClient.updateEddiSummary(serialNumber);
    }

    public Iterable<EddiSummary> listEddis() {
        return apiClient.getData().getEddis();
    }

    public ZappiSummary updateZappiSummary(long serialNumber) throws ApiException, RecordNotFoundException {
        return apiClient.updateZappiSummary(serialNumber);
    }

    public Iterable<ZappiSummary> listZappis() {
        return apiClient.getData().getZappis();
    }

    public HarviSummary updateHarviSummary(long serialNumber) throws ApiException, RecordNotFoundException {
        return apiClient.updateHarviSummary(serialNumber);
    }

    public Iterable<HarviSummary> listHarvis() {
        return apiClient.getData().getHarvis();
    }

    public MyenergiData getData() {
        return apiClient.getData();
    }

    public CommandStatus setZappiChargingMode(long zappiSerialNumber, ZappiChargingMode mode) throws ApiException {
        return apiClient.setZappiChargingMode(zappiSerialNumber, mode);
    }

    public CommandStatus setZappiBoost(long zappiSerialNumber, ZappiBoostMode mode, int energyKiloWattHours,
            @Nullable String departureTime) throws ApiException {
        return apiClient.setZappiBoostMode(zappiSerialNumber, mode, energyKiloWattHours, departureTime);
    }

    public void setZappiMinimumGreenLevel(long zappiSerialNumber, int level) throws ApiException {
        apiClient.setZappiMinimumGreenLevel(zappiSerialNumber, level);
    }

    public void setZappiPriority(long zappiSerialNumber, int priority) throws ApiException {
        apiClient.setZappiPriority(zappiSerialNumber, priority);
    }

    public void setZappiPhaseSetting(long zappiSerialNumber, ZappiPhaseSetting phaseSetting) throws ApiException {
        apiClient.setZappiPhaseSetting(zappiSerialNumber, phaseSetting);
    }

    public void unlockZappi(long zappiSerialNumber) throws ApiException {
        apiClient.unlockZappi(zappiSerialNumber);
    }

    public CommandStatus setEddiBoost(long eddiSerialNumber, int heater, int duration) throws ApiException {
        return apiClient.setEddiBoost(eddiSerialNumber, heater, duration);
    }

    public CommandStatus cancelEddiBoost(long eddiSerialNumber, int heater) throws ApiException {
        return apiClient.cancelEddiBoost(eddiSerialNumber, heater);
    }

    public LibbiSummary updateLibbiSummary(long serialNumber) throws ApiException, RecordNotFoundException {
        return apiClient.updateLibbiSummary(serialNumber);
    }

    public Iterable<LibbiSummary> listLibbis() {
        return apiClient.getData().getLibbis();
    }

    public void setLibbiMode(long serialNumber, LibbiMode mode) throws ApiException {
        apiClient.setLibbiMode(serialNumber, mode);
    }

    public void setLibbiPriority(long serialNumber, int priority) throws ApiException {
        apiClient.setLibbiPriority(serialNumber, priority);
    }

    public void setEddiOperatingMode(long serialNumber, EddiMode mode) throws ApiException {
        apiClient.setEddiOperatingMode(serialNumber, mode);
    }

    public void setEddiPriority(long serialNumber, int priority) throws ApiException {
        apiClient.setEddiPriority(serialNumber, priority);
    }

    public void setEddiHeaterPriority(long serialNumber, int heater) throws ApiException {
        apiClient.setEddiHeaterPriority(serialNumber, heater);
    }

    /**
     * @return the energy history of a device since local midnight
     */
    public EnergyTotals getEnergyTotalsToday(String devicePrefix, long serialNumber) throws ApiException {
        return getEnergyTotalsForDay(devicePrefix, serialNumber, LocalDate.now(timeZoneProvider.getTimeZone()));
    }

    /**
     * @return the energy history of a device for one complete day (local time of openHAB)
     */
    public EnergyTotals getEnergyTotalsForDay(String devicePrefix, long serialNumber, LocalDate day)
            throws ApiException {
        ZonedDateTime midnight = day.atStartOfDay(timeZoneProvider.getTimeZone());
        long hours = Duration.between(midnight, midnight.plusDays(1)).toHours();
        return apiClient.getEnergyTotals(devicePrefix, serialNumber, midnight.withZoneSameInstant(ZoneOffset.UTC),
                hours);
    }

    private void refreshDevices() throws ApiException {
        apiClient.updateTopologyCache();
    }
}
