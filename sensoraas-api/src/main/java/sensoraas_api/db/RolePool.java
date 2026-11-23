// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

/*
 @what - party/roles/permission db interface
 */
package sensoraas_api.db;

import org.apache.cxf.common.util.CollectionUtils;
import sensoraas_api.api.*;
import sensoraas_api.handler.*;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.*;
import java.util.stream.Collectors;

public class RolePool extends SensoraaSPool {
    String section = null;

    public RolePool(ObjectLocators ol) {
        super(ol);
        String sec = ol.conf.getItem("auth-manager", "database-config");
        if (sec != null) {
            section = sec;
        } else {
            section = "database";
        }
    }

    String[] insertPartyContactSQL(PartyContact prc, PartyRole pr) {
        String[] res = null;
        StringBuilder qc = new StringBuilder("insert into party_contact (contactid, details, validated, admin_visibility, created, updated, status)");
        StringBuilder qv = new StringBuilder("('" + prc.contactid + "', '" + prc.details + "',");


        if (prc.validated) {
            qv.append(" true,");
        } else {
            qv.append(" false,");
        }

        qv.append(" true, current_timestamp, current_timestamp, 'active')");

        if (pr != null) {

            String qm = selectPartyRoleWithPrivilegesSQL(pr, "count(upr.*)", Privileges.ROLE_CREATE.name());

            res = new String[2];
            res[0] = qm;
            res[1] = qc.toString() + " values " + qv.toString();

        }

        return res;
    }


    String selectPartyRoleSQL(String getRes, String contact, String role) {
        String q = new String("select " + getRes + " from party_role" +
                " where contact = '" + contact + "' and role = '" + role + "'");
        return q;
    }

    String selectPartyRoleSQL(String getRes, String name) {
        String q = new String("select " + getRes + " from party_role" +
                " where name = '" + name + "'");
        return q;
    }

    String[] selectPartyRoleSQL(PartyRole pr, String selres, PartyRole by) {
        String[] res = null;
        StringBuilder sb = null;

        if (by == null) {
            sb = new StringBuilder("select " + selres + " from party_role ob" +
                    " where name = '" + pr.name + "' and role = '" + pr.role + "'");

        } else {
            String pv = "TENANCY_READ";
            String obj = "party_role";
            String objid = "partyid";

            sb = new StringBuilder(selectTenantObjectSQL(selres, obj, objid, null, pv, pr));

            sb.append(" and ob.name = '" + pr.name + "' and ob.role = '" + pr.role + "'");

        }

        sb.append(" and ob.status = 'active'");

        res = new String[1];
        res[0] = sb.toString();

        return res;
    }

    String selectPartyContactAuthouritiesSQL(String pid) {
        String q = new String("select au.* from authourities au" +
                " inner join party_contact__authourities ctau on ctau.authid = au.authid" +
                " inner join party_role__party_contact prct on prct.contactid = ctau.contactid" +
                " inner join party_role pr on pr.partyid = prct.partyid" +
                " and prct.type = 'PRIMARY' and prct.status = 'active'" +
                " and pr.partyid = '" + pid + "' and au.status = 'active'");
        return q;
    }

    String selectPartyRoleMembersSQL(String pid) {
        String q = new String("select cpr.* from party_role cpr" +
                " inner join party_role__party_role prpr on prpr.counter_partyid = cpr.partyid" +
                " inner join party_role ppr on ppr.partyid = prpr.partyid" +
                " and ppr.partyid = '" + pid + "' and ppr.status = 'active' and cpr.status = 'active'");
        return q;
    }

    String selectPartyRolePrivilegesSQL(String pid) {
        String q = new String("select pv.* from privileges pv" +
                " inner join party_role__privileges prpv on prpv.privid = pv.privid" +
                " and prpv.partyid = '" + pid + "' and pv.status = 'active'");
        return q;
    }

    String selectPartyContactSQL(String pid) {
        String q = new String("select ct.* from party_contact ct" +
                " inner join party_role__party_contact prct on prct.contactid = ct.contactid" +
                " and prct.partyid = '" + pid + "' and prct.type = 'PRIMARY' and prct.status = 'active' and ct.status = 'active'");
        return q;
    }

    String[] selectPartyContactSQL(PartyContact pc, String selres, PartyRole pr) {
        String[] res = null;
        String q = null;

        if (pr != null) {

            q = new String("select " + selres + " from party_contact ob" +
                    " where ob.details = '" + pc.details + "' and ob.status = 'active'");

            res = new String[1];
            res[0] = q;
        }
        return res;
    }

    String updatePartyContactAuthouritySQL(Authourity au) {
        StringBuilder qb = new StringBuilder("update authourities set ");

        if (au.clear != null && !au.clear.isBlank()) {
            qb.append("clear = '" + au.clear + "', ");
        } else {
            qb.append(" null, ");
        }

        if (au.hash != null && !au.hash.isBlank()) {
            qb.append("hash = '" + au.hash + "', ");
        } else {
            qb.append(" null, ");
        }

        qb.append("updated = current_timestamp ");
        qb.append("where authid = '" + au.authid + "' AND status = 'active'");

        return qb.toString();
    }

    PartyRole resultPartyRole(ResultSet r) throws Exception {
        PartyRole res = new PartyRole();

        res.partyid = r.getString("partyid");
        res.role = r.getString("role");
        res.name = r.getString("name");
        // res.contact = r.getString("contact");

        return res;
    }

