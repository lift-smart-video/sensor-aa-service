// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

package sensoraas_api.onvif.client;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import javax.xml.transform.stream.StreamSource;

import org.onvif.ver10.media.wsdl.GetStreamUri;
import org.onvif.ver10.schema.StreamSetup;
import org.onvif.ver10.schema.StreamType;
import org.onvif.ver10.schema.Transport;
import org.onvif.ver10.schema.TransportProtocol;
import org.w3c.dom.Document;
import org.xml.sax.InputSource;

import fence.util.ConfigurationData;
import onvif_relay.relay.converters.JsonRequestResponse;
import onvif_relay.relay.invokers.InvokeOperation;
import sensoraas_api.handler.DeviceProxy;

public class JakDeviceOnvifDetails {
  ConfigurationData conf = null;
  public org.onvif.ver10.device.wsdl.ObjectFactory onvDevFact = new org.onvif.ver10.device.wsdl.ObjectFactory();
  public org.onvif.ver10.media.wsdl.ObjectFactory onvMedFact = new org.onvif.ver10.media.wsdl.ObjectFactory();
  public org.onvif.ver10.schema.ObjectFactory onvSchemaFact = new org.onvif.ver10.schema.ObjectFactory();
  // Map<String, String> subDetailsServers = new HashMap<>();
  Map<String, String> type = new HashMap<>();
  String devDateAndTime = null;
  String gotDateAndTime = null;
  InvokeOperation onvifOps = null;
  protected static boolean spiIsSet = JakDeviceOnvifDetails.setSPI();


  protected static boolean setSPI() {
    System.setProperty("jakarta.xml.ws.spi.Provider", "org.apache.cxf.jaxws.spi.ProviderImpl");
    return false;
  }
    
  public Document stripXMLNS(Document src) {
    Document dest = null;
	String xslt = "<xsl:stylesheet version=\"1.0\" xmlns:xsl=\"http://www.w3.org/1999/XSL/Transform\">"
			+ "  <xsl:template match=\"node()\">"
			+ "    <xsl:copy>"
			+ "      <xsl:apply-templates select=\"node()|@*\" />"
			+ "    </xsl:copy>"
			+ "  </xsl:template>"
			+ "  <xsl:template match=\"*\">"
			+ "    <xsl:element name=\"{local-name()}\">"
			+ "      <xsl:apply-templates select=\"node()|@*\" />"
			+ "    </xsl:element>"
			+ "  </xsl:template>"
			+ "  <xsl:template match=\"@*\">"
			+ "    <xsl:attribute name=\"{local-name()}\">"
			+ "      <xsl:apply-templates select=\"node()|@*\" />"
			+ "    </xsl:attribute>"
			+ "  </xsl:template>"
			+ "</xsl:stylesheet>";
	ByteArrayInputStream xsltStrm = new ByteArrayInputStream(xslt.getBytes());
    
    try {
      TransformerFactory fact = TransformerFactory.newInstance();
      
      Transformer eng = fact.newTransformer(new StreamSource(xsltStrm));
      
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      
      eng.transform(new DOMSource(src), new StreamResult(out));
     
      DocumentBuilder docBuilder = DocumentBuilderFactory.newInstance().newDocumentBuilder();
      dest = docBuilder.parse(new InputSource(out.toString()));
      
    } catch (Exception ex) {
      ex.printStackTrace();
    }
    
    return dest;
  }
  
  public JakDeviceOnvifDetails(ConfigurationData cf, String defaultNetwork) {
    conf = cf;
    onvifOps = new InvokeOperation();
  }
      
