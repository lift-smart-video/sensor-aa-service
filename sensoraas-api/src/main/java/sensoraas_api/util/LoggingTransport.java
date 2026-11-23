// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

package sensoraas_api.util;

import java.util.Arrays;

import org.apache.thrift.transport.TTransport;
import org.apache.thrift.transport.TTransportException;
import org.apache.thrift.transport.layered.TFramedTransport;

public class LoggingTransport extends TFramedTransport {
  byte[] lastBuf = null;
  
  public LoggingTransport(TTransport transport) throws TTransportException {
	super(transport);
	// TODO Auto-generated constructor stub
  }

  public void flush() throws TTransportException {
	
    super.flush();
  }
  
  public int read(byte[] buf, int off, int len) throws TTransportException {
    int res = super.read(buf, off, len);
    
    if (lastBuf != getBuffer()) {

      lastBuf = getBuffer();
      int pos = getBufferPosition();
      byte[] utf8buf = Arrays.copyOfRange(lastBuf, 4, pos - 4);

      try {
          String json = new String(utf8buf, "UTF-8");
          System.out.println("flush: " + json);
      } catch (Exception ex) {
        ex.printStackTrace();
      }
    }
    return res;
  }
}
