// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

/*
 @what - Device Persistence Interface

 */

package sensoraas_api.db;

import java.sql.ResultSet;
import java.util.List;
import sensoraas_api.api.Privileges;
import sensoraas_api.api.SensoraaSErrorLevels;
import sensoraas_api.api.SensoraaSErrorNos;
import sensoraas_api.api.SensoraaSException;
import sensoraas_api.handler.AuthourisationManager.ExtendedContext;
import sensoraas_api.handler.ObjectLocators;
import sensoraas_api.handler.PartyRole;

public class SensoraaSPool {
  ObjectLocators Locator = null;
  DBConnection conn = new DBConnection();
  String Status[] = {"active", "deleted" };
  
  public SensoraaSPool(ObjectLocators ol) {
    Locator = ol;
  }
  
  boolean connect() {
	boolean res = conn.connectToDatabase(Locator.conf, "database");
    return res;
  }
  
  int resultCount(ResultSet r) throws Exception {
	int res = -1;
	r.next();
	res = r.getInt(1);
	return res;
  }
  
  PartyRole usePartyRole(Object[] extCxt, Privileges prefer) throws SensoraaSException {
    PartyRole res = null;
    PartyRole by = null;
    
	List<PartyRole> prl = Locator.AuthMgr.getController(extCxt, prefer);
	if (prl == null || prl.size() == 0) {
	  by = (PartyRole)extCxt[ExtendedContext.PARTYROLE];
	} else if (prl != null) {
	  if (prl.size() == 1) {
		by = (PartyRole)extCxt[ExtendedContext.PARTYROLE];  
	  } else if (prl.size() == 2) {
		if (prl.get(0).primaryContact.contactid.equals(prl.get(1).primaryContact.contactid)) {
		  // top role and lower role have same contact so use high level role as "owner"
		  by = (PartyRole)extCxt[ExtendedContext.PARTYROLE];
		} else {
		  // otherwise use over-riding role
		  by = prl.get(1);
		}
	  } else {
		// throw exception has have ambiguity of owner
		throw new SensoraaSException(SensoraaSErrorNos.AMBIGUOUS_CONTROLLER,
		                  new String("Multiple candidate 'Controllers', unable to resolve abiguity."), SensoraaSErrorLevels.ERR);
	  }
	}
	if (by != null) {
	  res = by;
	}
    return res;
  }

  String selectTenantObjectSQL(String res, String obj, String objid, String extra, String pv, PartyRole pr) {
	StringBuilder qm = new StringBuilder("select " + res + " from " + obj + " ob");
	if (extra != null) {
	  qm.append(extra);
	}
	qm.append(" inner join party_role__device_info__device_network__party_role__location prdidnl on prdidnl." + objid + " = ob." + objid +
	  		    " inner join party_role upr on upr.partyid = prdidnl.partyid" +
	    	    " left join party_role__privileges uprpv" +
	    		"  inner join privileges upv on upv.privid = uprpv.privid" +
	    		" on uprpv.partyid = upr.partyid" +
	    	    " left join party_role__privileges gprpv" +
	    		"  inner join party_role__party_role super on super.partyid = gprpv.partyid" +
	    	    "  inner join party_role__party_role sub on sub.partyid = super.counter_partyid" +
	    		"  inner join party_role gpr on gpr.partyid = super.partyid" +
	    		"   and gpr.role = 'GROUP'" +
	    	    "  inner join privileges gpv on gpv.privid = gprpv.privid" +
	    		" on gprpv.partyid = upr.partyid" +
	    		  " where upr.partyid ='" + pr.partyid + "' and upr.status = 'active'" +
	    	      " and (gpv.name in ('ALL', '" + pv + "') or upv.name in ('ALL', '" + pv + "'))");    
    return qm.toString();
  }
  
  String selectPartyRoleWithPrivilegesSQL(PartyRole pr, String res, String pv) {

    String qm = new String("select " + res + " from party_role upr" +
		    " left join party_role__privileges uprpv" +
			"  inner join privileges upv on upv.privid = uprpv.privid" +
			" on uprpv.partyid = upr.partyid" +
		    " left join party_role__privileges gprpv" +
			"  inner join party_role__party_role super on super.partyid = gprpv.partyid" +
		    "  inner join party_role__party_role sub on sub.partyid = super.counter_partyid" +
			"  inner join party_role gpr on gpr.partyid = super.partyid" +
			"   and gpr.role = 'GROUP'" +
		    "  inner join privileges gpv on gpv.privid = gprpv.privid" +
			" on gprpv.partyid = upr.partyid" +
			  " where upr.partyid ='" + pr.partyid + "' and upr.status = 'active'" +
		      " and (gpv.name in ('ALL', '" + pv + "') or upv.name in ('ALL', '" + pv + "'))");
	return qm;
  }
}