  public void populateGetStreamUri(Object[] reqnclass, List<String> args) {
    GetStreamUri gsuo = (GetStreamUri)reqnclass[0];
      
    gsuo.setProfileToken(args.get(0));
	Transport st = new Transport();
	StreamSetup ss = new StreamSetup();
        
	for (int i = 1; i < args.size() && i < 3; i++) {
	  switch (args.get(i)) {
		case "RTP-Unicast": ss.setStream(StreamType.RTP___UNICAST);
		                    break;
		case "RTP-Multicast": ss.setStream(StreamType.RTP___MULTICAST);
		                      break;
		case "UDP": st.setProtocol(TransportProtocol.UDP);
		            break;
		case "TCP": st.setProtocol(TransportProtocol.TCP);
		            break;
		case "RTSP": st.setProtocol(TransportProtocol.RTSP);
		             break;
		case "HTTP": st.setProtocol(TransportProtocol.HTTP);
		                 break;
      }
	}
	ss.setTransport(st);
	gsuo.setStreamSetup(ss);
  }
  
  public String getOnvifDeviceService(DeviceProxy dp, String ip, String getthis, List<String> args) {
	String res = null;
	String use = dp.devInf.name;
	
	String urit = conf.getItem(use, "device-service");
	if (urit == null) {
	  use = dp.devInf.manufacturer;
	  urit = conf.getItem(use, "device-service");
	}
	
	String auth = conf.getItem(use, "auth");
	String security = conf.getItem(use, "security");
	String dump = conf.getItem(use, "dump");
	String soapver = conf.getItem(use, "soap-ver");
	String cxf = conf.getItem(use, "cxf");
	String soapbinding = null;
	Map<String, String> ctrl = new HashMap<>();
	
	if (security == null)
	  security = conf.getItem("onvif-defaults", "security");
	if (soapver == null)
	  soapver = conf.getItem("onvif-defaults", "soap-ver");
	
	
	if (dump != null && dump.equals("true")) {
	  System.setProperty("com.sun.xml.ws.transport.http.client.HttpTransportPipe.dump", "true");
	}
	
	if (getthis != null) {
		
	  String[] dparts = urit.split(":");
	  String [] cred = auth.split(":");
		
	  String dreqURL = new String(dparts[0] + "://" + ip + ":" + dparts[1]);	
		      
	  if (dreqURL != null) {
		  
		ctrl.put("debug", "false");
		ctrl.put("security", security);
		ctrl.put("cxf", cxf);
		ctrl.put("soap-ver", soapver);
		ctrl.put("dump", dump);
		  	  
		try {
			
		  JsonRequestResponse reqObj = new JsonRequestResponse();
		  reqObj.user = cred[0];
		  reqObj.password = cred[1];
		  reqObj.reqclass = getthis;
		  reqObj.target = dreqURL;
			
		  Object[] reqnclass = null;
			
          if (args == null) {
            	
            reqnclass = JsonRequestResponse.createRequest(reqObj.reqclass, "{}");
        	reqObj.request = reqnclass[0];
        	reqObj.response = reqnclass[1];
        	  
          } else {
            	
            if (args.size() == 3 && getthis.equals("GetStreamUri")) {
              // Backward compatibility... special case
              reqnclass = JsonRequestResponse.createRequest(reqObj.reqclass, "{}");
              reqObj.request = reqnclass[0];
              reqObj.response = reqnclass[1];
                  
              if (reqnclass != null && reqnclass[0] instanceof GetStreamUri) {
                populateGetStreamUri(reqnclass, args);
              }
            } else {
              reqnclass = JsonRequestResponse.createRequest(reqObj.reqclass, args.get(0));
              reqObj.request = reqnclass[0];
              reqObj.response = reqnclass[1];
            }
          }
	      
	      reqObj.response = onvifOps.invoke(reqObj, true, ctrl);
	    
	      reqObj.maskCredentials();

	      res = reqObj.ser();

	      if (ctrl.get("debug").equals("true")) {
	    	System.out.println("DBG>> JakDeviceOnvifDetails::getOnvifDeviceService: " + res);
	      }
		} catch (Exception e) {
	      // TODO Auto-generated catch block
	      e.printStackTrace();
	    }
	  }
	}
	return res;
  }
}