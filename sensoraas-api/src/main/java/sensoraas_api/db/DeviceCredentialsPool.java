// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

package sensoraas_api.db;

import sensoraas_api.api.AgentConfiguration;
import sensoraas_api.api.Credentials;
import sensoraas_api.api.DeviceInfo;
import sensoraas_api.handler.ObjectLocators;

import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class DeviceCredentialsPool extends SensoraaSPool {

    String section = null;
    ObjectLocators Locator = null;

    public DeviceCredentialsPool(ObjectLocators ol) {
        super(ol);
        Locator = ol;
        String sec = ol.conf.getItem("auth-manager", "database-config");
        if (sec != null) {
            section = sec;
        } else {
            section = "database";
        }
    }

    public Credentials findCredentialsByDevice(DeviceInfo deviceInfo) {
        String qm = selectCredentialsByDeviceSQL(deviceInfo);

        System.out.printf("%nDBG>> %s : findCredentialsByDevice - Device Found with Id: %s, Name: %s - Query to be executed: %s%n", this.getClass().getName(), deviceInfo.getUid(), deviceInfo.getName(), qm);

        Credentials res = null;

        if (connect()) {
            try (Statement s = conn.dbc.createStatement();
                 ResultSet r = s.executeQuery(qm)) {
                r.next();
                res = resultCredentialsInfo(r);
            } catch (Exception ex) {
                System.out.println(ex);
                System.out.printf("%nERR>> DeviceCredentialsPool: selectCredentialsByDevice - sql select failed Key: ' %s'.%n", deviceInfo.getUid());
            }
        }

        System.out.printf("%nDBG>> %s : findCredentialsByDevice - Device Found with Id: %s, Name: %s - Credentials: %s%n", this.getClass().getName(), deviceInfo.getUid(), deviceInfo.getName(), res);

        return res;
    }

    public Credentials findCredentialsByDeviceInSecurityGroup(DeviceInfo deviceInfo) {
        String qm = selectCredentialsBySecurityGroupSQL(deviceInfo);

        Credentials res = null;

        if (connect()) {
            try (Statement s = conn.dbc.createStatement();
                 ResultSet r = s.executeQuery(qm)) {
                r.next();
                res = resultCredentialsInfo(r);
            } catch (Exception ex) {
                System.out.println(ex);
                System.out.printf("ERR>> DeviceCredentialsPool: selectCredentialsByDevice - sql select failed Key: ' %s'.", deviceInfo.getUid());
            }
        }
        return res;
    }

    private Credentials resultCredentialsInfo(ResultSet r) throws Exception {
        Credentials res = new Credentials();
        if (Objects.isNull(r)) {
            return null;
        }
        res.credId = r.getString("credid");
        res.userId = r.getString("userid");
        res.password = r.getString("password");
        res.active = r.getBoolean("active");

        return res;
    }

    private String selectCredentialsByDeviceSQL(DeviceInfo deviceInfo) {
        StringBuilder query = new StringBuilder("select c.* from credentials c ");
        query.append(" inner join device_info__credentials dc on dc.credentials_id = c.credid ");
        query.append(" where dc.device_id ='").append(deviceInfo.getUid()).append("' and c.active = '").append("true").append("'; ");
        return query.toString();
    }

    private String selectCredentialsBySecurityGroupSQL(DeviceInfo deviceInfo) {
        StringBuilder query = new StringBuilder("select c.* from credentials c ");
        query.append(" inner join security_group__credentials sgc ON c.credid = sgc.credentials_id ");
        query.append(" inner join security_group__device_info sgd on sgd.security_group_id  = sgc.security_group_id ");
        query.append(" where sgd.device_id ='").append(deviceInfo.getUid()).append("' and c.active = '").append("true").append("'; ");
        return query.toString();
    }


    public int insertCredentials(Credentials credentials, String deviceInfo, Object[] extCxt) {
        credentials.setCredId(Locator.UIDGen.getNextUID(Credentials.class));
        String[] q = insertCredentialsSQL(credentials, deviceInfo);
        int res = 0;
        if (connect()) {
            try (Statement s = conn.dbc.createStatement()) {
                conn.dbc.setAutoCommit(false);
                res = s.executeUpdate(q[0]);
                if (res > 0) {
                    res = s.executeUpdate(q[1]);
                }
                conn.dbc.commit();
                conn.dbc.setAutoCommit(true);
            } catch (Exception ex) {
                System.out.println(ex);
                System.out.println("ERR>> DeviceCredentialsPool: insertCredentials - sql error inserting Credentials, for :  DeviceId: '" + deviceInfo + "'.");
                try {
                    conn.dbc.rollback();
                } catch (Exception eex) {
                    System.out.println(eex);
                }
            }
        }
        return res;
    }

    private String[] insertCredentialsSQL(Credentials credentials, String deviceInfo) {
        StringBuilder qC = new StringBuilder("INSERT INTO credentials (credid, userid, password, active, create_date, modified_date)" +
                " VALUES ('" + credentials.getCredId() + "', '" + credentials.getUserId() + "', '" + credentials.getPassword() + "', '" + credentials.isActive() + "', 'now()', NULL); ");
        StringBuilder qM = new StringBuilder("INSERT INTO device_info__credentials (device_id, credentials_id) VALUES('" + deviceInfo + "', '" + credentials.getCredId() + "'); ");

        String[] qS = new String[2];
        qS[0] = qC.toString();
        qS[1] = qM.toString();
        return qS;
    }

    public int addAgentConfiguration(AgentConfiguration agentConfiguration, Object[] extCxt) {
        int res = 0;
        int added = 0;
        String iq = insertAgentConfigurationSQL(agentConfiguration);

        if (iq != null && connect()) {
            try (Statement s = conn.dbc.createStatement()) {
                conn.dbc.setAutoCommit(false);
                added = s.executeUpdate(iq);
                conn.dbc.commit();
                conn.dbc.setAutoCommit(true);
                res = added;
            } catch (Exception ex) {
                System.out.println(ex);
                System.out.println("ERR>> DeviceCredentialsPool: insertAgentConfigurationSQL - sql error inserting agent_configuration, for :  MAC Address: '" + agentConfiguration.macAddress + "'.");
                try {
                    conn.dbc.rollback();
                } catch (Exception eex) {
                    System.out.println(eex);
                }
            }
        }
        return res;
    }

    public int updateAgentConfiguration(AgentConfiguration agentConfiguration, Object[] extCxt) {
        int res = 0;
        int added = 0;
        String iq = updateAgentConfigurationSQL(agentConfiguration);

        if (iq != null && connect()) {
            try (Statement s = conn.dbc.createStatement()) {
                conn.dbc.setAutoCommit(false);
                added = s.executeUpdate(iq);
                conn.dbc.commit();
                conn.dbc.setAutoCommit(true);
                res = added;
            } catch (Exception ex) {
                System.out.println(ex);
                System.out.println("ERR>> DeviceCredentialsPool: updateAgentConfiguration - sql error inserting agent_configuration, for :  MAC Address: '" + agentConfiguration.macAddress + "'.");
                try {
                    conn.dbc.rollback();
                } catch (Exception eex) {
                    System.out.println(eex);
                }
            }
        }
        return res;
    }

    private String insertAgentConfigurationSQL(AgentConfiguration agentConfiguration) {
        StringBuilder qr = new StringBuilder(" INSERT INTO agent_configuration ");
        qr.append(" (mac_address, agent_id, " +
                "agent_schedule, configuration_check_schedule, ssl_verification," +
                "force_process, has_schedule_updated, created_date, modified_date) ");
        qr.append(" VALUES('").append(agentConfiguration.macAddress).append("', '").append(agentConfiguration.agentId).append("', ").append("'").append(agentConfiguration.agentSchedule).append("', '").append(agentConfiguration.configurationCheckSchedule).append("',").append("'").append(agentConfiguration.ignoreSslVerification).append("', '").append(agentConfiguration.forceProcess).append("', ").append("'").append(agentConfiguration.hasScheduleUpdated).append("', '").append(new Date(System.currentTimeMillis())).append("' ); ");
        return qr.toString();
    }

    private String updateAgentConfigurationSQL(AgentConfiguration agentConfiguration) {
        StringBuilder qr = new StringBuilder(" UPDATE agent_configuration " +
                "SET agent_schedule='" + agentConfiguration.agentSchedule + "', configuration_check_schedule='" + agentConfiguration.configurationCheckSchedule + "'," +
                " ssl_verification='" + agentConfiguration.ignoreSslVerification + "', force_process='" + agentConfiguration.forceProcess + "'," +
                " has_schedule_updated='" + agentConfiguration.hasScheduleUpdated + "', modified_date='" + new Date(System.currentTimeMillis()) + "'" +
                "WHERE mac_address=''; ");
        return qr.toString();
    }

    public int addSecurityGroup(String groupName, List<String> deviceInfo, String credentials, Object[] extCxt) {

        return 0;//insertSecurityGroup(groupName, deviceInfo, credentials);
    }

    public AgentConfiguration findAgentConfigurationByMACAddress(String macAddress, Object[] extCxt) {
        String qm = findAgentConfigurationByMACAddressSQL(macAddress);

        AgentConfiguration res = null;

        if (connect()) {
            try (Statement s = conn.dbc.createStatement();
                 ResultSet r = s.executeQuery(qm)) {
                r.next();
                res = resultAgentConfig(r);
            } catch (Exception ex) {
                System.out.println(ex);
                System.out.printf("ERR>> DeviceCredentialsPool: findAgentConfigurationByMACAddress - sql select failed Key: ' %s'.", macAddress);
            }
        }
        return res;
    }

    public List<AgentConfiguration> findAgentConfigurations(Object[] extCxt) {
        String qm = findAgentConfigurationsSQL();

        List<AgentConfiguration> res = new ArrayList<>();

        if (connect()) {
            try (Statement s = conn.dbc.createStatement()) {
                try (ResultSet r = s.executeQuery(qm)) {
                    while (r.next()) {
                        AgentConfiguration agentConfiguration = resultAgentConfig(r);
                        res.add(agentConfiguration);
                    }
                } catch (Exception eex) {
                    System.out.println(eex);
                    System.out.println("ERR>> DeviceCredentialsPool: findAgentConfigurations - sql. ");
                }
            } catch (Exception ex) {
                System.out.println(ex);
                System.out.println("ERR>> DeviceCredentialsPool: findAgentConfigurations - sql. ");
            }
        }
        return res;
    }

    private AgentConfiguration resultAgentConfig(ResultSet r) throws SQLException {
        AgentConfiguration res = new AgentConfiguration();
        if (Objects.isNull(r)) {
            return null;
        }
        res.agentId = r.getString("agent_id");
        res.agentSchedule = r.getString("agent_schedule");
        res.configurationCheckSchedule = r.getString("configuration_check_schedule");
        res.ignoreSslVerification = r.getBoolean("ssl_verification");
        res.forceProcess = r.getBoolean("force_process");
        res.hasScheduleUpdated = r.getBoolean("has_schedule_updated");

        return res;
    }

    private String findAgentConfigurationByMACAddressSQL(String macAddress) {
        return "select ac.* from agent_configuration ac where ac.mac_address = '" +
                macAddress +
                "';";
    }

    private String findAgentConfigurationsSQL() {
        return "select ac.* from agent_configuration ac;";
    }
}
