// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

package sensoraas_api.core.client;

import fence.util.ConfigurationData;
import sensoraas_api.api.DeviceInfo;
import sensoraas_api.api.PhysAddr;
import sensoraas_api.dtos.BaseSubDetails;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;

public class ExternalCallClientInterface {

    private ExternalCallClient externalCallClient;

    public ExternalCallClientInterface(ConfigurationData configurationData, String networkType) {
        try {
            if(configurationData.getItem("network-type-configuration-class", networkType)!=null) {
                Class<?> callClient = Class.forName(configurationData.getItem("network-type-configuration-class", networkType));
                Constructor<?> constructor = callClient.getConstructor(ConfigurationData.class, String.class);

                externalCallClient = (ExternalCallClient) constructor.newInstance(configurationData, networkType);
            }
        } catch (ClassNotFoundException | InvocationTargetException | NoSuchMethodException | InstantiationException |
                 IllegalAccessException e) {
            throw new RuntimeException(e);
        }

        this.externalCallClient = new EP5GIntegrationLayer(configurationData, networkType);
    }

    /**
     * Custom API call to let network to push the details to API Server.
     *
     * @param monitor
     * @param dv
     * @param pa
     * @return String
     */
    public String notifyNetworkMonitor(String monitor, DeviceInfo dv, PhysAddr pa) {
        return externalCallClient.notifyNetworkMonitor(monitor, dv, pa);
    }

    /**
     * Get Device Details by MonitorId
     *
     * @param monitor
     * @param imsi
     * @return BaseSubDetails
     */
    public BaseSubDetails getDevSubDetailsByMonitorId(String monitor, String imsi) {
        return externalCallClient.getDevSubDetailsByMonitorId(monitor, imsi);
    }

    /**
     * Get Device Details by SubscriberId
     *
     * @param subscriber
     * @param imei
     * @return BaseSubDetails
     */
    public BaseSubDetails getDevSubDetailsBySubscriberId(String subscriber, String imei) {
        return externalCallClient.getDevSubDetailsBySubscriberId(subscriber, imei);
    }

}
