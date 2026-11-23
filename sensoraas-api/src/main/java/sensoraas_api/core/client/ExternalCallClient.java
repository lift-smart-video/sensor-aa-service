// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

package sensoraas_api.core.client;

import sensoraas_api.api.DeviceInfo;
import sensoraas_api.api.PhysAddr;
import sensoraas_api.dtos.BaseSubDetails;

public interface ExternalCallClient {

    /**
     * Custom API call to let network to push the details to API Server.
     * @param monitor
     * @param dv
     * @param pa
     * @return String
     */
    String notifyNetworkMonitor(String monitor, DeviceInfo dv, PhysAddr pa);

    /**
     * Get Device Details by IMEI.
     * @param subscriber
     * @param imei
     * @return BaseSubDetails
     */
    BaseSubDetails getDevSubDetailsBySubscriberId(String subscriber, String imei);

    /**
     * Get Device Details for a specific monitor id.
     * @param monitor
     * @param monitorId
     * @return BaseSubDetails
     */
    BaseSubDetails getDevSubDetailsByMonitorId(String monitor, String monitorId);

}
