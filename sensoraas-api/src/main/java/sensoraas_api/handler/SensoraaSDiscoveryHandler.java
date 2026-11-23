// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

/*
 @purpose Thrift Device Discovery Server Prototype
 
*/

package sensoraas_api.handler;

import java.lang.String;
import java.util.List;
import org.apache.thrift.TException;
import sensoraas_api.api.*;

public class SensoraaSDiscoveryHandler implements SensorAsAService.Iface {
  // RWLock rwlock = new RWLock();	
  DeviceManager DevManager = null;
  SensoraaSHandler handler = null;
  // AuthourisationManager AuthManager = null;

  public SensoraaSDiscoveryHandler(DeviceManager dm, SensoraaSHandler sh) {
	super();
	handler = sh;
	DevManager = dm;
  }
  
  Object[] checkContext(SensoraaSContext cxt) throws SensoraaSException {
    return handler.checkContext(cxt);
  }
  
  @Override
  public SensoraaSContext establishContext(AppOrgRoleContext delegatedRole, String notify_uri)
		   throws SensoraaSException, TException {
   return handler.establishContext(delegatedRole, notify_uri);
  }

  @Override
  public int authourity(Party agent, Party rep, String auth, SensoraaSContext cxt) throws SensoraaSException, TException {
	return handler.authourity(agent, rep, auth, cxt);
  }
  
  @Override
  public void addNetwork(DeviceNetwork net, SensoraaSContext cxt) throws SensoraaSException, TException {
  	Object[] extCxt = checkContext(cxt);
  	handler.writeLock();
  	try {
  	  DevManager.addNetwork(net, extCxt);
  	} finally {
      handler.writeUnlock();
  	}
  }
 
  
  @Override
  public String addDevice(DeviceInfo details, DeviceNetwork toNet, SensoraaSContext cxt)
	              throws SensoraaSException, TException {
    Object[] extCxt = checkContext(cxt);
    handler.writeLock();
    try {
      return DevManager.addDevice(details, toNet, extCxt);
    } finally {
      handler.writeUnlock();
    }
  }

  @Override
  public void updateDeviceIPAddress(PhysAddr phys_details, IPAddress addr,
		        SensoraaSContext cxt) throws SensoraaSException, TException {
	Object[] extCxt = checkContext(cxt);
	handler.writeLock();
	try {
	  DevManager.updateDeviceIPAddress(phys_details, addr, extCxt);
	} finally {
      handler.writeUnlock();
	}
  }

  @Override
  public List<DeviceInfo> findDevices(DeviceProfile devtype, DeviceLocation in_location,
    DeviceNetwork in_network, SensoraaSContext cxt) throws SensoraaSException, TException {	  
	Object[] extCxt = checkContext(cxt);
	
	handler.readLock();
	try {
	  return DevManager.findDevices(devtype, in_location, in_network, extCxt);
	} finally {
	  handler.readUnlock();
	}
  }

    @Override
    public DeviceInfo findDeviceByPhysAddr(PhysAddr phys_details, SensoraaSContext cxt) throws SensoraaSException, TException {
        Object[] extCxt = checkContext(cxt);

        handler.readLock();
        try {
            return DevManager.findDeviceByPhysAddr(phys_details, extCxt);
        } finally {
            handler.readUnlock();
        }
    }

    @Override
  public String registerToDevice(String uid, String notify_uri, SensoraaSContext cxt)
		   throws SensoraaSException, TException {
    Object[] extCxt = checkContext(cxt);
    
    handler.writeLock();
    try {
      return DevManager.registerToDevice(uid, notify_uri, extCxt);
    } finally {
      handler.writeUnlock();
    }
  }

  @Override
  public void unregisterFromDevice(String uid, String notify_uri, String authToken,
		        SensoraaSContext cxt) throws SensoraaSException, TException {
    Object[] extCxt = checkContext(cxt);
    handler.writeLock();
    try {
      DevManager.unregisterFromDevice(uid, notify_uri, authToken, extCxt);
    } finally {
      handler.writeUnlock();
    }
  }

  @Override
  public List<IPAddress> getIPAddresses(String uid, SensoraaSContext cxt)
		   throws SensoraaSException, TException {
    Object[] extCxt = checkContext(cxt);
    handler.readLock();
    try {
      return DevManager.getIPAddresses(uid, extCxt);
    } finally {
      handler.readUnlock();
    }
  }

