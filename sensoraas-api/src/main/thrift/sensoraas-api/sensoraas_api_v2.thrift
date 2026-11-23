/*
 @what Sensor-As-A-Service Device Discovery API
 
 @version 0.2.18
 
 @note This is for prototype / testing purposes and is subject to change 

*/

namespace java sensoraas_api.api
namespace py sensoraas_api

include "sensoraas_common_v2.thrift"

typedef sensoraas_common_v2.SensoraaSException DiscoveryException
typedef sensoraas_common_v2.AppOrgRoleContext DiscoveryRoleContext
typedef sensoraas_common_v2.SensoraaSContext DiscoverySensoraaSContext
typedef sensoraas_common_v2.Party DiscoveryParty
typedef sensoraas_common_v2.PhysAddr DiscoveryPhysAddr
typedef sensoraas_common_v2.T3GPPDev DiscoveryT3GPPDev
typedef sensoraas_common_v2.MACDev DiscoveryMACDev
typedef sensoraas_common_v2.SourceCharacteristics DiscoverySourceCharacteristics
typedef sensoraas_common_v2.DeviceInfo DiscoveryDeviceInfo
typedef sensoraas_common_v2.IPAddress DiscoveryIPAddress
typedef sensoraas_common_v2.DeviceProfile DiscoveryDeviceProfile

enum PathType {
/* @type When establishing a path, what is this for ? */
  CONFIGURE = 0,
  LOG = 1,
  STREAM = 2,
  DATA = 3,
  OTHER = 4
}

enum AccessType {
  MANAGED = 0,
  EXCLUSIVE = 1,
  SHARED = 2
}

struct PassThroughArgs {
/* @type to allow passing argments through to onvif methods */
  1: optional list<string> passargs;
}

struct DeviceNetwork {
/* @type constrain the search to only particular networks, network_id='*' == all */
  1: string network_id,
  2: optional string plmn_id,
  3: optional string snssai_id,
  4: bool visible = true,
  5: string netid
}

enum LocType {
/* @type What are the location types:
     Geo-Political: [{Australia, Victoria, City of Yarra} , {USA, Texas, Plano}
     Postal: zip code / postal code [optional country]
     Polygon: an area
     Location: specific location - 56 Smith St, San Fracisco, California */
  NONE = 0,
  GEOPOLITICAL = 1,
  POSTAL = 2,
  POLYGON = 3,
  ADDRESS = 4
}

struct LocationGeoPolitical {
/* @type geo-political boundary ie city/suburb, state, country */
   1: list<string> lines;
}

struct LocationPostal {
/* @type postal boundary ie: jurisdiction (USA) and zip/post code */
  1: string jurisdiction,
  2: string code
}

struct LocationAddress {
/* @type Location can have multiple lines */
  1: list<string> lines
}

struct GeoPoint {
/* @type Geographic Point */
  1: double latitude,
  2: double longtitude
}

struct Polygon {
/* @type Polygon is list of geographic points */
  1: list<GeoPoint> geo_point
}

union LocationValue {
/* @type For general location is could be: any of geo-political / postal boundary, address or explicit polygon */
  1: LocationGeoPolitical geopolitical_boundary;
  2: LocationPostal postal_area,
  3: Polygon boundary,
  4: LocationAddress address
}

struct DeviceLocation {
/* @type So constrain search by by location */
  1: LocType type,
  2: LocationValue value
}

struct ConnectPath {
/* @type The result of Path establishment request is provided as "uri" which has:
     Path type: configuration, event / monitoring or gettting access to sensor stream
     Access Type: Exclusive or Shared [ie read]
     From: source to optional target */
  1: string uri,
  2: PathType type,
  3: DiscoverySourceCharacteristics provided,
  4: AccessType access,
  5: string source_uid,
  6: optional string target_uid,
  7: string authToken;
}