    List<Authourity> resultPartyRoleAuthourities(ResultSet r) throws Exception {
        Authourity au = null;
        List<Authourity> aul = null;

        while (r.next()) {

            au = new Authourity();

            au.authid = r.getString("authid");
            au.type = r.getString("type");
            au.clear = r.getString("clear");
            au.hash = r.getString("hash");
            au.via = r.getString("via");

            if (aul == null) {
                aul = new LinkedList<>();
            }

            aul.add(au);
        }
        return aul;
    }

    List<PartyContact> resultPartyContacts(ResultSet r) throws Exception {
        PartyContact ct = null;
        List<PartyContact> ctl = null;

        while (r.next()) {

            ct = new PartyContact();

            ct.contactid = r.getString("contactid");
            ct.validated = r.getBoolean("validated");
            ct.details = r.getString("details");


            if (ctl == null) {
                ctl = new LinkedList<>();
            }

            ctl.add(ct);
        }
        return ctl;
    }

    PartyRole resultPartyRoleAddMembers(ResultSet r, PartyRole tpr) throws Exception {
        PartyRole res = null;
        List<PartyRole> prl = null;
        PartyRole pr = null;

        while (r.next()) {

            pr = resultPartyRole(r);
            if (prl == null) {
                prl = new LinkedList<>();
            }
            prl.add(pr);
        }
        if (prl != null) {
            tpr.member = prl;
        }
        res = tpr;
        return res;
    }

    PartyRole resultPartyRoleAddPrivileges(ResultSet r, PartyRole tpr) throws Exception {
        PartyRole res = null;
        Set<Privilege> pvl = null;
        Privilege pv = null;

        while (r.next()) {

            pv = new Privilege();
            pv.privid = r.getString("privid");
            pv.name = r.getString("name");

            if (pvl == null) {
                pvl = new HashSet<>();
            }
            pvl.add(pv);
        }
        if (pvl != null) {
            tpr.privileges = pvl;
        }
        res = tpr;
        return res;
    }

    public PartyRole fillPartyRole(PartyRole tpr, String flags) throws Exception {
        PartyRole res = null;
        String qau = null, qct = null, qmb = null, qpv = null;
        boolean throwEx = false;
        String exString = null;
        PartyRole ipr = tpr;

        try (Statement s = conn.dbc.createStatement()) {

            if (tpr != null && flags.indexOf("au") >= 0) {
                qau = selectPartyContactAuthouritiesSQL(tpr.partyid);

                try (ResultSet r = s.executeQuery(qau)) {
                    List<Authourity> aul = resultPartyRoleAuthourities(r);
                    if (aul == null) {
                        exString = new String("DB Mapping Eror: filePartyRole - Authourities, expected: 1, got: 'null' , partyid: '"
                                + tpr.partyid + "'.");
                        tpr = null;
                        throwEx = true;
                    } else if (aul.size() > 1) {
                        exString = new String("DB Mapping Eror: filePartyRole - Authourities, expected: 1, got: " + aul.size() + " ,partyid: "
                                + tpr.partyid + "'.");
                        tpr = null;
                        throwEx = true;
                    } else {
                        tpr.authourity = aul.get(0);
                    }
                } catch (Exception ex) {
                    System.out.println(ex);
                    System.out.println("ERR>> RolePool: fillPartyRole - sql select failed, adding authourity Key: '" +
                            tpr.name + "'.");
                    tpr = null;
                }
            }

            if (tpr != null) {
                qct = selectPartyContactSQL(tpr.partyid);
                try (ResultSet r = s.executeQuery(qct)) {
                    List<PartyContact> ctl = resultPartyContacts(r);
                    if (ctl == null) {
                        exString = new String("DB Mapping Eror: filePartyRole - PartyContacts, expected: 1, got: 'null' ,partyid: "
                                + tpr.partyid + "'.");
                        tpr = null;
                        throwEx = true;
                    } else if (ctl.size() > 1) {
                        exString = new String("DB Mapping Eror: filePartyRole - PartyContacts, expected: 1, got: " + ctl.size() + " ,partyid: "
                                + tpr.partyid + "'.");
                        tpr = null;
                        throwEx = true;
                    } else {
                        tpr.primaryContact = ctl.get(0);
                    }
                } catch (Exception eex) {
                    System.out.println(eex);
                    System.out.println("ERR>> RolePool: fillPartyRole - sql select failed, adding contact Key: '" +
                            tpr.name + "'.");
                    tpr = null;
                }
            }

            if (tpr != null && flags.indexOf("mb") >= 0) {
                qmb = selectPartyRoleMembersSQL(tpr.partyid);
                try (ResultSet r = s.executeQuery(qmb)) {
                    tpr = resultPartyRoleAddMembers(r, tpr);
                } catch (Exception eex) {
                    System.out.println(eex);
                    System.out.println("ERR>> RolePool: fillPartyRole - sql select failed, adding members Key: '" +
                            tpr.name + "'.");
                    tpr = null;
                }
                if (tpr != null && tpr.member != null) {
                    for (PartyRole m : tpr.member) {
                        PartyRole fm = fillPartyRole(m, flags);
                        if (fm == null) {
                            exString = new String("ERR>> RolePool: fillPartyRole - sql member fill failed, for: '" +
                                    tpr.name + "' , member: '" + m.name + "'.");
                            throwEx = true;
                            tpr = null;
                            break;
                        }
                    }
                }
            }

            if (tpr != null && flags.indexOf("pv") >= 0) {
                qpv = selectPartyRolePrivilegesSQL(tpr.partyid);
                try (ResultSet r = s.executeQuery(qpv)) {
                    tpr = resultPartyRoleAddPrivileges(r, tpr);
                } catch (Exception eeex) {
                    System.out.println(eeex);
                    System.out.println("ERR>> RolePool: fillPartyRole - sql select failed, adding privileges, Role: '" +
                            tpr.name + "'.");
                    tpr = null;
                }
            }
        } catch (Exception eeeex) {
            System.out.println(eeeex);
            System.out.println("ERR>> RolePool: fillPartyRole - sql select failed, Role: '" +
                    tpr.name + "'.");
            tpr = null;
        }
        if (throwEx) {
            throw new SensoraaSException(SensoraaSErrorNos.DB_MAPPING_FAILED,
                    exString, SensoraaSErrorLevels.ERR);
        }
        if (tpr != null) {
            res = tpr;
        } else {
            System.out.println("ERR>> RolePool: fillPartyRole - no PartyRolefound: '" + ipr.name + "'.");
        }
        return res;
    }