  @Override
  public List<String> requestDevicePassThrough(String uid, String getconfig, 
		  PassThroughArgs passargs, String notify_uri, SensoraaSContext cxt) throws SensoraaSException, TException {
	Object[] extCxt = checkContext(cxt);
	handler.readLock();
	try {
	  return DevManager.requestDevicePassThrough(uid, getconfig, passargs, notify_uri, extCxt);
	} finally {
	  handler.readUnlock();
	}
  }
  
  @Override
  public List<ConnectPath> establishExternalPath(String uid, String purpose, PathType type, AccessType access,
		                                         SourceCharacteristics want, SensoraaSContext cxt)
			throws SensoraaSException, TException {
    Object[] extCxt = checkContext(cxt);
    handler.writeLock();
    try {
      return DevManager.establishExternalPath(uid, purpose, type, access, want, extCxt);
    } finally {
      handler.writeUnlock();
    }
  }

  @Override
  public void closePaths(List<ConnectPath> paths, SensoraaSContext cxt)
			    throws SensoraaSException, TException {
    Object[] extCxt = checkContext(cxt);
    handler.writeLock();
    try {
      DevManager.closePaths(paths, extCxt);
    } finally {
      handler.writeUnlock();
    }
  }

  @Override
  public void updateSubscriptionDetails(String IMEI, String IMSI, Party account, DeviceNetwork in_network,
                SensoraaSContext cxt) throws SensoraaSException, TException {
    Object[] extCxt = checkContext(cxt);
    handler.writeLock();
    try {
      DevManager.updateSubscriptionDetails(IMEI, IMSI, account, in_network, extCxt);
    } finally {
      handler.writeUnlock();
    }
  }
  
  @Override
  public void updateLocationInstallDetails(DeviceInfo details, Party account, DeviceNetwork in_network,
                DeviceLocation dev_location, SensoraaSContext cxt) throws SensoraaSException, TException {	  
    Object[] extCxt = checkContext(cxt);
    handler.writeLock();
    try {
      DevManager.updateLocationInstallDetails(details, account, in_network, dev_location, extCxt);
    } finally {
      handler.writeUnlock();
    }
  }

  @Override
  public List<DeviceNetwork> getDeviceNetworks(SensoraaSContext cxt) throws SensoraaSException, TException {
	List<DeviceNetwork> netRes = null;
	Object[] extCxt = checkContext(cxt);
	handler.readLock();
	try {
	  return DevManager.getDeviceNetworks(extCxt);
	} finally {
	  handler.readUnlock();
	}
  }


  @Override
  public void addProxy(PhysAddr phys_dev, PhysAddr phys_proxy, SensoraaSContext cxt) throws SensoraaSException, TException {
	Object[] extCxt = checkContext(cxt);
	handler.writeLock();
	try {
	  DevManager.addProxy(phys_dev, phys_proxy, extCxt);
	} finally {
	  handler.writeUnlock();
	}
  }
  
  @Override
  public void removeProxy(PhysAddr phys_dev, SensoraaSContext cxt) throws SensoraaSException, TException {
	Object[] extCxt = checkContext(cxt);
	handler.writeLock();
	try {
	  DevManager.removeProxy(phys_dev, extCxt);
	} finally {
	  handler.writeUnlock();
	}
  }
  
  @Override
  public void load(String dumpFile, boolean fromJSON, SensoraaSContext cxt) throws SensoraaSException, TException {
	Object[] extCxt = checkContext(cxt);
    handler.writeLock();
    try {
	  DevManager.load(dumpFile, fromJSON, extCxt);
    } finally {
      handler.writeUnlock();
    }
  }

  @Override
  public void dump(boolean toConsole, String dumpFile, boolean toJSON, SensoraaSContext cxt) throws SensoraaSException, TException {
	boolean toFile = dumpFile !=null && dumpFile.isBlank() == false;
	Object[] extCxt = checkContext(cxt);
	DevManager.dump(toConsole, dumpFile, toJSON, extCxt);
  }

  @Override
  public void updateVisibility(String devID, DeviceNetwork net, List<String> rights, SensoraaSContext cxt)
	       throws SensoraaSException, TException {
	Object[] extCxt = checkContext(cxt);
	handler.writeLock();
	try {
	  DevManager.updateVisibility(devID, net, rights, extCxt);
	} finally {
	  handler.writeUnlock();
	}
  }
}
