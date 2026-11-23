// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

/*
 @what - Device Persistence Interface

 */

package sensoraas_api.db;

import java.sql.DriverManager;
import java.util.Properties;

import fence.util.ConfigurationData;

public class DBConnection {
  public java.sql.Connection dbc = null;
  
  public DBConnection() {
  }
    
  boolean disconnect() {
    boolean res = false;
    if (dbc != null) {
      try {
        dbc.close();
      } catch (Exception ex) {
    	System.out.println(ex);
    	System.out.println("ERR>> DBConnection: disconnect - close database failed.");    	
      }
      dbc = null;
      res = true;
    }
    return res;
  }
  
  boolean connectToDatabase(ConfigurationData conf, String section) {
	boolean res = false;
	
	if (dbc == null) {
	  try {
	    Class.forName(conf.getItem(section, "driver"));
	    String url = "jdbc:" + conf.getItem(section, "jdbc") + "://" +
			       conf.getItem(section, "host") + ":" + conf.getItem(section, "port") +
			       "/" + conf.getItem(section, "database");
        Properties props = new Properties();
	    props.setProperty("user", conf.getItem(section, "user"));
	    props.setProperty("password", conf.getItem(section, "password"));
	    dbc = DriverManager.getConnection(url, props);
	    res = true;
	  } catch(Exception e) {
	    System.out.println(e);
	    System.out.println("ERR>> DBConnection: connectToDatabase - Unable to connect to database");
	  }
	} else {
	  res = true;
	}
	return res;
  }
}
