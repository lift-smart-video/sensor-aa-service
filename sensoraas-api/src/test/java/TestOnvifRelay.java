// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

/*
 @what Test onvif device client
 
*/

import java.util.LinkedList;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import fence.util.ConfigurationData;
import sensoraas_api.api.*;
import sensoraas_api.handler.DeviceProxy;
import sensoraas_api.handler.UIDGenerator;
import sensoraas_api.onvif.client.JakDeviceOnvifDetails;

public class TestOnvifRelay {
	
  public static void main(String [] args) {
	// DeviceUIDGenerator UIDGen = new DeviceUIDGenerator();
	ConfigurationData conf = new ConfigurationData(args);
	
    try {
	  System.out.println("Running test ...");

      // Gson ser = new GsonBuilder().setPrettyPrinting().serializeNulls().create();
      
      IPAddress ipAddr = new IPAddress();
      ipAddr.ipv4 = new String("127.0.0.1");
      ipAddr.purpose = new String("Mgt#1");
      ipAddr.if_id = new String("I1");
      
      PhysAddr pha = new PhysAddr();
      pha.if_id = new String("I1");
      pha.mac_identifier = new MACDev();
      pha.mac_identifier.MAC = new String("01:00:00:00:00:09");
      
      DeviceInfo dev = new DeviceInfo();
      dev.uid = UIDGenerator.getNextUID(dev);
      dev.manufacturer = new String("john's factory");
      dev.model = new String("prototype#1");
      dev.firmware_version = new String("beta 0.1");
      dev.hardware_id = new String("test#1");
      dev.ip_addresses = new LinkedList<>();
      dev.ip_addresses.add(ipAddr);
      dev.phys_identifiers = new LinkedList<>();
      dev.phys_identifiers.add(pha);
      
      DeviceProxy dp = new DeviceProxy(dev);
      
      JakDeviceOnvifDetails onv = new JakDeviceOnvifDetails(conf, conf.getItem("global", "default-network"));
      
      String got = onv.getOnvifDeviceService(dp, ipAddr.ipv4, "GetDeviceInformation", null);
      
      System.out.println("got: \"" + got + "\".");
      
      // ser.toJson(devs, new FileWriter(dumpFile));
      // ser.toJson(UIDGen, new FileWriter(dumpFile));
      /* String peek = ser.toJson(ipAddr);
      System.out.println(peek);
      
      peek = ser.toJson(dev);
      System.out.println(peek);
      
      DeviceInfo deserDev = new Gson().fromJson(peek, DeviceInfo.class);
      
      peek = ser.toJson(deserDev);
      System.out.println(peek); */
      
	} catch (Exception x) {
      x.printStackTrace();
	}
  }
}
