// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

package sensoraas_api.handler;

import java.util.Map;
import java.util.HashMap;
import java.util.LinkedHashMap;

import sensoraas_api.api.*;

public class DevicesTable {
  LinkedHashMap<String, DeviceSubscribers> DevByUID = null;
  Map<String, DeviceProxy> DevByManuFacturerId = null;
  Map<String, DeviceProxy> DevByIMSI = null;
  public Map<String, DeviceProxy> DevByIMEI = null;
  Map<String, DeviceProxy> DevByMAC = null;
  String unknownDevManufacturer = "UKNOWN",
		 unknownDevModel = "UNKNOWN";
  ObjectLocators Locator = null;
  
  DevicesTable(ObjectLocators ol) {
    Locator = ol;
    if (Locator.useDB) {
    } else {
      DevByUID = new LinkedHashMap<>();
      DevByManuFacturerId = new HashMap<>();
      DevByIMSI = new HashMap<>();
      DevByIMEI = new HashMap<>();
      DevByMAC = new HashMap<>();
    }
  }
  
  /* DeviceSubscribers findSubscribersByPhyAddrPhysAddr(PhysAddr phy) {
    DeviceSubscribers res = null;
  
    DeviceProxy dev = findDevByPhysAddr(phy);
    if (dev != null) {
      res = DevByUID.get(dev.devInf.uid);
    }
    
    return res;
  } */
  
  DeviceProxy findDevByPhysAddr(PhysAddr phy) {
    DeviceProxy res = null;
    
    if (Locator.useDB) {
    	
    } else {
      if (phy.isSetMac_identifier()) {
        res = DevByMAC.get(phy.mac_identifier.MAC);
      } else if (phy.isSetT3gpp_identifier()) {
        if (phy.t3gpp_identifier.isSetIMEI()) {
    	  res = DevByIMEI.get(phy.t3gpp_identifier.IMEI);
        } else if (phy.t3gpp_identifier.isSetIMSI()) {
      	  res = DevByIMEI.get(phy.t3gpp_identifier.IMSI);  
        }
      }
    }
   	return res;  
  }
  
  DeviceInfo addDevice(DeviceInfo dev, boolean restore) {
	DeviceInfo res = null;
    DeviceProxy proxyRes = null,
    		    devP = new DeviceProxy(dev);
    String manId = null;
    Boolean checkPhys = false;
    DeviceProxy chkDup = null;

    if (Locator.useDB) {

    } else {
      manId = checkManufactorerId(devP);
    
      if (manId != null) {
        chkDup = DevByManuFacturerId.get(manId);
        if (chkDup == null) {
    	  checkPhys = checkPhysIds(devP);
          if (! checkPhys) {
    	    if (restore) {
    		  proxyRes = restoreDevice(devP);  
    	    } else {
              proxyRes = newDevice(devP);
    	    }
            if (manId != null) {
              DevByManuFacturerId.put(manId, devP);
            }
            if (proxyRes.devInf.isSetPhys_identifiers()) {
                addPhysIds(proxyRes);
            }
            res = proxyRes.devInf;
          }
    	} 
      }
    }
    return res;
  }

  DeviceInfo removeDevice(String uid) {
    DeviceInfo res = null;
    return res;
  }
  
  String checkManufactorerId(DeviceProxy dev) {
    String res = null;
    
    if (dev.devInf.isSetManufacturer() && dev.devInf.isSetSerial_number()) {
      res = new String(dev.devInf.manufacturer + "__" +  dev.devInf.serial_number);
    } else if (dev.devInf.isSetManufacturer() && dev.devInf.isSetModel() && dev.devInf.isSetHardware_id()) {
      res = new String(dev.devInf.manufacturer + "__" + dev.devInf.model + "__" + dev.devInf.hardware_id);
    }
    return res;
  }
  
  boolean checkPhysIds(DeviceProxy dev) {
    boolean res = false;
    DeviceProxy chkDup = null;
    
    if (dev.devInf.isSetPhys_identifiers()) {
      for(PhysAddr id : dev.devInf.phys_identifiers) {
    	if (id.isSetT3gpp_identifier()) {
    	  chkDup = DevByIMEI.get(id.t3gpp_identifier.IMEI);
    	  if (chkDup != null) {
    	    res = true;
    	    break;
    	  }
    	  if (id.t3gpp_identifier.isSetIMSI()) {
    	    chkDup = DevByIMSI.get(id.t3gpp_identifier.IMSI);
      	    if (chkDup != null) {
      	      res = true;
      	      break;
      	    }
      	  }
    	  /* if (id.t3gpp_identifier.isSetSIM()) {
      	    chkDup = DevBySIM.get(id.t3gpp_identifier.SIM);
            if (chkDup != null) {
              res = true;
        	  break;
            }
          } */
        }
    	if (id.isSetMac_identifier()) {
          chkDup = DevByMAC.get(id.mac_identifier.MAC);
    	  if (chkDup != null) {
        	res = true;
        	break;
          }
    	}
      }
    }
    return res;
  }
  
