// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

package sensoraas_api.handler;

import java.util.Base64;

public class Authourity {
  public static String[] authType = {"LOCAL", "VIA"};
  public String authid = null,
                type = null,
		        clear = null,
		        hash = null,
		        via = null;
  
  String hash(String pw) {
    return Base64.getEncoder().encodeToString(pw.getBytes());
  }
  
  boolean validate(String pw, AuthourisationManager am) {
    boolean res = false;
    if (type.equals(authType[0])) {
      if (hash != null) {
    	  
    	String[] hash64 = am.extractHash64(hash);
    	if (hash64 != null) {
    	  byte[] shash = Base64.getDecoder().decode(hash64[1]);
    	  
    	  String[] gen64 = am.generateHash64(pw, hash64[0], Integer.parseInt(hash64[2]), Integer.parseInt(hash64[3]));

    	  if (gen64 != null) {
            res = hash64[1].equals(gen64[1]);
    	  }
    	}
      } else if (clear != null) {
    	res = clear.equals(pw);
      }
    }
    return res;
  }
}