    public PartyRole findPartyRole(String name, String flags) {
        PartyRole res = null;
        String qagent = null;

        if (name != null) {

            qagent = selectPartyRoleSQL("*", name);

            res = findPartyRole(qagent, flags, name);

        }
        return res;
    }

    public PartyRole findPartyRole(AppOrgRoleContext role, String flags) {
        PartyRole res = null;
        String qagent = null;

        if (role.agent != null) {

            if (role.agent.contact != null && role.agent.role != null) {
                qagent = selectPartyRoleSQL("*", role.agent.contact, role.agent.role.name());
            } else if (role.agent.name != null) {
                qagent = selectPartyRoleSQL("*", role.agent.name);
            }

            res = findPartyRole(qagent, flags, role.agent.name);

        }
        return res;
    }

    public PartyRole findPartyRole(String qagent, String flags, String name) {
        PartyRole res = null;
        List<PartyRole> prl = null;


        if (connect()) {
            try (Statement s = conn.dbc.createStatement();
                 ResultSet r = s.executeQuery(qagent)) {

                while (r.next()) {
                    res = resultPartyRole(r);
                    if (prl == null) {
                        prl = new LinkedList<>();
                    }
                    res = fillPartyRole(res, flags);
                    if (res == null) {
                        prl = null;
                        break;
                    }
                    prl.add(res);
                }
            } catch (Exception ex) {
                System.out.println(ex);
                System.out.println("ERR>> RolePool: findPartyRole - sql select failed name: '" +
                        name + "'.");
            }
        }
        if (prl != null) {
            if (prl.size() == 1) {
                res = prl.get(0);
            } else if (prl.size() > 1) {
                res = prl.get(0);
                System.out.println("ERR>> RolePool: findPartyRole - unsupported configuration, multiple PartyRoles found ");
            }
        }
        return res;
    }

    public PartyContact insertPartyContact(String value, boolean validated, Object[] extCxt) throws SensoraaSException {
        PartyContact res = null;
        PartyRole by = usePartyRole(extCxt, Privileges.ROLE_CREATE);

        if (by != null) {
            PartyContact prc = new PartyContact();

            prc.contactid = Locator.UIDGen.getNextUID(prc.getClass());
            prc.validated = validated;
            prc.details = new String("email://" + value);
            res = insertPartyContact(prc, by);
        }

        return res;
    }

    private PartyContact insertPartyContact(PartyContact prc, PartyRole by) throws SensoraaSException {
        PartyContact res = null;
        int added = 0;
        boolean throwEx = false;
        String exString = null;

        SensoraaSErrorNos err = SensoraaSErrorNos.findByValue(0);
        int j = 0;
        int cnt = 0;

        String[] q = selectPartyContactSQL(prc, "count(ob.*)", by);
        if (connect()) {
            try (Statement s = conn.dbc.createStatement();
                 ResultSet r = s.executeQuery(q[0])) {
                cnt = resultCount(r);

                if (cnt != 0) {
                    if (cnt > 1) {
                        System.out.println("ERR>> PartyPool: insertPartyContact - multiple instances of same contact: '" +
                                prc.details + "'.");
                    }
                } else {

                    try {
                        String[] iqs = insertPartyContactSQL(prc, by);
                        j = 0;
                        int havePV = 0;

                        if (iqs.length == 2) {
                            try (ResultSet uc = s.executeQuery(iqs[j++])) {
                                havePV = resultCount(uc);
                                if (havePV == 0) {
                                    throwEx = true;
                                    err = SensoraaSErrorNos.UNAUTHOURISED_OPERATION;
                                    exString = new String("Role does not have create role privileges: '" + by.name + "'.");
                                }
                            } catch (Exception eeex) {
                                throwEx = true;
                                err = SensoraaSErrorNos.UNAUTHOURISED_OPERATION;
                                exString = new String("Role does not have create role privileges: '" + by.name + "'.");
                            }
                        }

                        if (!throwEx) {
                            // conn.dbc.setAutoCommit(false);

                            added = s.executeUpdate(iqs[j++]);

                            // conn.dbc.commit();
                            // conn.dbc.setAutoCommit(true);
                            res = prc;
                        }
                    } catch (Exception eex) {
                        System.out.println(eex);
                        System.out.println("ERR>> PartyPool: insertPartyContact - sql error inserting: '" +
                                prc.details + "'.");
                    }
                }
            } catch (Exception ex) {
                System.out.println(ex);
                System.out.println("ERR>> PartyPool: insertPartyContact - sql error inserting: '" +
                        prc.details + "'.");

            }
            if (throwEx) {
                throw new SensoraaSException(err, exString, SensoraaSErrorLevels.ERR);
            }
        }
        return res;
    }

