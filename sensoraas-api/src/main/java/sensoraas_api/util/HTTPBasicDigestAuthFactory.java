// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

package sensoraas_api.util;
/*
 @what A plug-able HTTP/s Basic/Digest(RFC2617) Authentication Provider
 
   see: jakarta.security.auth.message.config.AuthConfigFactory
   1. AuthConfigFactory factory = AuthConfigFactory.getFactory();
   2. AuthConfigProvider provider = factory.getConfigProvider(layer,appID,listener);
   3. ClientAuthConfig config = provider.getClientAuthConfig(layer,appID,cbh)
   4. String authContextID = config.getAuthContextID(messageInfo);
   5. ClientAuthContext context = config.getAuthContext(authContextID,subject,properties);
   6. context.secureRequest(messageInfo,subject);

*/

import java.util.Map;

import javax.security.auth.message.config.AuthConfigFactory;
import javax.security.auth.message.config.AuthConfigProvider;
import javax.security.auth.message.config.RegistrationListener;

public class HTTPBasicDigestAuthFactory extends AuthConfigFactory {

	@Override
	public String[] detachListener(RegistrationListener arg0, String arg1, String arg2) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public AuthConfigProvider getConfigProvider(String arg0, String arg1, RegistrationListener arg2) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public RegistrationContext getRegistrationContext(String arg0) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public String[] getRegistrationIDs(AuthConfigProvider arg0) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public void refresh() {
		// TODO Auto-generated method stub
		
	}

	@Override
	public String registerConfigProvider(AuthConfigProvider arg0, String arg1, String arg2, String arg3) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public String registerConfigProvider(String arg0, Map arg1, String arg2, String arg3, String arg4) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public boolean removeRegistration(String arg0) {
		// TODO Auto-generated method stub
		return false;
	}
}

