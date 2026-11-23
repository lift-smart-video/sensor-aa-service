// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

package sensoraas_api.handler;

import java.util.List;

import sensoraas_api.api.DeviceInfo;
import sensoraas_api.api.DeviceNetwork;

public class DumpDevices {
  DeviceNetwork dev_net = null;
  List<DeviceInfo> devices = null;
  public DumpDevices() {
  }
  public DumpDevices(DeviceNetwork dn, List<DeviceInfo> ldi) {
    dev_net = dn;
    devices = ldi;
  }
}