// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

package sensoraas_api.agent;

import org.apache.thrift.TException;
import sensoraas_api.api.*;
import sensoraas_api.handler.DeviceManager;
import sensoraas_api.handler.SensoraaSHandler;

import java.util.List;
import java.util.Objects;

public class SensoraasAgentHandler implements SensorAsAServiceAgent.Iface {

    SensoraaSHandler handler = null;
    DeviceManager DevManager = null;
    sensoraas_api.agent.AgentManager agentManager = null;

    public SensoraasAgentHandler(AgentManager tm, SensoraaSHandler sh) throws Exception {
        super();
        handler = sh;
        agentManager = tm;
        DevManager = new DeviceManager(agentManager.locator, sh);
    }

    Object[] checkContext(SensoraaSContext cxt) throws SensoraaSException {
        return handler.checkContext(cxt);
    }


    @Override
    public SensoraaSContext establishContext(AppOrgRoleContext agent, String notify_uri) throws TException {
        return handler.establishContext(agent, notify_uri);
    }

    @Override
    public Credentials getCredentials(PhysAddr physAddr, SensoraaSContext cxt) throws SensoraaSException {

        Object[] extCxt = checkContext(cxt);
        handler.writeLock();
        Credentials credentials = null;
        try {
            credentials = agentManager.findCredentialsByDevice(physAddr, extCxt);
        } finally {
            handler.writeUnlock();
        }

        if (Objects.nonNull(credentials)) {
            return credentials;
        } else {
            System.out.printf("Unable to find Device by MAC %s%n", physAddr.mac_identifier.MAC);
        }

        return null;
    }

    @Override
    public List<Streams> getStreamsByDevice(DeviceInfo deviceInfo, SensoraaSContext ctx) throws SensoraaSException, TException {
        return agentManager.getStreamsByDevice(deviceInfo);
    }

    @Override
    public DeviceInfo updateDevice(DeviceInfo deviceInfo, List<Streams> streamsList, SensoraaSContext ctx) throws SensoraaSException, TException {
        Object[] extCxt = checkContext(ctx);
        String name = deviceInfo.getName();
        handler.writeLock();
        try {
            deviceInfo = agentManager.updateDevice(deviceInfo, streamsList, extCxt);
        } finally {
            handler.writeUnlock();
        }

        if (Objects.nonNull(deviceInfo)) {
            return deviceInfo;
        } else {
            System.out.printf("Unable to find Device by Name %s%n", name);
        }
        return null;
    }

    @Override
    public DeviceInfo findByPhysAddr(PhysAddr physAddr, SensoraaSContext ctx) throws SensoraaSException, TException {
        Object[] extCxt = checkContext(ctx);
        handler.writeLock();
        DeviceInfo deviceInfo = null;
        try {
            deviceInfo = agentManager.findDeviceByPhysAddr(physAddr, extCxt);
        } finally {
            handler.writeUnlock();
        }

        if (Objects.nonNull(deviceInfo)) {
            return deviceInfo;
        } else {
            System.out.printf("Unable to find Device by MAC %s%n", physAddr.mac_identifier.MAC);
        }
        return null;
    }

    @Override
    public int updateDevicePhysicalAddressSQL(DeviceInfo deviceInfo, PhysAddr physAddr, SensoraaSContext ctx) throws SensoraaSException, TException {
        Object[] extCxt = checkContext(ctx);
        handler.writeLock();
        int i = 0;
        try {
            i = agentManager.updateDevicePhysicalAddressSQL(deviceInfo, physAddr);
        } finally {
            handler.writeUnlock();
        }

        if (i > 0) {
            return i;
        } else {
            System.out.printf("Unable to Update Physical Address by MAC %s%n", physAddr.mac_identifier.MAC);
        }
        return i;
    }

    @Override
    public int deleteDeviceStreams(DeviceInfo deviceInfo, SensoraaSContext ctx) throws SensoraaSException, TException {
        Object[] extCxt = checkContext(ctx);
        handler.writeLock();
        int i = 0;
        try {
            i = agentManager.deleteStreamsByDevice(deviceInfo);
        } finally {
            handler.writeUnlock();
        }

        if (i > 0) {
            return i;
        } else {
            System.out.printf("Unable to delete Streams By Device Info by DeviceId: %s%n", deviceInfo.getUid());
        }
        return i;
    }