    public PartyRole insertTenancy(String name, String manager, Object[] extCxt) throws SensoraaSException {
        PartyRole res = null;
        PartyRole by = usePartyRole(extCxt, Privileges.TENANCY_CREATE);

        if (by != null) {
            PartyRole pr = new PartyRole();

            pr.role = Roles.TENANCY.name();
            pr.name = name;
            pr.primaryContact = new PartyContact();
            pr.primaryContact.details = new String("email://" + manager);
            pr.privileges = new HashSet<>();
            pr.privileges.add(new Privilege(Privileges.TENANCY_DELETE.name()));
            pr.privileges.add(new Privilege(Privileges.TENANCY_READ.name()));
            pr.privileges.add(new Privilege(Privileges.TENANCY_UPDATE.name()));

            res = insertTenancy(pr, Privileges.TENANCY_CREATE, by);
        }

        return res;
    }

    public PartyRole insertTenancy(PartyRole tpr, Privileges pv, PartyRole by) throws SensoraaSException {
        PartyRole res = null;
        int added = 0;
        boolean throwEx = false;
        String exString = null;
        SensoraaSErrorNos err = SensoraaSErrorNos.findByValue(0);
        int j = 0;
        int cnt = 0;

        String[] q = selectPartyRoleSQL(tpr, "count(ob.*)", by);
        if (connect()) {
            try (Statement s = conn.dbc.createStatement();
                 ResultSet r = s.executeQuery(q[j])) {
                cnt = resultCount(r);

                if (cnt != 0) {
                    if (cnt > 1) {
                        System.out.println("ERR>> RolePool: insertTenancy - multiple instances of same name: '" +
                                tpr.name + "'.");
                        err = SensoraaSErrorNos.ROLE_DUPLICATE_FAILURE;
                        exString = new String("Multiple role name in use, insertTenent failed: '" + tpr.name + "'.");
                    } else {
                        System.out.println("ERR>> RolePool: insertTenancy - tenacy name conflict: '" + tpr.name + "'.");
                        err = SensoraaSErrorNos.ROLE_ALREADY_DEFINED;
                        exString = new String("Role name already in use, insertTenant failed: '" + tpr.name + "'.");
                    }
                    throwEx = true;
                } else {

                    try {
                        tpr.partyid = Locator.UIDGen.getNextUID(PartyRole.class);
                        String[] iqs = insertPartyRoleSQL(tpr, pv, by);
                        j = 0;
                        int havePV = 0;
                        int haveContact = 0;

                        if (iqs.length == 5) {
                            try (ResultSet uc = s.executeQuery(iqs[j++])) {
                                haveContact = resultCount(uc);
                                if (haveContact == 0) {
                                    throwEx = true;
                                    err = SensoraaSErrorNos.ROLE_CONTACT_NOT_FOUND;
                                    exString = new String("Contact for Tenancy not found: '" + tpr.primaryContact.details + "'.");
                                } else if (haveContact > 1) {
                                    throwEx = true;
                                    err = SensoraaSErrorNos.ROLE_CONTACT_DUPLICATE_FAILURE;
                                    exString = new String("Multiple Contacts for Tenancy found: '" + tpr.primaryContact.details + "'.");
                                }
                            } catch (Exception eeex) {
                                throwEx = true;
                                err = SensoraaSErrorNos.ROLE_CONTACT_NOT_FOUND;
                                exString = new String("Contact for Tenacy not found: '" + tpr.primaryContact.details + "'.");
                            }
                            if (!throwEx) {
                                try (ResultSet uc = s.executeQuery(iqs[j++])) {
                                    havePV = resultCount(uc);
                                    if (havePV == 0) {
                                        throwEx = true;
                                        err = SensoraaSErrorNos.UNAUTHOURISED_OPERATION;
                                        exString = new String("Role does not have create tenancy privileges: '" + by.name + "'.");
                                    }
                                } catch (Exception eeex) {
                                    throwEx = true;
                                    err = SensoraaSErrorNos.UNAUTHOURISED_OPERATION;
                                    exString = new String("Role does not have create tenancy privileges: '" + by.name + "'.");
                                }
                            }
                        }

                        if (!throwEx) {
                            conn.dbc.setAutoCommit(false);

                            added = s.executeUpdate(iqs[j++]);
                            if (iqs[j] != null) {
                                added = s.executeUpdate(iqs[j++]);
                                added = s.executeUpdate(iqs[j]);
                            }

                            conn.dbc.commit();
                            conn.dbc.setAutoCommit(true);
                        }
                    } catch (Exception eex) {
                        System.out.println(eex);
                        System.out.println("ERR>> RolePool: insertTenancy - sql error inserting: '" +
                                tpr.name + "'.");
                        try {
                            conn.dbc.rollback();
                            conn.dbc.setAutoCommit(true);
                        } catch (Exception eeex) {
                            System.out.println(eeex);
                        }
                    }
                }
            } catch (Exception ex) {
                System.out.println(ex);
                System.out.println("ERR>> RolePool: insertTenancy - sql error inserting: '" +
                        tpr.name + "'.");

            }
            if (throwEx) {
                throw new SensoraaSException(err, exString, SensoraaSErrorLevels.ERR);
            }
        }
        return res;
    }

    public int updatePartyRoleAuthourity(PartyRole pr) {
        int res = -1;
        String pwhas = null;

        if (pr != null & pr.primaryContact != null) {
            if (pr.authourity.clear != null || pr.authourity.hash != null) {

                String q = updatePartyContactAuthouritySQL(pr.authourity);

                if (connect()) {
                    try (Statement s = conn.dbc.createStatement()) {

                        int updated = s.executeUpdate(q);

                        res = updated;

                    } catch (Exception ex) {
                        System.out.println(ex);
                        System.out.println("ERR>> RolePool: updatePartyRoleAuthourity - sql update failed: '" +
                                q + "'.");
                    }
                }

            }
        }
        return res;
    }

