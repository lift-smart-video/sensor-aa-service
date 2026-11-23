// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

/**
@what Embedded Jetty App Server for SensorAsAService Thrift Servlet

@note: See Eclipse Jetty: Programming Guide

*/

package sensoraas_api.server;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;

import org.apache.thrift.protocol.TJSONProtocol;
import org.apache.thrift.protocol.TProtocolFactory;
import org.apache.thrift.protocol.TSimpleJSONProtocol;
import org.eclipse.jetty.server.Server;
import org.eclipse.jetty.servlet.ServletHandler;
import org.eclipse.jetty.servlet.ServletHolder;

import fence.util.ConfigurationData;
import sensoraas_api.api.AppOrgRoleContext;
import sensoraas_api.api.SensoraaSException;
import sensoraas_api.api.Party;
import sensoraas_api.api.Roles;
import sensoraas_api.api.SensorAsAService;
import sensoraas_api.api.SensoraaSContext;
import sensoraas_api.handler.AuthourisationManager;
import sensoraas_api.handler.SensoraaSDiscoveryHandler;
import sensoraas_api.handler.SensoraaSHandler;
import sensoraas_api.handler.DeviceManager;
import sensoraas_api.handler.ObjectLocators;
import sensoraas_api.servlet.DeviceDiscoveryServlet;

public class EmbeddedJettyServer {
  public static SensoraaSDiscoveryHandler handler = null;
  public static SensorAsAService.Processor<SensoraaSDiscoveryHandler> processor = null;
	
  public static void main(String[] args) throws Exception {
    ConfigurationData confData = new ConfigurationData(args);
    ObjectLocators Locator = ObjectLocators.createLocator(confData);
    AuthourisationManager AuthManager = new AuthourisationManager(Locator);
    SensoraaSHandler BaseHandler = new SensoraaSHandler(AuthManager);
	DeviceManager DevManager = new DeviceManager(Locator, BaseHandler);
	AppOrgRoleContext authAs = new AppOrgRoleContext();
	SensoraaSContext adminCxt = null;
	
	authAs.agent = new Party();
	authAs.agent.contact = confData.getItem("auth_manager", "admin_contact");
	authAs.agent.name = confData.getItem("auth_manager", "admin_name");
	authAs.authority = confData.getItem("auth_manager", "admin_authourity");
	authAs.agent.role = Roles.API_ADMIN;
	adminCxt = AuthManager.authourise(authAs, null);
	
	String port = confData.getItem("discovery", "port");
	String encode = confData.getItem("discovery", "encode");
	
    try {
      adminCxt = AuthManager.authourise(authAs, null);
      handler = new SensoraaSDiscoveryHandler(DevManager, BaseHandler);
      processor = new SensorAsAService.Processor<>(handler);

      TProtocolFactory protFact = new TJSONProtocol.Factory();
      if (encode.equals("simple-json")) {
        protFact = new TSimpleJSONProtocol.Factory();
      }
      DeviceDiscoveryServlet srvlet = new DeviceDiscoveryServlet(processor, protFact);
        
      System.out.println("Starting the Jetty server on port: " + port + " encode: " + encode);
        
      Server server = new Server(Integer.parseInt(port));

      ServletHandler srvHandler = new ServletHandler();
      ServletHolder holder = new ServletHolder(srvlet);
      srvHandler.addServletWithMapping(holder, "/api/v1/discover");

      server.setHandler(srvHandler);
      server.start();
      
      // consoleLoop(DevManager, adminCxt);
      
      server.join();
      System.out.println("Stopped the simple server...");
    } catch (Exception ex) {
      ex.printStackTrace();
    }
  }
  
  static public void consoleLoop(DeviceManager dm, SensoraaSContext cxt) {
	boolean stopServer = false;
	String line, path;
	Object[] extCxt = new Object[5];
	extCxt[4] = cxt;
	
	BufferedReader br = new BufferedReader(new InputStreamReader(System.in));
	   
	do {
	  System.out.print("Console: [l]load [d]ump [s]top: ");
	       
	  try {
	    line = br.readLine();
	    if (line.equals("s")) {
	   	  stopServer = true;
	    } else if (line.equals("l")  || line.equals("d")) {

	    System.out.print("Enter file name:");
	      path = br.readLine();

	      if (line.equals("l")) {
	        dm.load(path, true, extCxt);
	      } else {
	        dm.dump(false, path, true, extCxt);
	      }
	    }
	  } catch (IOException ex) {
	    ex.printStackTrace();
	  } catch (SensoraaSException ex) {
	    ex.printStackTrace();
	  }
	} while (! stopServer);     
  }
}
