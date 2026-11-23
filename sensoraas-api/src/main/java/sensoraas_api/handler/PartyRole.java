// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

/*
 @what - Role, class to use with Context and Privileges
 */
package sensoraas_api.handler;

import java.util.List;
import java.util.Set;

public class PartyRole {
  public String partyid = null,
                role = null,
                name = null;
  public PartyContact primaryContact = null;
  public Authourity authourity = null;
  public List<PartyRole> member = null;
  public Set<Privilege> privileges = null;
}