    public PartyRole insertPartyRole(String roleType, String name, String contact, PrivilegeSet privs, String contactType, Object[] extCxt) throws SensoraaSException {
        PartyRole res = null;
        PartyRole by = usePartyRole(extCxt, Privileges.ROLE_CREATE);

        if (by != null) {
            PartyRole pr = new PartyRole();
            pr.role = roleType;
            pr.name = name;
            pr.primaryContact = new PartyContact();
            pr.primaryContact.details = new String("email://" + contact);

            res = insertPartyRole(pr, Privileges.ROLE_CREATE, by);
            if (Objects.nonNull(res)) {
                // insertPartyRolePartyContact(res, contact, by, Boolean.FALSE, contactType);
                // Contact should already be available
                if (Objects.nonNull(privs) && !CollectionUtils.isEmpty(privs.privileges)) {
                    insertPartyRolePrivileges(res, privs, by, Boolean.FALSE);
                }
            }
        }
        return res;
    }

    private PartyRole insertPartyRole(PartyRole pr, Privileges pv, PartyRole by) throws SensoraaSException {
        PartyRole res = null;
        int added = 0;
        boolean throwEx = false;
        String exString = null;
        SensoraaSErrorNos err = SensoraaSErrorNos.findByValue(0);
        int j = 0;
        int cnt = 0;

        String[] q = selectPartyRoleSQL(pr, "count(ob.*)", by);
        if (connect()) {
            try (Statement s = conn.dbc.createStatement();
                 ResultSet r = s.executeQuery(q[j])) {
                cnt = resultCount(r);

                if (cnt != 0) {
                    if (cnt > 1) {
                        System.out.println("ERR>> RolePool: insertPartyRole - multiple instances of same name: '" +
                                pr.name + "'.");
                        err = SensoraaSErrorNos.ROLE_DUPLICATE_FAILURE;
                        exString = new String("Multiple role name in use, insertPartyRole failed: '" + pr.name + "'.");
                    } else {
                        System.out.println("ERR>> RolePool: insertPartyRole - Party name conflict: '" + pr.name + "'.");
                        err = SensoraaSErrorNos.ROLE_ALREADY_DEFINED;
                        exString = new String("Role name already in use, insertParty failed: '" + pr.name + "'.");
                    }
                    throwEx = true;
                } else {

                    try {
                        pr.partyid = Locator.UIDGen.getNextUID(PartyRole.class);
                        String[] iqs = insertPartyRoleSQL(pr, pv, by);
                        j = 0;
                        int havePV = 0;
                        int haveContact = 0;

                        if (iqs.length == 5) {
                            try (ResultSet uc = s.executeQuery(iqs[j++])) {
                                haveContact = resultCount(uc);
                                if (haveContact == 0) {
                                    throwEx = true;
                                    err = SensoraaSErrorNos.ROLE_CONTACT_NOT_FOUND;
                                    exString = new String("Contact for Party not found: '" + pr.primaryContact.details + "'.");
                                } else if (haveContact > 1) {
                                    throwEx = true;
                                    err = SensoraaSErrorNos.ROLE_CONTACT_DUPLICATE_FAILURE;
                                    exString = new String("Multiple Contacts for Party found: '" + pr.primaryContact.details + "'.");
                                }
                            } catch (Exception eeex) {
                                throwEx = true;
                                err = SensoraaSErrorNos.ROLE_CONTACT_NOT_FOUND;
                                exString = new String("Contact for Party not found: '" + pr.primaryContact.details + "'.");
                            }
                            if (!throwEx) {
                                try (ResultSet uc = s.executeQuery(iqs[j++])) {
                                    havePV = resultCount(uc);
                                    if (havePV == 0) {
                                        throwEx = true;
                                        err = SensoraaSErrorNos.UNAUTHOURISED_OPERATION;
                                        exString = new String("Role does not have create party privileges: '" + by.name + "'.");
                                    }
                                } catch (Exception eeex) {
                                    throwEx = true;
                                    err = SensoraaSErrorNos.UNAUTHOURISED_OPERATION;
                                    exString = new String("Role does not have create party rivileges: '" + by.name + "'.");
                                }
                            }
                        }

                        if (!throwEx) {
                            conn.dbc.setAutoCommit(false);

                            added = s.executeUpdate(iqs[j++]);
                            if (iqs[j] != null) {
                                added = s.executeUpdate(iqs[j++]);
                                added = s.executeUpdate(iqs[j]);
                            }

                            conn.dbc.commit();
                            conn.dbc.setAutoCommit(true);
                            res = pr;
                            // FIX res = new NetworkDevices(dnet, Locator);
                        }
                    } catch (Exception eex) {
                        System.out.println(eex);
                        System.out.println("ERR>> RolePool: insertPartyRole - sql error inserting: '" +
                                pr.name + "'.");
                        try {
                            conn.dbc.rollback();
                            conn.dbc.setAutoCommit(true);
                        } catch (Exception eeex) {
                            System.out.println(eeex);
                        }
                    }
                }
            } catch (Exception ex) {
                System.out.println(ex);
                System.out.println("ERR>> RolePool: insertPartyRole - sql error inserting: '" +
                        pr.name + "'.");

            }
            if (throwEx) {
                throw new SensoraaSException(err, exString, SensoraaSErrorLevels.ERR);
            }
        }
        return res;
    }

