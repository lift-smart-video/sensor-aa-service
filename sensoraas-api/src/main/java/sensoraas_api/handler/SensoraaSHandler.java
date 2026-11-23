// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

package sensoraas_api.handler;

import org.apache.thrift.TException;

import sensoraas_api.api.AppOrgRoleContext;
import sensoraas_api.api.Party;
import sensoraas_api.api.SensoraaSContext;
import sensoraas_api.api.SensoraaSException;
import sensoraas_api.util.RWLock;

public class SensoraaSHandler {
  RWLock rwlock = new RWLock();	
  public AuthourisationManager AuthManager = null;
  
  public SensoraaSHandler(AuthourisationManager am) {
    AuthManager = am;
  }
  
  public Object[] checkContext(SensoraaSContext cxt) throws SensoraaSException {
    Object[] res = new Object[5];
	res[4] = cxt;
	AuthManager.checkContext(res);
	return res;
  }
  
  public SensoraaSContext establishContext(AppOrgRoleContext delegatedRole, String notify_uri)
		   throws SensoraaSException, TException {
    return AuthManager.establishContext(delegatedRole, notify_uri, rwlock);
  }
  
  public int authourity(Party agent, Party rep, String auth, SensoraaSContext cxt) throws SensoraaSException, TException {
	int res = AuthManager.authourity(agent, rep, auth, cxt);
	return res;
  }
  
  public void writeLock() {
    rwlock.writeLock();
  }
  
  public void writeUnlock() {
    rwlock.writeUnlock();
  }
  
  public void readLock() {
    rwlock.readLock();
  }
  
  public void readUnlock() {
    rwlock.readUnlock();
  }

  public String generatePasswordHash(String password) {
    return AuthManager.generatePasswordHash(password);
  }
}