service SensorAsAService {
/* @type The service expose to Application Service Provider */
  
  DiscoverySensoraaSContext establishContext(1: DiscoveryRoleContext agent,
     2: string notify_uri)
     throws (1: DiscoveryException e);
  
  i32 authourity(1: DiscoveryParty agent, 2: DiscoveryParty rep, 3: string auth, 4: DiscoverySensoraaSContext cxt) throws (1: DiscoveryException e);
  
  void addNetwork(1:required DeviceNetwork net, 2: DiscoverySensoraaSContext cxt) throws (1: DiscoveryException e);
  
      string addDevice(1:required DiscoveryDeviceInfo details, 2:DeviceNetwork toNet,
     3: DiscoverySensoraaSContext cxt) throws (1: DiscoveryException e);

  void updateVisibility(1: string devID, 2: DeviceNetwork net,
      3: list<string> rights,
      4: DiscoverySensoraaSContext cxt) throws (1: DiscoveryException e);

  void updateSubscriptionDetails(1: string IMEI, 2: string IMSI,
      3: DiscoveryParty account,
      4: DeviceNetwork in_network,
      /* 5: DeviceLocation dev_location, */
      5: DiscoverySensoraaSContext cxt) throws (1: DiscoveryException e);

  void updateLocationInstallDetails(1:required DiscoveryDeviceInfo details,
      2: DiscoveryParty account,
      3: DeviceNetwork in_network,
      4: DeviceLocation dev_location
      5: DiscoverySensoraaSContext cxt) throws (1: DiscoveryException e);
      
  void updateDeviceIPAddress(1:required DiscoveryPhysAddr phys_details,
     2: DiscoveryIPAddress addr, 3: DiscoverySensoraaSContext cxt) throws (1: DiscoveryException e);

  list<DeviceNetwork> getDeviceNetworks(1: DiscoverySensoraaSContext cxt) throws (1: DiscoveryException e);
  
  list<DiscoveryDeviceInfo> findDevices(1:required DiscoveryDeviceProfile devtype,
     2: DeviceLocation in_location,
     3: DeviceNetwork in_network,
     4: DiscoverySensoraaSContext cxt) throws (1: DiscoveryException e);

  DiscoveryDeviceInfo findDeviceByPhysAddr(1:required DiscoveryPhysAddr phys_details,
     2: DiscoverySensoraaSContext cxt) throws (1: DiscoveryException e);

  string registerToDevice(1:required string uid,
     2: string notify_uri, 3: DiscoverySensoraaSContext cxt) throws (1: DiscoveryException e);
     
  void unregisterFromDevice(1:required string uid,
     2: string notify_uri, 3: string auth_token, 4: DiscoverySensoraaSContext cxt)
     throws (1: DiscoveryException e);

  list<DiscoveryIPAddress> getIPAddresses(1:required string uid, 2: DiscoverySensoraaSContext cxt)
     throws (1: DiscoveryException e);
  
  // Use for PTZ and other passthrough requests 
  list<string> requestDevicePassThrough(1: required string uid, 2: string getconfig,
     3: PassThroughArgs passargs,  4: string notify_uri, 5: DiscoverySensoraaSContext cxt)
     throws (1: DiscoveryException e);
  
  void addProxy(1: required DiscoveryPhysAddr phys_dev, 2: DiscoveryPhysAddr phys_proxy, 3: DiscoverySensoraaSContext cxt)
     throws(1: DiscoveryException e);
     
  void removeProxy(1: required DiscoveryPhysAddr phys_dev, 2: DiscoverySensoraaSContext cxt)
     throws(1: DiscoveryException e);

  list<ConnectPath> establishExternalPath(1:required string uid,
     2: string purpose,
     3: PathType type,
     4: AccessType access,
     5: DiscoverySourceCharacteristics want,
     6: DiscoverySensoraaSContext cxt) throws (1: DiscoveryException e);

  /* ConnectPath establishConnectionPath(1:required string uid1,
     2: string purpose_uid1,
     3: string uid2,
     4: string purpose_uid2,
     5: PathType type,
     6: AccessType access,
     7: SensoraaSContext cxt) throws (1: DiscoveryException e); */
     
  void closePaths(1:required list<ConnectPath> paths,
     2: DiscoverySensoraaSContext cxt) throws (1: DiscoveryException e);

  void load(1:required string dumpFile, 2: bool json, 3: DiscoverySensoraaSContext cxt) throws (1: DiscoveryException e);
  void dump(1:required bool toConsole, 2: string dumpFile, 3: bool json, 4: DiscoverySensoraaSContext cxt) throws (1: DiscoveryException e);
}

