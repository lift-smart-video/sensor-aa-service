// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

/*
 @what Testing various JSON Serialize/Deserialize options.
 
 
*/

import java.util.LinkedList;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import sensoraas_api.api.*;
import sensoraas_api.handler.UIDGenerator;

public class TestJsonSerDeser {
  public static void main(String [] args) {
	UIDGenerator UIDGen = new UIDGenerator();
    try {
	  System.out.println("Running test ...");

      Gson ser = new GsonBuilder().setPrettyPrinting().serializeNulls().create();
      IPAddress ipAddr = new IPAddress();
      ipAddr.ipv4 = new String("192.168.73.116");
      ipAddr.purpose = new String("primary");
      
      DeviceInfo dev = new DeviceInfo();
      dev.uid = UIDGen.getNextUID(dev);
      dev.manufacturer = new String("john's factory");
      dev.model = new String("prototype#1");
      dev.firmware_version = new String("beta 0.1");
      dev.ip_addresses = new LinkedList<>();
      dev.ip_addresses.add(ipAddr);
      
      // ser.toJson(devs, new FileWriter(dumpFile));
      // ser.toJson(UIDGen, new FileWriter(dumpFile));
      String peek = ser.toJson(ipAddr);
      System.out.println(peek);
      
      peek = ser.toJson(dev);
      System.out.println(peek);
      
      DeviceInfo deserDev = new Gson().fromJson(peek, DeviceInfo.class);
      
      peek = ser.toJson(deserDev);
      System.out.println(peek);
      
	} catch (Exception x) {
      x.printStackTrace();
	}
  }
}
