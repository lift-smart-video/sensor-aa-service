// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

package sensoraas_api.handler;

import fence.util.ConfigurationData;
import sensoraas_api.db.DeviceCredentialsPool;
import sensoraas_api.db.DeviceGeoLocationDetails;
import sensoraas_api.db.DevicePool;

public class ObjectLocators {
  public NetworkLocator Net = null;
  public DeviceLocator Dev = null;
  public DeviceGeoLocationDetails Geo = null;
  public DevicePool Pool = null;
  public AuthourisationManager AuthMgr = null;
  public DeviceCredentialsPool DevCred = null;
  public boolean useDB = false;
  public UIDGenerator UIDGen = null;
  public ConfigurationData conf = null;
  
  public static ObjectLocators createLocator(ConfigurationData cf) {
	ObjectLocators res = null;
	
    String udb = cf.getItem("global", "locator");
    if (udb != null && udb.equals("db")) {
      res = new ObjectLocators(true, new UIDGenerator(), cf);
    } else {
      res = new ObjectLocators(false, new UIDGenerator(), cf);
    }
    
    return res;
  }
  
  public ObjectLocators(boolean udb, UIDGenerator uuigen, ConfigurationData cf) {
    useDB = udb;
    UIDGen = uuigen;
    conf = cf;
  }
}