    String[] insertPartyRoleSQL(PartyRole pr, Privileges pv, PartyRole by) {
        String[] res = null;
        StringBuilder qc = new StringBuilder("insert into party_role (partyid, role, name, admin_visibility, created, status)");
        StringBuilder qv = new StringBuilder("('" + pr.partyid + "', '" + pr.role + "', '" + pr.name + "', true, current_timestamp, 'active')");
        String qp = null;
        String qpt = null;

        if (pv == Privileges.TENANCY_CREATE) {
            qp = new String("insert into party_role__device_info__device_network__party_role__location (partyid, tenantid)" +
                    " values ('" + by.partyid + "', '" + pr.partyid + "')");
        } else {
            qp = new String("insert into party_role__party_role (partyid, counter_partyid)" +
                    " values ('" + by.partyid + "', '" + pr.partyid + "')");
        }

        String[] qt = selectPartyContactSQL(pr.primaryContact, "ob.contactid", pr);
        if (qt != null) {
            qpt = new String("insert into party_role__party_contact (partyid, contactid, type, created, status)" +
                    " values ('" + pr.partyid + "', (" + qt[0] + "), 'PRIMARY', current_timestamp, 'active')");
        }

        if (Objects.nonNull(by)) {
            qt = selectPartyContactSQL(pr.primaryContact, "count(ob.*)", by);
            if (qt != null) {
                String qm = selectPartyRoleWithPrivilegesSQL(by, "count(upr.*)", Privileges.ROLE_CREATE.name() + "','" + Privileges.ROLE_UPDATE.name());
                res = new String[5];
                res[0] = qt[0];
                res[1] = qm;
                res[2] = qc.toString() + " values " + qv.toString();
                res[3] = qp;
                res[4] = qpt;
            }
        }
        return res;
    }

    private void insertPartyRolePartyContact(PartyRole pr, String contact, PartyRole by, Boolean validatePrivileges, String contactType) {
        try {
            PartyContact prc = new PartyContact();
            prc.details = contact;
            int j = 0;
            String[] q = selectPartyContactSQL(prc, "*", by);
            if (connect()) {
                try (Statement s = conn.dbc.createStatement();
                     ResultSet r = s.executeQuery(q[0])) {
                    while (r.next()) {
                        prc.contactid = r.getString("contactid");
                        break;
                    }
                    if (Objects.nonNull(prc.contactid)) {
                        String[] iqs = insertPartyRolePartyContactSQL(pr, prc, by, contactType);
                        if (!validatePrivileges) {
                            j++;
                            s.executeUpdate(iqs[j++]);
                            System.out.println("Created mapping for role: " + pr.name + " and contact : " + prc.details);
                        }
                    } else {
                        System.out.println("ERR>> RolePool: insertPartyRolePartyContact - no contact found with details: '" + prc.details + "'.");
                    }
                } catch (Exception ex) {
                    System.out.println(ex);
                    System.out.println("ERR>> RolePool: insertPartyRolePartyContact - sql error fetching contact details: '" + prc.details + "'.");
                }
            }
        } catch (Exception ex) {
            System.out.println(ex);
            System.out.println("ERR>> Role: Unable to create mapping between role : '" + pr.name + "' and contact:" + contact + ".");
        }

    }

    private String[] insertPartyRolePartyContactSQL(PartyRole pr, PartyContact prc, PartyRole by, String contactType) {
        String[] res = null;
        StringBuilder qc = new StringBuilder("insert into party_role__party_contact (partyid, contactid, type, created, status)");
        StringBuilder qv = new StringBuilder("('" + pr.partyid + "', '" + prc.contactid + "', '" + contactType + "', current_timestamp, 'active')");

        if (Objects.nonNull(by)) {
            String qm = selectPartyRoleWithPrivilegesSQL(by, "count(upr.*)", Privileges.ROLE_CREATE.name() + "','" + Privileges.ROLE_UPDATE.name());
            res = new String[2];
            res[0] = qm;
            res[1] = qc.toString() + " values " + qv.toString();
        }
        return res;
    }

    private void insertPartyRolePrivileges(PartyRole pr, PrivilegeSet privs, PartyRole by, Boolean validatePrivileges) {
        try {
            int j = 0;
            if (connect()) {
                String[] iqs = insertPartyRolePrivilegesSQL(pr, privs, by);
                int havePV = 0;
                try (Statement s = conn.dbc.createStatement()) {
                    if (!validatePrivileges) {
                        j++;
                    } else {
                        ResultSet uc = s.executeQuery(iqs[j++]);
                        havePV = resultCount(uc);
                        if (havePV == 0) {
                            throw new SensoraaSException(null, "Role does not have create/update role privileges: '" + by.name + "'.", SensoraaSErrorLevels.ERR);
                        }
                    }
                    s.executeUpdate(iqs[j++]);
                    System.out.println("Created mapping for role: " + pr.name + " and privileges : " + privs.getPrivileges());
                } catch (Exception ex) {
                    System.out.println(ex);
                    System.out.println("ERR>> Role: Unable to create mapping between role : '" + pr.name + "' and privileges:" + privs.getPrivileges() + ".");
                }
            }
        } catch (Exception ex) {
            System.out.println(ex);
            System.out.println("ERR>> Role: Unable to create mapping between role : '" + pr.name + "' and privileges:" + privs.getPrivileges() + ".");
        }
    }

    private String[] insertPartyRolePrivilegesSQL(PartyRole pr, PrivilegeSet privs, PartyRole by) {
        String[] res = null;
        StringBuilder qc = new StringBuilder("insert into party_role__privileges (partyid, privid)");
        StringBuilder qv = new StringBuilder(privs.getPrivileges().stream().map(priv -> "((select partyid from party_role where name ='" + pr.name + "'), (select privid from privileges where name = '" + priv.name() + "'))").collect(Collectors.joining(",")));

        if (Objects.nonNull(by)) {
            String qm = selectPartyRoleWithPrivilegesSQL(by, "count(upr.*)", Privileges.ROLE_CREATE.name() + "','" + Privileges.ROLE_UPDATE.name());
            res = new String[2];
            res[0] = qm;
            res[1] = qc.toString() + " values " + qv.toString();
        }
        return res;
    }

