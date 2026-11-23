// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

import fence.util.ConfigurationData;
import sensoraas_api.api.DeviceNetwork;
import sensoraas_api.api.SensoraaSException;
import sensoraas_api.api.PhysAddr;
import sensoraas_api.api.T3GPPDev;
import sensoraas_api.core.client.Device3GPPSubscriptionDetails;
import sensoraas_api.dtos.BaseSubDetails;
import sensoraas_api.handler.DeviceLocator;
import sensoraas_api.handler.DeviceProxy;
import sensoraas_api.handler.NetworkDevices;

public class TestHTTP {
    static String DefaultNetwork = "__default__";
    DeviceLocator DevLoc = new DeviceLocator(null);

    public static void main(String[] argv) {
        ConfigurationData conf = new ConfigurationData(argv);
        DeviceNetwork devNet = new DeviceNetwork();
        devNet.setNetwork_id(DefaultNetwork);

        String subscriber = conf.getItem("subscriber", NetworkDevices.genKey(devNet));

        Device3GPPSubscriptionDetails subDetails = new Device3GPPSubscriptionDetails(conf, devNet.network_id);
        BaseSubDetails response = subDetails.getDevSubDetailsBySubscriberId(subscriber, "350884580286873");

        System.out.println("Response: '" + response.toString() + "'.");
    }

    void updateDeviceIMSI(BaseSubDetails response) throws SensoraaSException {
        PhysAddr p = new PhysAddr();
        p.t3gpp_identifier = new T3GPPDev();
        p.t3gpp_identifier.IMEI = response.imei;


        NetworkDevices net = DevLoc.findNetwork(p, null);

        DeviceProxy d = net.DevTab.DevByIMEI.get(p.t3gpp_identifier.IMEI);
        p.t3gpp_identifier.IMSI = response.imsi;
        p.t3gpp_identifier.SIM = response.sim;
        //do we want to add IMSI/SIM/MSISDN as a new physAddr object, or do we want to update existing ones?
        d.devInf.addToPhys_identifiers(p);

    }
}
