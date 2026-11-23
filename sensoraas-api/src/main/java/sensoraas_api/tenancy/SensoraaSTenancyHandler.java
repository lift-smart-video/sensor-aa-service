// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

/*
 @purpose Thrift Device Discovery Server Prototype
 
*/

package sensoraas_api.tenancy;

import org.apache.thrift.TException;
import sensoraas_api.api.*;
import sensoraas_api.handler.SensoraaSHandler;

import java.util.Collections;
import java.util.List;
import java.util.Map;

public class SensoraaSTenancyHandler implements SensorAsAServiceTenancy.Iface {
    // RWLock rwlock = new RWLock();
    SensoraaSHandler handler = null;
    TenancyManager TenancyManager = null;
    // AuthourisationManager AuthManager = null;

    public SensoraaSTenancyHandler(TenancyManager tm, SensoraaSHandler sh) {
        super();
        handler = sh;
        TenancyManager = tm;
    }

    Object[] checkContext(SensoraaSContext cxt) throws SensoraaSException {
        return handler.checkContext(cxt);
    }

    @Override
    public SensoraaSContext establishContext(AppOrgRoleContext agent, String notify_uri) throws SensoraaSException, TException {
        return handler.establishContext(agent, notify_uri);
    }

    @Override
    public int authourity(Party agent, Party rep, String auth, SensoraaSContext cxt) throws SensoraaSException, TException {
        return handler.authourity(agent, rep, auth, cxt);
    }

    @Override
    public void addContact(String value, boolean validated, SensoraaSContext cxt) throws SensoraaSException, TException {
        Object[] extCxt = checkContext(cxt);
        handler.writeLock();
        try {
            TenancyManager.addContact(value, validated, extCxt);
        } finally {
            handler.writeUnlock();
        }
    }

    @Override
    public void validateContact(String value, SensoraaSContext cxt) throws SensoraaSException, TException {
        // TODO Auto-generated method stub

    }

    @Override
    public void addUserRole(String name, String contact, PrivilegeSet privs, SensoraaSContext cxt)
            throws SensoraaSException, TException {
        // TODO Auto-generated method stub
        Object[] extCxt = checkContext(cxt);
        handler.writeLock();
        try {
            TenancyManager.addRole("USER", name, contact, privs, "PRIMARY", extCxt);
        } finally {
            handler.writeUnlock();
        }
    }

    @Override
    public void addTenancy(String name, String manager, SensoraaSContext cxt) throws SensoraaSException, TException {
        Object[] extCxt = checkContext(cxt);
        handler.writeLock();
        try {
            TenancyManager.addTenancy(name, manager, extCxt);
        } finally {
            handler.writeUnlock();
        }
    }

    @Override
    public void removeTenancy(String name, boolean all, SensoraaSContext cxt) throws SensoraaSException, TException {
        // TODO Auto-generated method stub

    }

    @Override
    public void addGroupRole(String name, String contact, PrivilegeSet privs, SensoraaSContext cxt)
            throws SensoraaSException, TException {
        // TODO Auto-generated method stub
        Object[] extCxt = checkContext(cxt);
        handler.writeLock();
        try {
            TenancyManager.addRole("GROUP", name, contact, privs, "PRIMARY", extCxt);
        } finally {
            handler.writeUnlock();
        }
    }

    @Override
    public void addApplicationRole(String name, String contact, PrivilegeSet privs, SensoraaSContext cxt)
            throws SensoraaSException, TException {
        // TODO Auto-generated method stub
        Object[] extCxt = checkContext(cxt);
        handler.writeLock();
        try {
            TenancyManager.addRole("APP_PROVIDER", name, contact, privs, "PRIMARY", extCxt);
        } finally {
            handler.writeUnlock();
        }
    }

    @Override
    public void addToGroup(String parent, String child, SensoraaSContext cxt) throws SensoraaSException, TException {
        // TODO Auto-generated method stub

    }

    @Override
    public void removeupFromGroup(String parent, String child, SensoraaSContext cxt) throws SensoraaSException, TException {
        // TODO Auto-generated method stub

    }

    @Override
    public void addPrivileges(String role, PrivilegeSet privs, SensoraaSContext cxt) throws SensoraaSException, TException {
        // TODO Auto-generated method stub
        Object[] extCxt = checkContext(cxt);
        handler.writeLock();
        try {
            TenancyManager.addPrivileges(role, privs, Boolean.TRUE, extCxt);
        } finally {
            handler.writeUnlock();
        }
    }

    @Override
    public void removePrivileges(String role, PrivilegeSet privs, SensoraaSContext cxt)
            throws SensoraaSException, TException {
        // TODO Auto-generated method stub

    }

    @Override
    public void load(String dumpFile, boolean json, SensoraaSContext cxt) throws SensoraaSException, TException {
        // TODO Auto-generated method stub

    }

    @Override
    public void dump(boolean toConsole, String dumpFile, boolean json, SensoraaSContext cxt)
            throws SensoraaSException, TException {
        // TODO Auto-generated method stub

    }

    @Override
    public void addAuthority(String password, String contact, SensoraaSContext cxt) throws SensoraaSException, TException {
        Object[] extCxt = checkContext(cxt);
        handler.writeLock();
        try {
            String hashPassword = handler.generatePasswordHash(password);
            contact = "email://" + contact;
            TenancyManager.addAuthority(hashPassword, contact, Boolean.TRUE, extCxt);
        } finally {
            handler.writeUnlock();
        }
    }

    @Override
    public void mapDevicesAndNetworksToPartyRole(String role, List<String> networks, List<String> devices, SensoraaSContext cxt) throws SensoraaSException, TException {
        Object[] extCxt = checkContext(cxt);
        handler.writeLock();
        try {
            TenancyManager.mapDevicesAndNetworksToPartyRole(role, networks, devices, extCxt);
        } finally {
            handler.writeUnlock();
        }
    }

    @Override
    public int assignDevicesAndNetworksToPartyRole(String role, Map<String, List<String>> networkDeviceMaps, SensoraaSContext cxt) throws SensoraaSException, TException {
        Object[] extCxt = checkContext(cxt);
        handler.writeLock();
        try {
            TenancyManager.assignDevicesAndNetworksToPartyRole(role, networkDeviceMaps, extCxt);
        } finally {
            handler.writeUnlock();
        }
        return 0;
    }

    @Override
    public List<Party> findAllUsers(SensoraaSContext cxt) throws SensoraaSException, TException {
        Object[] extCxt = checkContext(cxt);
        handler.writeLock();
        try {
            return Collections.emptyList();
        } finally {
            handler.writeUnlock();
        }
//        return Collections.emptyList();
    }

	@Override
	public Party getContextTenancy(SensoraaSContext cxt) throws SensoraaSException, TException {
	  Party res = null;
	  Object[] extCxt = checkContext(cxt);
	  handler.readLock();
	  try {
		res = TenancyManager.getContextTenancy(extCxt);
	  } finally {
	    handler.readUnlock();
	  }
	  return res;
	}
}
