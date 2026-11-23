// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

/*
 @what Trivial Thrift server to for LabDisovery POC
 
*/

package sensoraas_api.server;

import org.apache.thrift.server.TServer;
import org.apache.thrift.server.TServer.Args;
import org.apache.thrift.server.TSimpleServer;
import org.apache.thrift.transport.TServerSocket;
import org.apache.thrift.transport.TServerTransport;

import fence.util.ConfigurationData;
import sensoraas_api.agent.AgentManager;
import sensoraas_api.api.AppOrgRoleContext;
import sensoraas_api.api.Party;
import sensoraas_api.api.Roles;
import sensoraas_api.api.SensorAsAService;
import sensoraas_api.api.SensoraaSContext;
import sensoraas_api.handler.*;

public class SensorAsAServiceSimpleServer {
  public static SensoraaSDiscoveryHandler handler;
  public static SensorAsAService.Processor<SensoraaSDiscoveryHandler> processor;

  public static void main(String [] args) {
	SensoraaSContext adminCxt = null;
	Thread thread = null;

	try {
	  ConfigurationData confData = new ConfigurationData(args);
      ObjectLocators Locator = ObjectLocators.createLocator(confData);
      AuthourisationManager AuthManager = new AuthourisationManager(Locator);
      SensoraaSHandler BaseHandler = new SensoraaSHandler(AuthManager);
      DeviceManager DevManager = new DeviceManager(Locator, BaseHandler);
      AppOrgRoleContext authAs = new AppOrgRoleContext();

	  authAs.agent = new Party();
	  authAs.agent.contact = confData.getItem("auth_manager", "admin_contact");
	  authAs.agent.name = confData.getItem("auth_manager", "admin_name");
	  authAs.authority = confData.getItem("auth_manager", "admin_authourity");
	  authAs.agent.role = Roles.API_ADMIN;
	  adminCxt = AuthManager.authourise(authAs, null);

      try {
        handler = new SensoraaSDiscoveryHandler(DevManager, BaseHandler);
        processor = new SensorAsAService.Processor<>(handler);


        Runnable simple = new Runnable() {
          public void run() {
            simple(processor);
          }
        };

        thread = new Thread(simple);
        thread.start();


      } catch (Exception ex) {
        ex.printStackTrace();
      }
	} catch (Exception eex) {
	  eex.printStackTrace();
	}
  }

  public static void simple(SensorAsAService.Processor<SensoraaSDiscoveryHandler> processor) {
    try {
      TServerTransport serverTransport = new TServerSocket(9090);
      TServer server = new TSimpleServer(new Args(serverTransport).processor(processor));

      System.out.println("Starting the simple server...");
      server.serve();
    } catch (Exception e) {
      e.printStackTrace();
    }
  }

}
