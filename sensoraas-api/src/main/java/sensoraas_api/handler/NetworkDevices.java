// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

/*
 @what Holds the network device table
*/
package sensoraas_api.handler;

import sensoraas_api.api.DeviceNetwork;

public class NetworkDevices {
  ObjectLocators Locator = null;
  public DeviceNetwork Net = null;
  public DevicesTable DevTab = null;

  public NetworkDevices(DeviceNetwork forNet, ObjectLocators ol) {
    Net = forNet;
    Locator = ol;
    if (ol.useDB == false) {
      DevTab = new DevicesTable(ol);
    }
  }
  
  public static String genKey(DeviceNetwork net) {
    StringBuilder res = new StringBuilder(net.network_id);
    if (net.isSetPlmn_id()) {
      res.append("::" + net.getPlmn_id());
    }
    if (net.isSetSnssai_id()) {
      res.append("::" + net.getSnssai_id());
    }
    return(res.toString());
  }
}
