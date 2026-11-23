// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

package sensoraas_api.handler;

import com.github.shamil.Xid;

public class UIDGenerator {
  static long nextID = 0;
  static 
  public String getNextUID(Object forType) {
    String res = null;
    
    // res = new String(Long.toString(++nextID));
    res = Xid.string();
    
    return res;
  }
}
