// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

/*
 @what - Manage Authentication/Authourisation
 */
package sensoraas_api.handler;

import java.io.FileInputStream;
import java.security.KeyStore;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.Signature;
import java.security.cert.Certificate;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

import java.security.spec.KeySpec;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

import org.apache.thrift.TException;

import fence.util.ConfigurationData;
import sensoraas_api.api.AppOrgRoleContext;
import sensoraas_api.api.Party;
import sensoraas_api.api.Privileges;
import sensoraas_api.api.SensoraaSContext;
import sensoraas_api.api.SensoraaSErrorLevels;
import sensoraas_api.api.SensoraaSErrorNos;
import sensoraas_api.api.SensoraaSException;
import sensoraas_api.db.RolePool;
import sensoraas_api.util.RWLock;

public class AuthourisationManager {
  static String signWith = "SHA256withRSA";
  public static class ExtendedContext { public final static int SIGBUFF = 0, APPROLECXT = 1, PARTYROLE = 2, NOTIFYURI = 3, RETURNEDCXT = 4; }
  boolean dbContext = false;
  public RolePool Pool = null;
  ConfigurationData conf = null;
  Map<String, Object[]> validContext = null;

  public AuthourisationManager(ObjectLocators ol) {
    ol.AuthMgr = this;
    String useDB = ol.conf.getItem("global", "context");
    if (useDB.equals("db")) {
      dbContext = true;
      Pool = new RolePool(ol);
      validContext = new HashMap<>();
    } else {
      validContext = new HashMap<>();
    }
    conf = ol.conf;
  }

  public List<PartyRole> getController(Object[] extCxt, Privileges pv) {
    List<PartyRole> res = new LinkedList<PartyRole>();
    PartyRole pr = (PartyRole)extCxt[ExtendedContext.PARTYROLE];
    
    res.add(pr);
     
	return res;  
  }
  public SensoraaSContext authourise(AppOrgRoleContext role, String uri) {
    SensoraaSContext res = null;
    
    return res;
  }
  
  public boolean allow(Object[] extCxt, Privileges to) throws SensoraaSException {
	boolean res = false;
	String has = null;
	    
	String role = ((AppOrgRoleContext)extCxt[ExtendedContext.APPROLECXT]).agent.role.name();
	if (role != null) {
	  switch (to) {
	    case NETWORK_CREATE: break;
	    case NETWORK_READ: has = conf.getItem("role-" + role, "find-network");
	                       res = has != null;
	                       break;
	    case NETWORK_UPDATE:
	    case DEVICE_CREATE: break;
	    case DEVICE_READ: has = conf.getItem("role-" + role, "find-device");
	                      res = has != null;
	                      break;
	    case DEVICE_UPDATE:
	    case DEVICE_ADMIN:
	    case DEVICE_USE:
	  }	
	}
	return res;
  }

  String[] generateHash64(String pw, String salt64, int strength, int sz) {
    String[] res = null;
    String pwhash64 = null;
    
    byte[] salt = Base64.getDecoder().decode(salt64);

	try {
		  
      KeySpec spec = new PBEKeySpec(pw.toCharArray(), salt, strength, sz);
	  SecretKeyFactory keyfact = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1");
		    
	  byte[] hash = keyfact.generateSecret(spec).getEncoded();
		    
	  pwhash64 = Base64.getEncoder().encodeToString(hash);
	
	  res = new String[4];
	  res[0] = salt64;
	  res[1] = pwhash64;
	  res[2] = String.valueOf(strength);
	  res[3] = String.valueOf(sz);
		    
	} catch (Exception ex) {
	  ex.printStackTrace();
	}
	return res;
  }

  String[] extractHash64(String hashstr) {
	String[] res = null;
    String salt64 = null, pwhash64 = null;
    int slen, strength, idx;
    
    String[] parts = hashstr.split(":");
    
    if (parts.length >= 4) {
      slen = Integer.parseInt(parts[0]);
      
      idx = parts[0].length() + parts[1].length() + parts[2].length() + 3;
      salt64 = hashstr.substring(idx, idx + slen);
      pwhash64 = hashstr.substring(idx + slen);
      
      if (salt64 != null && pwhash64 != null) {
    	res = new String[4];
    	res[0] = salt64;
    	res[1] = pwhash64;
    	res[2] = parts[1];
    	res[3] = parts[2];
      }      
    }
    return res;
  }
  
  String generatePasswordHash(PartyRole pr, int strength, int sz) {
	String res = null;
	String[] res64 = null;
	
	if (pr != null && pr.primaryContact != null) {
	  SecureRandom random = new SecureRandom();
	  byte[] salt = new byte[16];
	  random.nextBytes(salt);
	  String salt64 = Base64.getEncoder().encodeToString(salt);
	  
	  res64 = generateHash64(pr.authourity.clear, salt64, strength, sz);
	  
      if (res64 != null) {
	    
	    res = new String(String.valueOf(res64[0].length()) + ":" + res64[2] +  ":" + res64[3] + ":" +
	                     res64[0] + res64[1]);
	  }
	}
	return res;
  }
  