  int addPhysIds(DeviceProxy proxyDev) {
	int res = 0;
	
    for(PhysAddr id : proxyDev.devInf.phys_identifiers) {
      if (id.isSetT3gpp_identifier()) {
	    DevByIMEI.put(id.t3gpp_identifier.IMEI, proxyDev);
	    res++;

	    if (id.t3gpp_identifier.isSetIMSI()) {
	      DevByIMSI.put(id.t3gpp_identifier.IMSI, proxyDev);
	      res++;
	    }
	    /* if (id.t3gpp_identifier.isSetSIM()) {
	      DevBySIM.put(id.t3gpp_identifier.SIM, proxyDev);
	      res++;
	    } */
      }
      if (id.isSetMac_identifier()) {
        DevByMAC.put(id.mac_identifier.MAC, proxyDev);
        res++;
      }
    }
	return res;
  }
  
  DeviceProxy newDevice(DeviceProxy dev) {
    DeviceProxy res = null;
	    
	res = new DeviceProxy(dev);
	res.devInf.setUid(Locator.UIDGen.getNextUID(res.devInf.getClass()));
	DevByUID.put(res.devInf.getUid(), new DeviceSubscribers(res, Locator));
	    
	return res;
  }
  
  DeviceProxy restoreDevice(DeviceProxy dev) {
	DeviceProxy res = null;
		    
	res = dev;
	res.devInf.setUid(Locator.UIDGen.getNextUID(res.devInf.getClass()));
	DevByUID.put(res.devInf.getUid(), new DeviceSubscribers(res, Locator));
		    
	return res;
  }
  
  DeviceProxy newIPDevice(PhysAddr phys_details) {
    DeviceProxy res = null;
		    
    res = new DeviceProxy();
    
    res.devInf.setManufacturer(unknownDevManufacturer);
    res.devInf.setModel(unknownDevModel);
    res.devInf.setUid(Locator.UIDGen.getNextUID(res.devInf.getClass()));
    res.devInf.addToPhys_identifiers(phys_details);
    DevByUID.put(res.devInf.getUid(), new DeviceSubscribers(res, Locator));
    addPhysIds(res);  
		    
    return res;
  }
  
  boolean[] addDeviceIPAddress(PhysAddr phys_details, IPAddress addr, DeviceLocator devLocate, NetworkDevices inNet, boolean createDev) {
    boolean[] res = null; // res[0] == true ok, res[1] = existing = true
    DeviceProxy dev3GPP = null,
    		   devMAC = null,
    		   dev = null;
    int cnt = 0;

    do {
      if (phys_details.isSetT3gpp_identifier()) {
        dev3GPP = DevByIMSI.get(phys_details.t3gpp_identifier.IMSI);
        dev = dev3GPP;
        cnt++;
      }
      if (phys_details.isSetMac_identifier()) {
        devMAC = DevByMAC.get(phys_details.mac_identifier.MAC);
        dev = devMAC;
        cnt++;
      }
      if (createDev == true && dev == null && dev3GPP == null && devMAC == null) {
        dev = newIPDevice(phys_details);
        res = new boolean[] {true, false};
        if (dev3GPP != null)
          devLocate.DevByIMSI.put(phys_details.t3gpp_identifier.IMSI, inNet);
        if (devMAC != null)
          devLocate.DevByMAC.put(phys_details.mac_identifier.MAC, inNet);
      } else {
        cnt++;
      }
    } while (cnt == 0);

    if (res == null) {
      if (dev3GPP != null && devMAC != null) {
        if (dev3GPP == devMAC) {
          res = new boolean[]{true, true};
          /* should be same device... */
        } else {
    	  res = new boolean[]{false, false};
    	  /* otherwise something is wrong*/
        }
      } else if (dev != null) {
        res = new boolean[]{true, true};
      }
    }
    
    if (res != null && res[0]) {

      T3GPPDev idT3GPP = null;
      MACDev idMAC = null;
      
      if (dev3GPP != null)
    	idT3GPP = phys_details.t3gpp_identifier;
      if (devMAC != null)
    	idMAC = phys_details.mac_identifier;
      
      dev.setIPAddress(idT3GPP, idMAC, addr, this);
      
      /* for(PhysAddr id : dev.devInf.phys_identifiers) {
        if (dev3GPP != null && id.isSetT3gpp_identifier() && id.t3gpp_identifier.IMEI.equals(phys_details.t3gpp_identifier.IMEI)) {
  	      if (id.isSetIp_addr()) {
  	    	dev.devInf.ip_addresses.remove(id.ip_addr);
  	      }
  	      id.setIp_addr(addr);
  	      notifySubscribers(dev3GPP, id);
  	      break;
        }
        if (devMAC != null && id.isSetMac_identifier() && id.mac_identifier.MAC.equals(phys_details.mac_identifier.MAC)) {
    	  if (id.isSetIp_addr()) {
    	    dev.devInf.ip_addresses.remove(id.ip_addr);
    	  }
    	  id.setIp_addr(addr);
    	  notifySubscribers(dev3GPP, id);
    	  break;
        }
      } */
    }

    return res;
  }
  
  void notifySubscribers(DeviceProxy dev, PhysAddr thisIf) {
	/* Go through the subscriber list */  
  }

}
