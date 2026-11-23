# LIFT Sensor-as-a-Service

Deep Recognition AI at Edge / Sensor-as-a-Service PoC

## Getting started

This project is based on Apache Thrift

This uses:
- Thrift IDL (Interface Definition Language) to define API for "Tenacy & Device Discovery" service

Generation of the Java Server Stub code is by invoking thrfit IDL compiler:
- thrift -gen java -o <DIR for Generated Sources> lab-disovery.thrift

The thrift server handler is provided by:
- SensoraaSDisoveryHandler

The SensoraaSDiscoveryHandler implements the generated (abstract) interface file:
- SensoraaSDiscovery.Iface

The (Thrift Binary Protocol) server is then just based on boiler plate thrift code.
There is also a Embedded Jetty server which provides HTTP/JSON transport option.


## Integrate with your tools

This project includes Eclipse / Maven configuration and settings file

To install thrift on Ubuntu: sudo apt install thrift-complier

To install thrift python3 library on Ubuntu: sudu apt install python3-thrift

Javascript UI requires nodejs

To install nodejs Javascript environment: sudo apt install nodejs npm

Other tools used include: postgresql and PostGIS (note installing postgis brings in postgressql 14)

To install the DB tools: sudo apt install postgis postgresql-contrib

To initialise postgresql you need to run the "initdb" command (not needed on ubuntu 22.04)

The java clients for these are provided via Maven dependencies

To run server (java) & javascript/python clients ensure you have a correctly setup ini file:
- "lib-disovery.ini" (old) / sensoraas-api.ini (new) file

NOTE: javascript requires that the generated thrift types/serivce code is sitting in same directory tree as UI/UTIL code

So:
- generate the thrift JavaScipt with output flag -o <YOUR-BASE>/src/main/javascript/
- one up from ui, so ui code uses es6 import/export and thrift uses node require (commonjs) 

Other javascript caveats:
- use "-gen js:node,es6
- note: ui is run as "type": "module" while thrift generated types are run as "type": "commonjs"


The lab-discovery components include:
- Java Server (Embedded Jetty or Native Thrift)
- Javascript Util to load data etc into server
- Javascript UI to allow you to see what is loaded and details of the devices


ONVIF & Metro / Apache CXF - Camera (Devices) request are via SOAP with pay-load defined via WSDL. So client requests are via JAX-WS.

JAX-WS is via either Jakarta / Metro Reference Implementation (RI) or Apache CXF V4.

The ONVIF WSDL is here: http://www.onvif.org/ver10/device/wsdl/devicemgmt.wsdl

This WSDL can be used to generate Client interface via Apache CXF (wsdl2java tool) or Metro (wsimport).
However the WSDL is not directly usable by CXF or Metro tools, so it was downloaded and patched vi script.
There is also script to generate JAXB Binding Customisation script and run wsimport tool.

These tools are taken from "onvif-relay" project, setup to allow collaboration on ONVIF with TRU Recognition. See: https://github.com/zebity/onvif-relay

The Jakarta Metro Tool are documented here: https://eclipse-ee4j.github.io/metro-jax-ws/

The Apache CXF Tools are here: https://cxf.apache.org/

You can do testing of JAX-WS interfaces using "SOAPUI: tool here: https://www.soapui.org/

NOTE: Downloaded / patched ONVIF WSDL is in: src/main/resources/META-INF/wsdl/www.onvif.org

To use generated code requires inclusion of maven: javax/jakarta dependencies (see POM.XML)

SSL & Certificates - to support digital signing of user Context and server SSL connection, sensoraas-api users certificates which are stored in "java key store" (JKS).
Currently there are two certifcates used:
- liftkeypair - for digtial signing
- liftssl - for SSL connection

The following keytool comments were used to generate these:
- liftkeypair: sudo keytool -genkeypair -alias liftkeypair -keyalg RSA -keysize 2048 -dname "CN=LIFT Admin,OU=ONE/LIFT,O=LiftOrg,L=Melbourne,S=Victoria,C=Australia" -validity 365 -storetype pkcs12 -keystore /home/USER/etc/lift-keystore.jks -storepass LIFT123
- liftssl: sudo keytool -keystore /home/USER/etc/lift-keystore.jks -storepass LIFT123 -alias liftssl -genkeypair -keyalg RSA -keysize 2048 -validity 365 -storetype pkcs12 -dname "CN=lift" -ext san=dns:localhost,dns:lift,dns:diamond,ip:192.168.73.120,ip:127.0.0.1 

To list the certicates in the keystore:
- list: sudo keytool -keystore /home/jbh/etc/lift-keystore.jks -storepass LIFT123 -list
 

## Running - Sensor-as-as-Service API

The Sensor-as-a-Service API Server is a PoC.
This is not package software that can be executed by doing and install and then running it.

To run the software will you need to:
1. Clone Git Repositories (lab-discovery & onvif-relay)
2. Install Eclipse Java Development Environment (currently crashes when packaged into a jar, but runs fine in Eclipse)
3. Install or have access to a PostgreSQL database
4. From Eclipse import the lab-discovery & onvif-relay maven projects
5. From Eclipse configure executable Java programs for:
 - lab-discovery/sensoraas-api/src/main/java/sensoraas_api.server/EmbeddedJettyServer.java
 - onvif-relay/onvif-cxf-relay/src/main/java/onvif_relay.relay.server/EmbeddedJettyJakRelay.java
 - onvif-relay/onvif-device/onvif-jak-device/src/main/java/onvif_relay.server/EmbeddedJettyJakDevice.java
6. Setup the sensoraas-app.ini file to reflect your configuration
7. Run JDK keytool utility to setup keystore:
- Example: sudo keytool -genkeypair -alias liftkeypair -keyalg RSA -keysize 2048 -dname "CN=LIFT Admin,OU=ONE/LIFT,O=LiftOrg,L=Melbourne,S=Victoria,C=Australia" -validity 365 -storetype pkcs12 -keystore /home/USER/etc/lift-keystore.jks -storepass LIFT123
8. Run the database generation scripts to setup database
9. Run the TestRole.java test program to login and do initial set of password
10. Ensure your ini file passwords for db, admin user and keystore all aligned with what you did above
11. Start the three servers
12. Run the loader utilty = /lab-discovery/sensoraas-uu/src/main/javascript/util/sensoraas-uu-uti.js
13. Run the UI server - /lab-discovery/sensoraas-uu/src/main/javascript/ui/sensoraas-uu-ui.js 

## License

This code base is licensed under the MIT license.

## Acknowledgment

This project was developed as a prototype for demonstration purposes at Ericsson AB.

