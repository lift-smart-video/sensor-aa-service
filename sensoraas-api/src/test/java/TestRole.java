// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;

import fence.util.ConfigurationData;
import sensoraas_api.api.AppOrgRoleContext;
import sensoraas_api.api.Party;
import sensoraas_api.api.PrivilegeSet;
import sensoraas_api.api.Privileges;
import sensoraas_api.api.Roles;
import sensoraas_api.api.SensoraaSContext;
import sensoraas_api.handler.AuthourisationManager;
import sensoraas_api.handler.DeviceLocator;
import sensoraas_api.handler.ObjectLocators;
import sensoraas_api.handler.SensoraaSHandler;
import sensoraas_api.tenancy.SensoraaSTenancyHandler;
import sensoraas_api.tenancy.TenancyManager;

public class TestRole {
  static String DefaultNetwork = "__default__";
  DeviceLocator DevLoc = new DeviceLocator(null);

  public static void main(String[] argv) {
    ConfigurationData conf = new ConfigurationData(argv);
    ObjectLocators locator = ObjectLocators.createLocator(conf);
    AuthourisationManager am = new AuthourisationManager(locator);
    SensoraaSContext cxt = null;
    AppOrgRoleContext role = null;
    SensoraaSHandler sh = new SensoraaSHandler(am);
    TenancyManager tm = null;
    SensoraaSTenancyHandler th = null;
    Object[] cmd = null;
    
    try {
    	
      tm = new TenancyManager(locator, sh);
      th = new SensoraaSTenancyHandler(tm, sh);
      
      cmd = action();
      while (! (cmd == null || cmd[0].equals("q"))) {
        System.out.println(">> Got: '" + cmd[0] + "'");
        
        switch ((String)cmd[0]) {
          case "l": role = new AppOrgRoleContext();
                    role.agent = new Party();
                    role.agent.role = Roles.valueOf((String)cmd[1]);
                    role.agent.name = (String)cmd[2];
                    role.authority = (String)cmd[3];
        	        cxt = th.establishContext(role, null);
        	        break;
          case "ac": boolean validated = Boolean.parseBoolean((String)cmd[2]);
                     th.addContact((String)cmd[1], validated, cxt);
                     break;
          case "at": th.addTenancy((String)cmd[1], (String)cmd[2], cxt);
        	         break;
          case "ag": Party tenancy = th.getContextTenancy(cxt);
                     th.addGroupRole((String)cmd[1], tenancy.getContact(), (PrivilegeSet)cmd[2], cxt);
                     break;
        }
        cmd = action();
      }
    } catch (Exception ex) {
      ex.printStackTrace();
    }
  }
		  
  static Object[] action() throws IOException {
    Object[] res = null;
    String line1 = null, line2 = null;
    String[] parts = null;

    System.out.println("Options: l - login, ac - add contact, at - add tenant ...");
    System.out.println(" ar - add role, ag - add group, q - quit ...");
    System.out.print(">> ");
    
    BufferedReader reader = new BufferedReader(new InputStreamReader(System.in));
    line1 = reader.readLine();

    if (line1 != null) {
      switch (line1) {
        case "l": System.out.print(" Enter (role, name, password): "); 
                  line2 = reader.readLine();
                  parts = line2.split(",");
                  if (parts != null && parts.length == 3) {
                    res = new String[4];
                    res[0] = line1;
                    res[1] = parts[0];
                    res[2] = parts[1];
                    res[3] = parts[2];
                  }
                  break;
        case "ac": System.out.print(" Enter (email,boolean): ");
                   line2 = reader.readLine();
                   parts = line2.split(",");
                   if (parts != null && parts.length == 2) {
                     res = new String[3];
                     res[0] = line1;
                     res[1] = parts[0];
                     res[2] = parts[1];
                   }
                   break;
        case "at": System.out.print(" Enter (tenant,contact): ");
                   line2 = reader.readLine();
                   parts = line2.split(",");
                   if (parts != null && parts.length == 2) {
                     res = new String[3];
                     res[0] = line1;
                     res[1] = parts[0];
                     res[2] = parts[1];
                   }
                   break;
        case "ag": System.out.print(" Enter (group[,privs...]); ");
                   line2 = reader.readLine();
                   parts = line2.split(",");
                   if (parts != null) {
                	 PrivilegeSet priv = new PrivilegeSet();
                	 if (parts.length > 1) {
                	   for (int i = 0; i < parts.length - 1; i++) {
                		 priv.addToPrivileges(Privileges.valueOf(parts[i+1]));
                	   }
                	 }
                     res = new String[3];
                     res[0] = line1;
                     res[1] = parts[0];
                     res[2] = priv;                    
                   }
                   break;
                   
      }
    }
    return res;
  }
}
