// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

/*
@what Trivial Thrift server to for LabDisovery POC

*/

package sensoraas_api.server;

import fence.util.ConfigurationData;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.thrift.protocol.TJSONProtocol;
import org.apache.thrift.server.TServer;
import org.apache.thrift.server.TThreadPoolServer;
import org.apache.thrift.transport.TSSLTransportFactory;
import org.apache.thrift.transport.TSSLTransportFactory.TSSLTransportParameters;
import org.apache.thrift.transport.TServerSocket;
import org.apache.thrift.transport.TServerTransport;
import sensoraas_api.api.*;
import sensoraas_api.handler.*;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;

public class SensorAsAServiceServerWithConsole {
    public static SensoraaSDiscoveryHandler handler;
    public static SensorAsAService.Processor<SensoraaSDiscoveryHandler> processor;
    private static final Logger logger = LogManager.getLogger(SensorAsAServiceServerWithConsole.class);

    static public class RunnableServer implements Runnable {
        TServer svr = null;

        RunnableServer(TServer ts) {
            svr = ts;
        }

        @Override
        public void run() {
            svr.serve();
        }
    }

    public static void main(String[] args) {

        // Initialize Log4j
        System.setProperty("log4j.configurationFile", "log4j2.xml");

        // Log a message
        logger.info("Starting the server...");

        Thread srvThread = null;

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
            String keystore = confData.getItem("auth_manager", "key_store");
            String keypass = confData.getItem("auth_manager", "key_pass");

            SensoraaSContext cxt = AuthManager.authourise(authAs, null);
            String encode = confData.getItem("discovery", "encode");
            String transport = confData.getItem("discovery", "transport");
            String port = confData.getItem("discovery", "port");
            String ssl = confData.getItem("discovery", "ssl");
            String sslport = confData.getItem("discovery", "sslport");
            String sslkey = confData.getItem("discovery", "sslkey");

            try {
                handler = new SensoraaSDiscoveryHandler(DevManager, BaseHandler);
                processor = new SensorAsAService.Processor<>(handler);

                TServerTransport serverTransport = null;
                TServerSocket tlsSocket = null;
                TSSLTransportParameters params = null;

                if (transport.equals("http") || transport.equals("https")) {
                    serverTransport = new TServerSocket(Integer.valueOf(port));
                    System.out.println("WARNING - Requested HTTP got Socket");
                } else {
                    if (ssl != null && ssl.equals("true")) {
                        params = new TSSLTransportParameters();
                        params.setKeyStore(keystore, keypass);
                        tlsSocket = TSSLTransportFactory.getServerSocket(Integer.valueOf(sslport), 0, null, params);
                        serverTransport = tlsSocket;
                        port = sslport;
                    } else {
                        serverTransport = new TServerSocket(Integer.valueOf(port));
                    }
                }

                TServer server = null;
                if (encode.equals("json")) {
                    server = new TThreadPoolServer(new TThreadPoolServer.Args(serverTransport)
                            .processor(processor)
                            .protocolFactory(new TJSONProtocol.Factory()));
                } else {
                    server = new TThreadPoolServer(new TThreadPoolServer.Args(serverTransport)
                            .processor(processor));
                }

                System.out.println("Starting multi-thread server, ssl'" + ssl + "' on port: " + port + " with protocol: " + encode);

                srvThread = new Thread(new RunnableServer(server));
                srvThread.start();

                consoleLoop(DevManager, cxt);

                server.stop();

                srvThread.join();

                System.out.println("Stopped the multi-threaded server...");
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        } catch (Exception eex) {
            eex.printStackTrace();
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
                } else if (line.equals("l") || line.equals("d")) {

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
        } while (!stopServer);
    }
}