  String generateSignedToken(AppOrgRoleContext rx, PartyRole pr, String url, RWLock rwlock) throws SensoraaSException {
	String key = null;
    String sb = new String(getClass().getSimpleName() +
                    "::" + rx.agent.name + "::" + rx.authority +
                    "::" + Instant.now().toString() +
                    "::" + getClass().getSimpleName());
    
    try {
      KeyStore store = KeyStore.getInstance("pkcs12");
      store.load(new FileInputStream(conf.getItem("auth_manager", "key_store")), (conf.getItem("auth_manager","key_pass")).toCharArray());
      PrivateKey privateKey = (PrivateKey)store.getKey(conf.getItem("auth_manager", "key_alias"), (conf.getItem("auth_manager", "key_pass")).toCharArray());
    
      Signature signature = Signature.getInstance(signWith);
      signature.initSign(privateKey);
      signature.update(sb.getBytes());
    
      Object[] val = new Object[4];
      val[0] = sb;
      val[1] = rx;
      val[2] = pr;
      val[3] = url;
    
      key = Base64.getEncoder().encodeToString(signature.sign());
    
	  rwlock.writeLock();
	  try {
	    validContext.put(key, val);
	  } finally {
	    rwlock.writeUnlock();
	  }
    } catch (Exception ex) {
	  System.out.println(ex);
	  System.out.println("ERR>> AuthenticationManager: generateSignedToken Failed - agent: '" +
			  	               rx.agent.name + "'.");  
      throw new SensoraaSException(SensoraaSErrorNos.KEY_SIGN_FAILURE,
              new String("Key Signing  Failed - PartyRole: " + pr.name),
              SensoraaSErrorLevels.ERR);	
    }
 
    return key;
  }
  
  public void checkContext(Object[] obj) throws SensoraaSException {
	boolean throwEx = false;
	SensoraaSContext cxt = (SensoraaSContext)obj[ExtendedContext.RETURNEDCXT];
	
    if (cxt == null) {
      throwEx = true;
    } else {
      if (cxt.tokens.size() != 1) {
        throwEx = true;
      } else {
    	Object[] val = validContext.get(cxt.tokens.get(0));
        if (val != null) {
          try {
            KeyStore store = KeyStore.getInstance("pkcs12");
            store.load(new FileInputStream(conf.getItem("auth_manager", "key_store")), (conf.getItem("auth_manager","key_pass")).toCharArray());
            Certificate cert = store.getCertificate(conf.getItem("auth_manager", "key_alias"));
            PublicKey publicKey = cert.getPublicKey();
          
            Signature signature = Signature.getInstance(signWith);
            signature.initVerify(publicKey);
            signature.update(((String)val[0]).getBytes());
            
            byte[] sig = Base64.getDecoder().decode(cxt.tokens.get(0));
            
            boolean verified = signature.verify(sig);
            
            if (verified) {
              throwEx = false;
              obj[0] = val[0];
              obj[1] = val[1];
              obj[2] = val[2];
              obj[3] = val[3];
            } else {
              throwEx = true;
            }
          } catch (Exception ex) {
            
          }
        } else {
          throwEx = true;
        }
      }
    }
    if (throwEx) {
      throw new SensoraaSException(SensoraaSErrorNos.INVALID_CONTEXT,
                  new String("Invalid SensoraaSContext - ensure establishContext has been called"),
                  SensoraaSErrorLevels.ERR);
    }
  }
  
  SensoraaSContext establishContext(AppOrgRoleContext delegatedRole, String notify_uri, RWLock rwlock)
		   throws SensoraaSException, TException {
	SensoraaSContext res = new SensoraaSContext();
	PartyRole pr = null;
	boolean first = false;
	boolean proceed = false;
	
	if (dbContext) {
	  pr = Pool.findPartyRole(delegatedRole, "au,mb,pv");
	  if (pr != null) {
    	if (pr.authourity != null) {
    	  if (pr.authourity.hash == null && pr.name.equals(conf.getItem("auth_manager", "admin_name")) &&
    		  delegatedRole.authority != null) {
    		pr.authourity.clear = delegatedRole.authority;
    	    first=true;
    	  }
	      proceed = pr.authourity.validate(delegatedRole.authority, this );
	      if (first && proceed) {
	    	String strength = conf.getItem("auth_manager", "pw_strength");
	    	String len = conf.getItem("auth_manager", "pw_length");
	    	
	    	String hash = generatePasswordHash(pr, Integer.parseInt(strength), Integer.parseInt(len));
	    	pr.authourity.hash = hash;
	        Pool.updatePartyRoleAuthourity(pr);
	      }
	    } else {
	      throw new SensoraaSException(SensoraaSErrorNos.AUTHENTICATION_FAILED,
	                  new String("Authentication Failed - empty authourity provided or on roles"),
	                  SensoraaSErrorLevels.ERR);
	    }
	  }
	  if (proceed) {
        String token = generateSignedToken(delegatedRole, pr, notify_uri, rwlock);
        res.setTokens(new ArrayList<String>());
        res.tokens.add(token);
	  } else {
	    throw new SensoraaSException(SensoraaSErrorNos.AUTHENTICATION_FAILED,
	                  new String("Authentication Failed - invalid role or password"),
	                  SensoraaSErrorLevels.ERR);		
	  }
	} else {
      String token = generateSignedToken(delegatedRole, null, notify_uri, rwlock);
	  res.setTokens(new ArrayList<String>());
	  res.tokens.add(token);
	}
    return res;
  }
  
  public int authourity(Party agent, Party rep, String auth, SensoraaSContext cxt) throws SensoraaSException, TException {
    int res = 0;
    
    if (dbContext) {
    	
    }
    return res;
  }

    String generatePasswordHash(String password) {
        String res = null;
        String[] res64 = null;
        SecureRandom random = new SecureRandom();
        byte[] salt = new byte[16];
        random.nextBytes(salt);
        String salt64 = Base64.getEncoder().encodeToString(salt);
        String strength = conf.getItem("auth_manager", "pw_strength");
        String len = conf.getItem("auth_manager", "pw_length");
        res64 = generateHash64(password, salt64, Integer.parseInt(strength), Integer.parseInt(len));
        if (res64 != null) {
            res = res64[0].length() + ":" + res64[2] +  ":" + res64[3] + ":" + res64[0] + res64[1];
        }
        return res;
    }
   
}
