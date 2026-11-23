// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

/*
@purpose Thrift Sensor-aa-a-Service Tenancy Manager Server Prototype

*/

package sensoraas_api.tenancy;

import org.apache.commons.lang3.StringUtils;
import org.apache.thrift.TException;

import sensoraas_api.api.Party;
import sensoraas_api.api.PrivilegeSet;
import sensoraas_api.api.SensoraaSException;
import sensoraas_api.handler.ObjectLocators;
import sensoraas_api.handler.SensoraaSHandler;

import java.util.*;

public class TenancyManager {
  ObjectLocators Locator = null;
  boolean CheckVisibility = true;
  Set<String> callbackTokens = new HashSet<>();
  Set<String> pathTokens = new HashSet<>();

  public TenancyManager(ObjectLocators ol, SensoraaSHandler sh) throws Exception {
    Locator = ol;
  }

  Party getContextTenancy(Object[] extCxt) throws SensoraaSException, TException {
	Party res = null;
    if (Locator.useDB) {
      res = Locator.AuthMgr.Pool.getContextTenancy(extCxt);
    }
    return res;
  }
  
    void addContact(String value, boolean validated, Object[] extCxt) throws SensoraaSException {
        if (Locator.useDB && value != null && !value.isBlank()) {
            Locator.AuthMgr.Pool.insertPartyContact(value, validated, extCxt);
        }
    }

    void addRole(String roleType, String name, String contact, PrivilegeSet privs, String contactType, Object[] extCxt) throws SensoraaSException {
        if (Locator.useDB && StringUtils.isNotEmpty(name) && StringUtils.isNotEmpty(contact)) {
            Locator.AuthMgr.Pool.insertPartyRole(roleType, name, contact, privs, contactType, extCxt);
        }
    }

    public void addTenancy(String name, String manager, Object[] extCxt) throws SensoraaSException {
        /* @what - A tenancy is a role/group that owns roles and has tenancy create/update/delete privileges */
        if (Locator.useDB && name != null && manager != null) {
            Locator.AuthMgr.Pool.insertTenancy(name, manager, extCxt);
        }
    }

    void addPrivileges(String role, PrivilegeSet privs, Boolean validatePrivileges, Object[] extCxt) throws SensoraaSException {
        if (Locator.useDB && StringUtils.isNotEmpty(role) && Objects.nonNull(privs)) {
            Locator.AuthMgr.Pool.addPrivileges(role, privs, validatePrivileges, extCxt);
        }
    }

    void addAuthority(String password, String contact, Boolean validatePrivileges, Object[] extCxt) throws SensoraaSException {
        if (Locator.useDB && StringUtils.isNotEmpty(password) && StringUtils.isNotEmpty(contact)) {
            Locator.AuthMgr.Pool.insertAuthority(password, contact, validatePrivileges, extCxt);
        }
    }

    void mapDevicesAndNetworksToPartyRole(String role, List<String> networks, List<String> devices, Object[] extCxt) throws SensoraaSException, TException {
        if (Locator.useDB && StringUtils.isNotEmpty(role)) {
            Locator.AuthMgr.Pool.insertDeviceNetworkRoleMapping(role, networks, devices, extCxt);
        }
    }

    int assignDevicesAndNetworksToPartyRole(String role, Map<String, List<String>> networkDeviceMaps, Object[] extCxt) throws SensoraaSException, TException {
        if (Locator.useDB && StringUtils.isNotEmpty(role)) {
            return Locator.AuthMgr.Pool.assignDevicesAndNetworksToPartyRole(role, networkDeviceMaps, extCxt);
        } else {
            return 0;
        }
    }
}
