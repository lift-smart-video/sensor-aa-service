// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

package sensoraas_api.util;

import java.net.URI;

import org.apache.http.HttpHost;
import org.apache.http.HttpStatus;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.client.utils.URIBuilder;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClientBuilder;
import org.apache.http.impl.client.HttpClients;

import fence.util.ConfigurationData;
import sensoraas_api.api.SensoraaSErrorLevels;
import sensoraas_api.handler.DiscoveryErrors;

public class ThriftLogger {
  ConfigurationData confData = null;
  SensoraaSErrorLevels logLevel = SensoraaSErrorLevels.ERR;
  CloseableHttpClient client = null;
  String maintain = null;
  String URL = null;
  
  public ThriftLogger(ConfigurationData cf, SensoraaSErrorLevels Level) {
    confData = cf;
    logLevel = Level;
    maintain = confData.getItem("logger", "maintain");
    

    String host = confData.getItem("logger", "host");
    String port = confData.getItem("logger", "port");
    String request = confData.getItem("logger", "post-log");
    
    URL = "http://" + host + ":" + port + request; 
  
  }
  
  void logRequest(String method, String request) {

    if (logLevel.getValue() > SensoraaSErrorLevels.NOTICE.getValue()) {
      	
    }
  }
  
  void open() {
    String proxy = confData.getItem("logger", "proxy");
    String proxyport = confData.getItem("logger", "proxy-port");
  
    try {
	
	  if (proxy != null && (! proxy.isBlank())) {
	    HttpHost httpProxy = new HttpHost(proxy, Integer.valueOf(proxyport), HttpHost.DEFAULT_SCHEME_NAME);
	    client = HttpClientBuilder.create().setProxy(httpProxy).build();
	  } else {
        client = HttpClients.createDefault();
	  }
    } catch (Exception e) {
      // TODO Auto-generated catch block
    	  e.printStackTrace();
    }        
  }

  public void close() throws Exception {
	client.close();
  }
  
  public void sendLog(String logThis) {
	  
	if (! maintain.equals("maintain")) {
	  open();
	}
	
	try {

	  // Add Headers
	  URI uri = new URIBuilder(URL).build();
			  
	  HttpPost httpPost = new HttpPost(uri);

	  StringEntity entity = new StringEntity(logThis);
	  httpPost.setEntity(entity);
	  httpPost.setHeader("Accept", "application/json");
	  httpPost.setHeader("Content-type", "application/json");
	  
	  CloseableHttpResponse response = client.execute(httpPost);

	  int statusCode = response.getStatusLine().getStatusCode();

	  if (statusCode == HttpStatus.SC_OK || statusCode == HttpStatus.SC_CREATED || statusCode == HttpStatus.SC_ACCEPTED) {
	    System.out.println("DBG>> senLog, statusCode: " + Integer.toString(statusCode));
	  } else {
		System.out.println("ERR>> senLog, statusCode: " + Integer.toString(statusCode)); 
	  }

	  response.close();
	  if (! maintain.equals("maintain")) {
		close();
	  }
	} catch (Exception ex) {
      // TODO Auto-generated catch block
      ex.printStackTrace();
    }
  }
}