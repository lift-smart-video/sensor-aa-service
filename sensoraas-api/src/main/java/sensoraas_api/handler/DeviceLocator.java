// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

/*
 @what - find device networks by: dev:uid, dev:imsi, dev:mac, dev:imei
 */
package sensoraas_api.handler;

import sensoraas_api.api.*;
import sensoraas_api.db.DevicePool;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DeviceLocator {
    ObjectLocators Locator = null;
    Map<String, NetworkDevices> DevByUID = null;
    Map<String, NetworkDevices> DevByIMSI = null;
    Map<String, NetworkDevices> DevByIMEI = null;
    Map<String, NetworkDevices> DevByMAC = null;

    public DeviceLocator(ObjectLocators m) {
        Locator = m;
        if (Locator != null && Locator.useDB) {
            if (Locator.Pool == null) {
                Locator.Pool = new DevicePool(Locator);
            }
        } else {
            DevByUID = new HashMap<>();
            DevByIMSI = new HashMap<>();
            DevByIMEI = new HashMap<>();
            DevByMAC = new HashMap<>();
        }
    }

    public NetworkDevices findNetwork(PhysAddr phys_details, Object[] extCxt) throws SensoraaSException {
        NetworkDevices res = null;

        if (Locator.useDB) {
            res = Locator.Pool.findNetworkDevices(phys_details, extCxt);
        } else {
            if (phys_details.isSetT3gpp_identifier()) {
                res = DevByIMEI.get(phys_details.t3gpp_identifier.IMEI);
            } else if (phys_details.isSetMac_identifier()) {
                res = DevByMAC.get(phys_details.mac_identifier.MAC);
            }
        }
        return res;
    }

    public NetworkDevices findNetwork(String UID, Object[] extCxt) throws SensoraaSException {
        NetworkDevices res = null;

        if (Locator.useDB) {
            res = Locator.Pool.findNetworkDevices(UID, extCxt);
        } else {
            res = DevByUID.get(UID);
        }
        return res;
    }

    public DeviceProxy findDevice(PhysAddr phys_details, String flags, List<Object> extra, Object[] extCxt) throws SensoraaSException {
        DeviceProxy res = null;

        if (Locator.useDB) {
            DeviceInfo di = Locator.Pool.findDeviceByPhy(phys_details, flags, extra, extCxt);
            if (di != null) {
                res = new DeviceProxy(di);
            }
        } else {
            NetworkDevices nd = findNetwork(phys_details, null);
            if (nd != null) {
                res = nd.DevTab.findDevByPhysAddr(phys_details);
            }
        }
        return res;
    }

    public DeviceProxy findDevice(String UID, String flags, List<Object> extra, Object[] extCxt) throws SensoraaSException {
        DeviceProxy res = null;

        if (Locator.useDB) {
            DeviceInfo di = Locator.Pool.findDeviceByUID(UID, flags, extra, extCxt);
            if (di != null) {
                res = new DeviceProxy(di);

                if (flags.contains("sc") || flags.contains("sx")) {
                    List<Streams> streams = Locator.Pool.findStreamsByDevice(di);
                    res.setStreams(streams);
                }

            }
        } else {
            NetworkDevices nd = findNetwork(UID, extCxt);
            if (nd != null) {
                DeviceSubscribers ds = nd.DevTab.DevByUID.get(UID);
                if (ds != null) {
                    res = ds.dev;
                }
            }
        }
        return res;
    }
  
  /* DeviceSubscribers findDeviceSubscribers(String uid, Object[] extCxt) throws SensoraaSException {
    DeviceSubscribers res = null;
    
	if (Locator.useDB) {
	  DeviceProxy dp = findDevice(uid, "ip,pa", extCxt);
	  if (dp != null) {
		res = new DeviceSubscribers(dp, Locator);
	  }
	} else {
	  NetworkDevices fnd = Locator.Dev.findNetwork(uid, null);
	  if (fnd != null) {
	    DeviceProxy dp = fnd.DevTab.findDevByPhysAddr(uid, extCxt);
	    if (dp != null) {
	      res = fnd.DevTab.DevByUID.get(dp.devInf.uid);
	    }
	  }
	}
    return res;
  } */

    DeviceSubscribers findDeviceSubscribers(String UID, Object[] extCxt) throws SensoraaSException {
        DeviceSubscribers res = null;

        if (Locator.useDB) {
            DeviceProxy dp = findDevice(UID, "ip,pa,px,sc", null, extCxt);
            if (dp != null) {
                res = new DeviceSubscribers(dp, Locator);
            }
        } else {
            NetworkDevices fnd = Locator.Dev.findNetwork(UID, extCxt);
            if (fnd != null) {
                res = fnd.DevTab.DevByUID.get(UID);
            }
        }
        return res;
    }

    public int removeDeviceProxy(DeviceInfo di, ProxyRef pr) {
        int res = 0;
        if (Locator.useDB) {
            res = Locator.Pool.deleteDeviceProxy(di, pr);
        }
        return res;
    }

    public int addDeviceProxy(DeviceInfo di, ProxyRef pr) {
        int res = 0;
        if (Locator.useDB) {
            res = Locator.Pool.insertDeviceProxy(di, pr);
        }
        return res;
    }
}