    public void addPrivileges(String role, PrivilegeSet privs, Boolean validatePrivileges, Object[] extCxt) throws SensoraaSException {
        PartyRole by = usePartyRole(extCxt, Privileges.ROLE_CREATE);
        if (by != null) {
            PartyRole pr = new PartyRole();
            pr.name = role;
            insertPartyRolePrivileges(pr, privs, by, validatePrivileges);
        }
    }

    public Authourity insertAuthority(String password, String contact, Boolean validatePrivileges, Object[] extCxt) throws SensoraaSException {
        Authourity res = null;
        PartyRole by = usePartyRole(extCxt, Privileges.ROLE_CREATE);
        if (by != null) {
            Authourity authourity = new Authourity();
            authourity.authid = Locator.UIDGen.getNextUID(authourity.getClass());
            authourity.type = "LOCAL";
            authourity.hash = password;
            PartyContact prc = new PartyContact();
            prc.details = contact;
            res = insertAuthority(authourity, prc, validatePrivileges, by);
        }
        return res;
    }

    public Authourity insertAuthority(Authourity authority, PartyContact prc, Boolean validatePrivileges, PartyRole by) throws SensoraaSException {
        Authourity res = null;
        int added = 0;
        boolean throwEx = false;
        String exString = null;

        SensoraaSErrorNos err = SensoraaSErrorNos.findByValue(0);
        int j = 0;
        int cnt = 0;

        String[] q = selectPartyContactSQL(prc, "count(ob.*)", by);
        if (connect()) {
            try (Statement s = conn.dbc.createStatement();
                 ResultSet r = s.executeQuery(q[0])) {
                cnt = resultCount(r);
                if (cnt == 0) {
                    throwEx = true;
                    err = null;
                    exString = "ERR>> RolePool: insertAuthority - no instances of contact: '" + prc.details + "'.";
                    System.out.println("ERR>> RolePool: insertAuthority - no instances of contact: '" + prc.details + "'.");
                } else {
                    try {
                        String[] iqs = insertAuthoritySQL(authority, prc, by);
                        j = 0;
                        int havePV = 0;
                        if (!validatePrivileges) {
                            j++;
                        } else {
                            ResultSet uc = s.executeQuery(iqs[j++]);
                            havePV = resultCount(uc);
                            if (havePV == 0) {
                                throw new SensoraaSException(null, "Role does not have create/update role privileges: '" + by.name + "'.", SensoraaSErrorLevels.ERR);
                            }
                        }
                        s.executeUpdate(iqs[j++]);
                        s.executeUpdate(iqs[j++]);
                        res = authority;
                        System.out.println("Created mapping for contact: " + prc.details + " and authourities : " + authority.authid);
                    } catch (Exception eex) {
                        System.out.println(eex);
                        System.out.println("ERR>> RolePool: insertAuthority - unable to insert authority for : '" + prc.details + "'.");
                    }
                }
            } catch (Exception ex) {
                System.out.println(ex);
                System.out.println("ERR>> RolePool: insertAuthority - sql error inserting authority for: '" + prc.details + "'.");
            }
            if (throwEx) {
                throw new SensoraaSException(err, exString, SensoraaSErrorLevels.ERR);
            }
        }
        return res;
    }

    private String[] insertAuthoritySQL(Authourity authourity, PartyContact prc, PartyRole by) {
        String[] res = null;
        StringBuilder qc = new StringBuilder("insert into authourities (authid, type, hash, created, updated, status)");
        StringBuilder qv = new StringBuilder("('" + authourity.authid + "', '" + authourity.type + "', '" + authourity.hash + "', current_timestamp, current_timestamp, 'active')");

        StringBuilder qic = new StringBuilder("insert into party_contact__authourities (contactid, authid)");
        StringBuilder qiv = new StringBuilder("((select contactid from party_contact where details = '" + prc.details + "'), '" + authourity.authid + "')");

        if (Objects.nonNull(by)) {
            String qm = selectPartyRoleWithPrivilegesSQL(by, "count(upr.*)", Privileges.ROLE_CREATE.name() + "','" + Privileges.ROLE_UPDATE.name());
            res = new String[3];
            res[0] = qm;
            res[1] = qc.toString() + " values " + qv.toString();
            res[2] = qic.toString() + " values " + qiv.toString();
        }
        return res;
    }

    public void insertDeviceNetworkRoleMapping(String role, List<String> networks, List<String> devices, Object[] extCxt) throws SensoraaSException {
        PartyRole by = usePartyRole(extCxt, Privileges.ROLE_CREATE);
        if (by != null) {
            insertDeviceNetworkRoleMapping(role, networks, devices, by);
        }
    }

    public int assignDevicesAndNetworksToPartyRole(String role, Map<String, List<String>> networkDeviceMaps, Object[] extCxt) throws SensoraaSException {
        PartyRole by = usePartyRole(extCxt, Privileges.ROLE_CREATE);
        if (by != null) {
            return assignDevicesAndNetworksToPartyRole(role, networkDeviceMaps, by);
        }
        return 0;
    }

