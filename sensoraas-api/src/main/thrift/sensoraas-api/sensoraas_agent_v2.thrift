/*
 @what Sensor-As-A-Service Agent Management API

 @version 0.2.10

 @note This is for prototype / testing purposes and is subject to change

*/

namespace java sensoraas_api.api
namespace py sensoraas_api

include "sensoraas_common_v2.thrift"

typedef sensoraas_common_v2.SensoraaSException AgentException
typedef sensoraas_common_v2.AppOrgRoleContext AgentRoleContext
typedef sensoraas_common_v2.SensoraaSContext AgentSensoraaSContext
typedef sensoraas_common_v2.PhysAddr AgentPhysAddr
typedef sensoraas_common_v2.DeviceInfo AgentDeviceInfo

enum AccessClass {
    ADMIN = 0,
    USER = 1
}

struct Credentials {
    1: string credId,
    2: string userId,
    3: string password
    4: bool active = true;
    5: AccessClass accessClass;
}

struct SecurityGroup {
    1: string sgId,
    2: string groupName,
    3: bool active = true;
}

struct Streams {
    1: string streamId,
    2: string url,
    3: string resolution,
    4: string codec,
    5: string protcol
}

struct AgentConfiguration {
    1: string macAddress,
    2: string agentId,
    3: string agentSchedule
    4: string configurationCheckSchedule
    5: bool ignoreSslVerification = true
    6: bool forceProcess = false
    7: bool hasScheduleUpdated = true
    ;
}

service SensorAsAServiceAgent {

    AgentSensoraaSContext establishContext(1: AgentRoleContext agent,
        2: string notify_uri) throws (1: AgentException e);

    Credentials getCredentials(1:required AgentPhysAddr phys_details,
        2: AgentSensoraaSContext cxt) throws (1: AgentException e);

    list<Streams> getStreamsByDevice(1: AgentDeviceInfo deviceInfo,
        2: AgentSensoraaSContext ctx) throws (1: AgentException e);

    AgentDeviceInfo updateDevice(1: AgentDeviceInfo deviceInfo,2: list<Streams> streamsList,
        3: AgentSensoraaSContext ctx) throws (1: AgentException e);

    AgentDeviceInfo findByPhysAddr(1: AgentPhysAddr physAddr,
        2: AgentSensoraaSContext ctx) throws (1: AgentException e);

    i32 updateDevicePhysicalAddressSQL(1: AgentDeviceInfo agentDeviceInfo,2: AgentPhysAddr physAddr,
        3: AgentSensoraaSContext ctx) throws (1: AgentException e);

    i32 deleteDeviceStreams(1: AgentDeviceInfo agentDeviceInfo,2: AgentSensoraaSContext ctx) throws (1: AgentException e);

    i32 addCredentials(1: required Credentials credentials, 2: string deviceInfo, 3: required AgentSensoraaSContext ctx) throws (1: AgentException e);

    i32 updateCredentials(1: required Credentials credentials, 2: string deviceInfo, 3: required AgentSensoraaSContext ctx) throws (1: AgentException e);

    i32 addSecurityGroup(1: required string groupName, 2: list<string> deviceInfo, 3: string credId,
        4: required AgentSensoraaSContext ctx) throws (1: AgentException e);

    i32 updateSecurityGroup(1: required string groupName, 2: list<string> deviceInfo, 3: string credId,
            4: required AgentSensoraaSContext ctx) throws (1: AgentException e);

    AgentConfiguration findAgentConfigurationByMACAddress(1: required string macAddress,
        2: required AgentSensoraaSContext ctx) throws (1: AgentException e);

    list<AgentConfiguration> findAgentConfigurations(1: required AgentSensoraaSContext ctx) throws (1: AgentException e);

    void addAgentConfiguration(1: required AgentConfiguration agentConfiguration,
        2: required AgentSensoraaSContext ctx) throws (1: AgentException e);

    i32 updateAgentConfiguration(1: required AgentConfiguration agentConfiguration,
            2: required AgentSensoraaSContext ctx) throws (1: AgentException e);

}
