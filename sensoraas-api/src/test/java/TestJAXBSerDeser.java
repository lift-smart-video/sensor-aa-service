// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

/*
 @what Testing various JSON Serialize/Deserialize options.
 
 
*/

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;

import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.Marshaller;
import jakarta.xml.bind.Unmarshaller;
import sensoraas_api.onvif.client.JakDeviceOnvifDetails;

import org.onvif.ver10.device.wsdl.GetDeviceInformationResponse;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import fence.util.ConfigurationData;

public class TestJAXBSerDeser {
  public static void main(String [] args) {
	ConfigurationData confData = new ConfigurationData(args);
	String defNet = "__default__";
	  
	JakDeviceOnvifDetails onvif = new JakDeviceOnvifDetails(confData, defNet);

    try {
	  System.out.println("Running test ...");

	  GetDeviceInformationResponse in = onvif.onvDevFact.createGetDeviceInformationResponse();
	  
	  in.setFirmwareVersion("1.0.0");
	  in.setHardwareId("junkbox-1");
	  in.setManufacturer("john");
	  in.setModel("super-hot");
	  in.setSerialNumber("burntin");
	  
	  JAXBContext cxt = JAXBContext.newInstance(GetDeviceInformationResponse.class);
	  
	  Marshaller mar = cxt.createMarshaller();
	  mar.setProperty(Marshaller.JAXB_FORMATTED_OUTPUT, Boolean.TRUE);
	  
	  ByteArrayOutputStream out = new ByteArrayOutputStream();
	  
	  // QName qn = new QName("", "GetDeviceInforamationResponse");
	  // JAXBElement<GetDeviceInformationResponse> inJ = new JAXBElement<GetDeviceInformationResponse>(qn,
	  //		  GetDeviceInformationResponse.class, in);
	  
	  mar.marshal(in, out);
	  
	  String peek = out.toString();
      System.out.println(peek);

      ByteArrayInputStream inStrm = new ByteArrayInputStream(out.toString().getBytes());
      
      Unmarshaller unmar = JAXBContext.newInstance(GetDeviceInformationResponse.class).createUnmarshaller();
      
      GetDeviceInformationResponse ovdevif = (GetDeviceInformationResponse)unmar.unmarshal(inStrm);

      String use = ovdevif.toString();
      
      Gson ser = new GsonBuilder().setPrettyPrinting().serializeNulls().create();
      peek = ser.toJson(ovdevif);
      System.out.println(peek);


      /* jakarta.xml.soap.MessageFactory fact = MessageFactory.newInstance(SOAPConstants.SOAP_1_2_PROTOCOL);
      SOAPMessage msg = fact.createMessage(null, inStrm);

      SOAPBody body = msg.getSOAPBody();
      Document doc = body.extractContentAsDocument();
      
      Document stripped = onvif.stripXMLNS(doc);
      
      GetDeviceInformation ovdevif = (GetDeviceInformation)unmar.unmarshal(doc);

      peek = ovdevif.toString();
      System.out.println(peek); */

	} catch (Exception x) {
      x.printStackTrace();
	}
  }
}
