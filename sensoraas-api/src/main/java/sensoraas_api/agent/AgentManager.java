// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

package sensoraas_api.agent;

import sensoraas_api.api.*;
import sensoraas_api.db.DeviceCredentialsPool;
import sensoraas_api.handler.ObjectLocators;
import sensoraas_api.handler.SensoraaSHandler;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public class AgentManager {

    ObjectLocators locator = null;
    boolean checkVisibility = true;
    Set<String> callbackTokens = new HashSet<>();
    Set<String> pathTokens = new HashSet<>();

    public AgentManager(ObjectLocators ol, SensoraaSHandler sh) {
        locator = ol;
        String udb = this.locator.conf.getItem("global", "locator");
        if (udb != null && udb.equals("db")) {
            this.locator.DevCred = new DeviceCredentialsPool(this.locator);
        }
    }

    public Credentials findCredentialsByDevice(PhysAddr physAddr, Object[] extCxt) throws SensoraaSException {
        // Need PhysAddr object as the below method query actually requires it
        DeviceInfo deviceInfo = this.locator.Pool.findDeviceByPhy(physAddr, "pa,px,ip", null, extCxt);
        Credentials credentials = null;
        if (!Objects.isNull(deviceInfo)) {
            System.out.printf("%nDBG>> %s : findCredentialsByDevice - Device Found with Id: %s, Name: %s, MAC: %s%n", this.getClass().getName(), deviceInfo.getUid(), deviceInfo.getName(), physAddr.mac_identifier);
            credentials = this.locator.DevCred.findCredentialsByDevice(deviceInfo);
        } else {
            throw new SensoraaSException(SensoraaSErrorNos.DEV_NOT_FOUND, "Unable to find Device", SensoraaSErrorLevels.ERR);
        }
        if (Objects.isNull(credentials)) {
            System.out.printf("%nDBG>> %s : findCredentialsByDevice - Device Found with Id: %s, Name: %s, MAC: %s - Going for SecurityGroupCredentials%n", this.getClass().getName(), deviceInfo.getUid(), deviceInfo.getName(), physAddr.mac_identifier);
            credentials = this.locator.DevCred.findCredentialsByDeviceInSecurityGroup(deviceInfo);
        }

        return credentials;
    }

    public DeviceInfo findDeviceByPhysAddr(PhysAddr physAddr, Object[] extCxt) throws SensoraaSException {
        // Need PhysAddr object as the below method query actually requires it
        return this.locator.Pool.findDeviceByPhy(physAddr, "pa,px,ip", null, extCxt);
    }

    public DeviceInfo updateDevice(DeviceInfo deviceInfo, List<Streams> streams, Object[] ctx) throws SensoraaSException {
        return this.locator.Pool.updateDeviceInfo(deviceInfo, streams, ctx);
    }

    public int updateDevicePhysicalAddressSQL(DeviceInfo deviceInfo, PhysAddr physAddr) throws SensoraaSException {
        return this.locator.Pool.updateDevicePhysicalAddress(deviceInfo, physAddr);
    }

    public List<Streams> getStreamsByDevice(DeviceInfo deviceInfo) throws SensoraaSException {
        return this.locator.Pool.findStreamsByDevice(deviceInfo);
    }
    public int deleteStreamsByDevice(DeviceInfo deviceInfo) throws SensoraaSException {
        return this.locator.Pool.deleteDeviceStreams(deviceInfo);
    }

    public int addCredentials(Credentials credentials, String deviceInfo, Object[] extCxt) {
        return this.locator.DevCred.insertCredentials(credentials, deviceInfo, extCxt);
    }

    public int addSecurityGroup(String groupName, List<String> deviceInfo, String credentials, Object[] extCxt) {
        return this.locator.DevCred.addSecurityGroup(groupName, deviceInfo, credentials, extCxt);
    }

    public AgentConfiguration findAgentConfigurationByMACAddress(String macAddress, Object[] extCxt) {
        return this.locator.DevCred.findAgentConfigurationByMACAddress(macAddress, extCxt);
    }
    public List<AgentConfiguration> findAgentConfigurations(Object[] extCxt) {
        return this.locator.DevCred.findAgentConfigurations(extCxt);
    }
    public int addAgentConfigurations(AgentConfiguration agentConfiguration, Object[] extCxt) {
        return this.locator.DevCred.addAgentConfiguration(agentConfiguration,extCxt);
    }
    public int updateAgentConfigurations(AgentConfiguration agentConfiguration, Object[] extCxt) {
        return this.locator.DevCred.addAgentConfiguration(agentConfiguration,extCxt);
    }
}