    private int assignDevicesAndNetworksToPartyRole(String role, Map<String, List<String>> networkDeviceMaps, PartyRole by) {
        int res = 0;
        String[] dq = deleteDeviceNetworkRoleMappingSQL(role, networkDeviceMaps, by);
        System.out.printf("%nDBG>> RolePool: assignDevicesAndNetworksToPartyRole - queries[0]: %s \n queries[1]:  %s", dq[0], dq[1]);

        int deleted = 0;

        if (connect()) {
            try (Statement s = conn.dbc.createStatement()) {
                conn.dbc.setAutoCommit(false);

                if (!networkDeviceMaps.isEmpty())
                    deleted = s.executeUpdate(dq[0]);
                if (!networkDeviceMaps.isEmpty())
                    deleted = s.executeUpdate(dq[1]);
                res = deleted;
                System.out.printf("%nDBG>> RolePool: assignDevicesAndNetworksToPartyRole - Records Deleted");
                for (Map.Entry<String, List<String>> records : networkDeviceMaps.entrySet()) {
                    insertDeviceNetworkRoleMapping(role, Collections.singletonList(records.getKey()), records.getValue(), by);
                }
                conn.dbc.commit();
                conn.dbc.setAutoCommit(true);
            } catch (Exception ex) {
                try {
                    conn.dbc.rollback();
                } catch (SQLException e) {
                    System.out.println("ERR>> RolePool: assignDevicesAndNetworksToPartyRole - Exception occurred in Rollback");
                    throw new RuntimeException(e);
                }
                System.out.println(ex);
                System.out.println("ERR>> RolePool: assignDevicesAndNetworksToPartyRole - sql error from mapping , for devices: '" + networkDeviceMaps + "', and networks: '" + networkDeviceMaps + "'.");
            }

            return res;
        }
        return res;
    }

    private String[] deleteDeviceNetworkRoleMappingSQL(String role, Map<String, List<String>> networkDeviceMaps, PartyRole by) {
        String[] res = null;
        StringBuilder qc = new StringBuilder("delete from party_role__device_info__device_network__party_role__location where ");

        StringBuilder qN = new StringBuilder();
        StringBuilder qD = new StringBuilder();

        PartyRole partyRole = findPartyRole(role, "");
        StringBuilder qv = new StringBuilder(" and partyid = '" + partyRole.partyid + "';");

        res = new String[2];

        res[0] = qc.toString().concat(" uid is not null ").concat(qD.toString()).concat(qv.toString());
        res[1] = qc.toString().concat(" netid is not null ").concat(qN.toString()).concat(qv.toString());

        return res;
    }

    private static void formatForSqlInClause(Map<String, List<String>> map, StringBuilder networkIds, StringBuilder deviceList) {
        map.entrySet().forEach(entry -> {
            networkIds.append("'").append(entry.getKey()).append("', ");
            deviceList.append("'").append(String.join("', '", entry.getValue())).append("', ");
        });

        // Remove the trailing comma and space
        if (!networkIds.isEmpty()) {
            networkIds.setLength(networkIds.length() - 2);
        }

        if (!deviceList.isEmpty()) {
            deviceList.setLength(deviceList.length() - 2);
        }
    }

    private void insertDeviceNetworkRoleMapping(String role, List<String> networks, List<String> devices, PartyRole by) {
        try {
            int j = 0;
            if (connect()) {
                String[] iqs = insertDeviceNetworkRoleMappingSQL(role, networks, devices, by);
                System.out.printf("%nDBG>> RolePool: insertDeviceNetworkRoleMapping - queries[0]: %s \n queries[1]:  %s", iqs[0], iqs[1]);
                int havePV = 0;
                if (iqs.length == 2) {
                    try (Statement s = conn.dbc.createStatement();
                         ResultSet r = s.executeQuery(iqs[j++])) {
                        havePV = resultCount(r);
                        if (havePV == 0) {
                            throw new SensoraaSException(null, "Role does not have create/update role privileges: '" + by.name + "'.", SensoraaSErrorLevels.ERR);
                        } else {
                            s.executeUpdate(iqs[j++]);
                            System.out.println("DBG>> RolePool: insertDeviceNetworkRoleMapping - Created mapping between role : '" + role + "' and networks :" + networks + " and devices : " + devices + ".");
                        }
                    }
                }
            }
        } catch (Exception ex) {
            System.out.println(ex);
            System.out.println("ERR>> Role: Unable to create mapping between role : '" + role + "' and networks :" + networks + " and devices : " + devices + ".");
        }
    }

    private String[] insertDeviceNetworkRoleMappingSQL(String role, List<String> networks, List<String> devices, PartyRole by) {
        String[] res = null;
        StringBuilder qc = new StringBuilder("insert into party_role__device_info__device_network__party_role__location (partyid, uid, netid)");

        StringBuilder qv1 = new StringBuilder(networks.stream().map(net -> "((select partyid from party_role where name = '" + role + "'), null, '" + net + "')").collect(Collectors.joining(",")));
        StringBuilder qv2 = new StringBuilder(devices.stream().map(dev -> "((select partyid from party_role where name = '" + role + "'), '" + dev + "', null)").collect(Collectors.joining(",")));
        StringBuilder qv = new StringBuilder();
        if (qv1.length() > 0 && qv2.length() > 0) {
            qv.append(qv1).append(",").append(qv2);
        }


        if (Objects.nonNull(by)) {
            String qm = selectPartyRoleWithPrivilegesSQL(by, "count(upr.*)", Privileges.ROLE_CREATE.name() + "','" + Privileges.ROLE_UPDATE.name());
            res = new String[2];
            res[0] = qm;
            res[1] = qc.toString() + " values " + qv.toString();
        }
        return res;
    }

  public Party getContextTenancy(Object[] extCxt) {
    Party res = null;
    
    
    return(res);
  }
}
