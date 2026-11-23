// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

/**
 * @what A servlet for exposing Thrift services over HTTP.
 * 
 * TServlet expects to be invoked via"
 * 
 * 2) Via HTTP POST with the request body being url-safe base 64 JSON package thrift
 *    request, with result returned as JSON response
 *
 * This code is based heavily on
 * {@link com.facebook.thrift.server.TSimpleServer}.
 * {@link https://gist.github.com/pieceable/430784/8c38b0cb47e9667d2168e75e61540d03f0c11e9d}.
 * 
 * 
 */

package sensoraas_api.servlet;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Map;

import org.apache.thrift.TException;
import org.apache.thrift.TProcessor;
import org.apache.thrift.protocol.TProtocol;
import org.apache.thrift.protocol.TProtocolFactory;
import org.apache.thrift.transport.TIOStreamTransport;
import org.apache.thrift.transport.TTransport;
// import org.apache.thrift.server.TServlet;

// import javax.servlet.ServletException;
// import javax.servlet.http.HttpServletRequest;
// import javax.servlet.http.HttpServletResponse;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public class DeviceDiscoveryServlet extends /* TServlet */ HttpServlet {
    
  private static final long serialVersionUID = 1L;

  protected TProcessor processor_ = null;
  private final TProcessor processor;
  private final TProtocolFactory inProtocolFactory;
  private final TProtocolFactory outProtocolFactory;
  private final Collection<Map.Entry<String, String>> customHeaders;
  
  public DeviceDiscoveryServlet(TProcessor processor, TProtocolFactory protFact) {
	super();
    this.processor = processor;
    this.inProtocolFactory = protFact;
    this.outProtocolFactory = protFact;
    this.customHeaders = new ArrayList<Map.Entry<String, String>>();
  }
   
  @Override
  public void init() throws ServletException {
    System.out.println("DBG>> DeviceDiscoveryServlet:init");  
  }
  
  @Override
  protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException, ServletException {  
    // super.doPost(req, resp);
	// /* derive from TServlet
	TTransport inTransport = null;
	TTransport outTransport = null;

	try {
	  response.setContentType("application/x-thrift");

	  if (null != this.customHeaders) {
	    for (Map.Entry<String, String> header : this.customHeaders) {
	      response.addHeader(header.getKey(), header.getValue());
	    }
	  }
	  InputStream in = request.getInputStream();
	  OutputStream out = response.getOutputStream();

	  TTransport transport = new TIOStreamTransport(in, out);
	  inTransport = transport;
	  outTransport = transport;

	  TProtocol inProtocol = inProtocolFactory.getProtocol(inTransport);
	  TProtocol outProtocol = outProtocolFactory.getProtocol(outTransport);

	  processor.process(inProtocol, outProtocol);
	  out.flush();
	} catch (TException te) {
	  throw new ServletException(te);
	}
	// derive from TServlet */
  }
  
  @Override
  protected void doOptions(HttpServletRequest req, HttpServletResponse resp)
            throws IOException, ServletException {  
    resp.setHeader("Allow", "GET, POST, OPTIONS");
  }

  // /* Copy from TServlet
  public void addCustomHeader(final String key, final String value) {
    this.customHeaders.add(
	  new Map.Entry<String, String>() {
	    @Override
	    public String getKey() {
	      return key;
	    }

	    @Override
	    public String getValue() {
	      return value;
	    }

	    @Override
	    public String setValue(String value) {
	      return null;
	    }
	  });
  }

  public void setCustomHeaders(Collection<Map.Entry<String, String>> headers) {
	this.customHeaders.clear();
	this.customHeaders.addAll(headers);
  }
  // Copy from TServelet */
}
