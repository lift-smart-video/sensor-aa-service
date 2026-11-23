/*
 @what Sensor-As-A-Service Tenancy Management API
 
 @version 0.2.10
 
 @note This is for prototype / testing purposes and is subject to change 

*/

namespace java sensoraas_api.api
namespace py sensoraas_api

include "sensoraas_common_v2.thrift"

typedef sensoraas_common_v2.SensoraaSException TenancyException
typedef sensoraas_common_v2.AppOrgRoleContext TenancyRoleContext
typedef sensoraas_common_v2.SensoraaSContext TenancySensoraaSContext
typedef sensoraas_common_v2.Privileges TenancyPrivileges
typedef sensoraas_common_v2.Party TenancyParty

struct PrivilegeSet {
  1: set<TenancyPrivileges> privileges
}


service SensorAsAServiceTenancy {
/* @type The service expose to Application Service Provider */
  
  TenancySensoraaSContext establishContext(1: TenancyRoleContext agent,
     2: string notify_uri) throws (1: TenancyException e);
  
  TenancyParty getContextTenancy(1: TenancySensoraaSContext cxt) throws (1: TenancyException e);
  
  i32 authourity(1: TenancyParty agent, 2: TenancyParty rep, 3: string auth,
     4: TenancySensoraaSContext cxt) throws (1: TenancyException e);
  
  void addContact(1:required string value, 2: bool validated,
     3: TenancySensoraaSContext cxt) throws (1: TenancyException e);
     
  void validateContact(1: required string value, 2: TenancySensoraaSContext cxt)
     throws (1: TenancyException e);
  
  void addUserRole(1:required string name, 2:required string contact,
     3: PrivilegeSet privs,
     4: TenancySensoraaSContext cxt) throws (1: TenancyException e);

  void addTenancy(1: required string name, 2: required string manager,
      3: TenancySensoraaSContext cxt) throws (1: TenancyException e);
      
  void removeTenancy(1: required string name, 2: required bool all,
      3: TenancySensoraaSContext cxt) throws (1: TenancyException e);
      
  void addGroupRole(1: required string name, 2: required string contact,
      3: PrivilegeSet privs,
      4: TenancySensoraaSContext cxt) throws (1: TenancyException e);
      
  void addApplicationRole(1: required string name, 2: required string contact,
      3: PrivilegeSet privs,
      4: TenancySensoraaSContext cxt) throws (1: TenancyException e);

  void addToGroup(1: required string parent, 2: required string child,
      3: TenancySensoraaSContext cxt) throws (1: TenancyException e);

  void removeupFromGroup(1: required string parent, 2: required string child,
      3: TenancySensoraaSContext cxt) throws (1: TenancyException e);
      
  void addPrivileges(1:required string role, 2: PrivilegeSet privs,
     3: TenancySensoraaSContext cxt) throws (1: TenancyException e);

  void removePrivileges(1: required string role, 2: PrivilegeSet privs,
     3: TenancySensoraaSContext cxt) throws (1: TenancyException e);

  void load(1:required string dumpFile, 2: bool json,
     3: TenancySensoraaSContext cxt) throws (1: TenancyException e);
  void dump(1:required bool toConsole, 2: string dumpFile,
     3: bool json, 4: TenancySensoraaSContext cxt) throws (1: TenancyException e);

  void addAuthority(1:required string authority, 2:required string contact,
      3: TenancySensoraaSContext cxt) throws (1: TenancyException e);

  void mapDevicesAndNetworksToPartyRole(1:required string role, 2:required list<string> networks,
      3:required list<string> devices, 4: TenancySensoraaSContext cxt) throws (1: TenancyException e);

  list<TenancyParty> findAllUsers(1: TenancySensoraaSContext cxt)
      throws (1: TenancyException e);

  i32 assignDevicesAndNetworksToPartyRole(1:required string role, 2:required map<string,list<string>> networkDeviceMaps,
            3: TenancySensoraaSContext cxt) throws (1: TenancyException e);
}

