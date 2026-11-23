// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

package sensoraas_api.handler;

import fence.util.ConfigurationData;
import sensoraas_api.api.DeviceInfo;

public class DeviceCapabilities {
  ConfigurationData confData = null;
  
  DeviceCapabilities(ConfigurationData conf) {
    confData = conf;
  }

  String[] getURI(DeviceInfo di, String ip, String purpose) {
	String uriRes[] = null;
	
	String devcaps = confData.getItem(di.name.toLowerCase(), purpose.toLowerCase());
	
	if (devcaps == null) {
	  devcaps = confData.getItem(di.model.toLowerCase(), purpose.toLowerCase());
	}
	
	if (devcaps == null) {
	  devcaps = confData.getItem(di.manufacturer.toLowerCase(), purpose.toLowerCase());
	}
	
	if (devcaps != null) {
	  String[] caps = devcaps.split(",");
	  
	  if (caps.length > 0) {
		uriRes = new String[caps.length];
		
		for (int i = 0; i < uriRes.length; i++) {
          String[] optPort = caps[i].split(":");
          StringBuilder str = new StringBuilder(optPort[0]);
          str.append("://" + ip);
          if (optPort.length == 2) {
            str.append(":" + optPort[1]);
          }
          uriRes[i] = str.toString();
		}
	  }
	}
    return uriRes;
  }
}