    @Override
    public int addCredentials(Credentials credentials, String deviceInfo, SensoraaSContext ctx) throws SensoraaSException, TException {
        Object[] extCxt = checkContext(ctx);
        handler.writeLock();
        int i = 0;
        try {
            i = agentManager.addCredentials(credentials, deviceInfo, extCxt);
        } finally {
            handler.writeUnlock();
        }

        if (i > 0) {
            return i;
        } else {
            System.out.printf("Unable to Add Credentials for Device  %s%n", deviceInfo);
        }
        return i;
    }

    @Override
    public int updateCredentials(Credentials credentials, String deviceInfo, SensoraaSContext ctx) throws SensoraaSException, TException {
        Object[] extCxt = checkContext(ctx);
        handler.writeLock();
        int i = 0;
        try {
//            i = agentManager.(deviceInfo, physAddr);
        } finally {
            handler.writeUnlock();
        }

        if (i > 0) {
            return i;
        } else {
            System.out.printf("Unable to Update Credentials for Device  %s%n", deviceInfo);
        }
        return i;
    }

    @Override
    public int addSecurityGroup(String groupName, List<String> deviceInfo, String credentials, SensoraaSContext ctx) throws SensoraaSException, TException {
        Object[] extCxt = checkContext(ctx);
        handler.writeLock();
        int i = 0;
        try {
            i = agentManager.addSecurityGroup(groupName, deviceInfo, credentials, extCxt);
        } finally {
            handler.writeUnlock();
        }

        if (i > 0) {
            return i;
        } else {
            System.out.printf("Unable to Add Security Group with name %s%n", groupName);
        }
        return i;
    }

    @Override
    public int updateSecurityGroup(String groupName, List<String> deviceInfo, String credentials, SensoraaSContext ctx) throws SensoraaSException, TException {
        Object[] extCxt = checkContext(ctx);
        handler.writeLock();
        int i = 0;
        try {
            i = agentManager.addSecurityGroup(groupName, deviceInfo, credentials, extCxt);
        } finally {
            handler.writeUnlock();
        }

        if (i > 0) {
            return i;
        } else {
            System.out.printf("Unable to Update Security Group with name %s%n", groupName);
        }
        return i;
    }

    @Override
    public AgentConfiguration findAgentConfigurationByMACAddress(String macAddress, SensoraaSContext ctx) throws SensoraaSException, TException {
        Object[] extCxt = checkContext(ctx);
        handler.writeLock();
        AgentConfiguration agentConfiguration = null;
        try {
            agentConfiguration = agentManager.findAgentConfigurationByMACAddress(macAddress, extCxt);
        } finally {
            handler.writeUnlock();
        }

        return agentConfiguration;
    }

    @Override
    public List<AgentConfiguration> findAgentConfigurations(SensoraaSContext ctx) throws SensoraaSException, TException {
        Object[] extCxt = checkContext(ctx);
        handler.writeLock();
        List<AgentConfiguration> agentConfigurations = null;
        try {
            agentConfigurations = agentManager.findAgentConfigurations(extCxt);
        } finally {
            handler.writeUnlock();
        }

        return agentConfigurations;
    }

    @Override
    public void addAgentConfiguration(AgentConfiguration agentConfiguration, SensoraaSContext ctx) throws SensoraaSException, TException {
        Object[] extCxt = checkContext(ctx);
        handler.writeLock();
        int i = 0;

        try {
            i = agentManager.addAgentConfigurations(agentConfiguration, extCxt);
        } finally {
            handler.writeUnlock();
        }

        if (i > 0) {
            System.out.printf("AgentConfiguration Added Successfully For MAC: %s%n", agentConfiguration.macAddress);
        } else {
            System.out.printf("Unable to add AgentConfiguration for MAC: %s%n", agentConfiguration.macAddress);
        }
    }

    @Override
    public int updateAgentConfiguration(AgentConfiguration agentConfiguration, SensoraaSContext ctx) throws SensoraaSException, TException {
        return 0;
    }

}
