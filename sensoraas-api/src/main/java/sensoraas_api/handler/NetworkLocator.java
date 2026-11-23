// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

/*
 @what - Find network by concatentated key - network_id::plmn_id::snssai_id
 */
package sensoraas_api.handler;

import java.util.Map;

import sensoraas_api.api.DeviceNetwork;
import sensoraas_api.api.SensoraaSException;
import sensoraas_api.api.Privileges;
import sensoraas_api.api.SensoraaSContext;
import sensoraas_api.db.DevicePool;

import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;

public class NetworkLocator {
  ObjectLocators Locator = null;
  Map<String, NetworkDevices> NetDev;
  
  NetworkLocator(ObjectLocators m) {
	Locator = m;
    if (Locator.useDB) {
      if (Locator.Pool == null) {
        Locator.Pool = new DevicePool(m);
      }
    } else {
      NetDev = new LinkedHashMap<>();
    }
  }
  
  NetworkDevices get(DeviceNetwork dnet, Object[] extCxt) throws SensoraaSException {
	NetworkDevices res = null;
	if (Locator.useDB) {
	  res = Locator.Pool.findNetworkDevices(dnet, extCxt);
	} else {
      res = NetDev.get(NetworkDevices.genKey(dnet));
	}
	return res;
  }
  
  /* NetworkDevices put(NetworkDevices nd) {
	NetworkDevices res = null;
    if (! Locator.useDB) {
      String k = NetworkDevices.genKey(nd.Net);
      res = NetDev.put(k, nd);
    }
    return res;
  } */
  
  NetworkDevices put(NetworkDevices nd, Object[] extCxt) throws SensoraaSException {
	NetworkDevices res = null;
    if (Locator.useDB) {
      res = Locator.Pool.insertDeviceNetwork(nd.Net, extCxt);
    } else {
      String k = NetworkDevices.genKey(nd.Net);
      res = NetDev.put(k, nd);
    }
    return res;
  }
  
  public List<DeviceNetwork> getDeviceNetworks(Object[] extCxt, DeviceManager dmgr) throws SensoraaSException {
	List<DeviceNetwork> netRes = null;
	
	if (Locator.useDB) {
	  netRes = Locator.Pool.getDeviceNetworks(extCxt);	
	} else {
	  netRes = new LinkedList<>();
	
	  for (Iterator<NetworkDevices> it = NetDev.values().iterator(); it.hasNext(); ) {
	    DeviceNetwork net = it.next().Net;
	    if ((dmgr.CheckVisibility && net.visible) || dmgr.allow(extCxt, Privileges.NETWORK_READ)) {
	      netRes.add(net);
	    }
	  }
	}
	return netRes;
  }

  Collection<NetworkDevices> values() {
	Collection<NetworkDevices> res = null;
    if (Locator.useDB) {
    } else {
      res = NetDev.values();
    }
    return res;
  }
}
