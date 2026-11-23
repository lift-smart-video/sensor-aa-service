// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

package sensoraas_api.handler;

import java.util.LinkedHashMap;

import sensoraas_api.api.PhysAddr;

public class DeviceSubscribers {
  DeviceProxy dev = null;
  LinkedHashMap<String, String> subscribers = new LinkedHashMap<>();
  ObjectLocators Locator = null;

  DeviceSubscribers(DeviceProxy toDev, ObjectLocators ol) {
    dev = toDev;
    Locator = ol;
  }
  
  void Notify(PhysAddr onIf, String event) {
  
  }
}
