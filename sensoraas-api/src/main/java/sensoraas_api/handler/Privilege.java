// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

/*
 @what - the privileges determine what PartyRole can do 
 */
package sensoraas_api.handler;

public class Privilege {
  public String privid = null,
		        name = null;
  public Privilege() {
  }
  
  public Privilege(String nm) {
    name = nm;
  }

  public Privilege(String nm, String id) {
	privid = id;
	name = nm;
  }
}
