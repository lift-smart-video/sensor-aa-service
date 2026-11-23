/*
 @what NWaaP [Sensor-As-A-Service] Discovery API
 
 @version 0.2.3
 
 @note This is for prototype / testing purposes and is subject to change 

*/

namespace java sensoraas_api.api
namespace py sensoraas_api

enum FeatureSets {
/* @type FeatureSets leverages Onvif device feature, but extended to allow for other device types */
  GENERAL = 0,
  VIDEO = 1,
  EVENTS = 2,
  AUDIO = 3,
  PTZ = 4,
  ADDITONAL = 5,
  RECORDING = 6,
  ACCESS = 7,
  ANALYTICS = 8,
  TRANSCODE = 9,
  THERMAL = 10,
  SMOKE = 11,
  METRICS = 12,
  TEMPRETURE = 13,
  VOLTAGE = 14,
  CURRENT = 15,
  CAPACTITY = 16,
  DECIBELS = 17,
  NETWORKING = 18
}

enum OnvifProfiles {
/* @type For Onvif compatible devices allow specification of onvif profiles supported */
  G = 0,
  S = 1,
  T = 2,
  C = 3,
  A = 4,
  D = 5,
  M = 6
}

enum PathType {
/* @type When establishing a path, what is this for ? */
  CONFIGURE = 0,
  LOG = 1,
  STREAM = 2,
  DATA = 3,
  OTHER = 4
}

enum AccessType {
/* @type Is this request for exclusive access or shared access */
  EXCLUSIVE = 0,
  SHARED_READ = 1
}

struct DeviceProfile {
/* @type Defines the type of the device */
  1: set<FeatureSets> features,
  2: optional set<OnvifProfiles> onvif_profiles
}

struct T3GPPDev {
/* @type For 3GPP device the physical network address details */
  1: string IMEI,
  2: optional string SIM,
  3: optional string IMSI,
  4: optional string MSISDN
}

struct MACDev {
/* @type For a wired device the phyiscal MAC address */
  1: string MAC
}

struct PhysAddr {
/* @type The physical device interface address and the IP address that it has been allocated */
  1: string if_id,
  2: optional string if_vid,
  3: optional T3GPPDev t3gpp_identifier,
  4: optional MACDev  mac_identifier
}

struct IPAddress {
/* @type The IP address, which could be a FQDN, ipv4 or ipv6 address and
     as a device can have multiple interfaces, each can be ascribed a purpose, to distinguish these */
  1: string ipv4,
  2: optional string ipv6,
  3: optional string purpose,
  4: string if_id,
  5: optional string if_vid
}

struct ProxyRef {
  1: bool has_proxy = false;
  2: optional string uid,
  3: optional string if_id,
  4: optional string if_vid,
  5: optional string for_id,
  6: optional string for_vid
}

struct DeviceInfo {
/* @type Each devices is represented by the DeviceInfo instance.
     Each device is allocated a unique identifier [uid]
     The fields: manufacturer, model, firmware_version, serial_number, hardware_id are aligned with onvif */
  1: string uid,
  2: optional string name,
  3: string manufacturer,
  4: string model,
  5: optional string firmware_version,
  6: optional string serial_number,
  7: optional string hardware_id,
  8: optional list<IPAddress> ip_addresses,
  9: optional list<PhysAddr> phys_identifiers,
  10: optional DeviceProfile profile,
  11: optional list<ProxyRef> proxies,
  12: bool visible = false
}

struct PassThroughArgs {
/* @type to allow passing argments through to onvif methods */
  1: optional list<string> passargs;
}

struct DeviceNetwork {
/* @type constrain the search to only particular networks */
  1: string network_id,
  2: optional string plmn_id,
  3: optional string snssai_id,
  4: bool visible = false,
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
  3: AccessType access,
  4: string source_uid,
  5: optional string target_uid,
  6: string authToken;
}

enum Roles {
/* @type What are the roles that parties can play ? */
  APP_PROVIDER = 0,
  LOCATION_CONTROLLER = 1,
  DEVICE_CONTROLLER = 2,
  DEVICE_MANAGER = 3
}

struct Party {
/* @type the role-player/org/person object against which agreements are established */
  1: list<string> party_id
}

struct Agreement {
/* What sensor can be accessed at what location by what app by what user role */
  1: DeviceInfo dev,
  2: Party device_controller,
  3: optional Party location_controller,
  4: optional Party app_provider,
  5: optional string user_role
}

struct AppOrgRoleContext {
/* Delegation / Security Context */
  1: Party app_provider,
  2: Party representing,
  3: string role
}

struct Context {
/* Encrypted tokens, keys maintained by Server */
  1: list<string> tokens
}

exception DiscoveryException {
/* @type Things can go wrong ... */
  1: i32 errno,
  2: string info,
  3: i16 level
}

service SensorAsAService {
/* @type The service expose to Application Service Provider */
  
  Context establishContext(1: AppOrgRoleContext delegatedRole,
     2: string notify_uri)
     throws (1: DiscoveryException e);
     
  void addNetwork(1:required DeviceNetwork net, 2: Context cxt) throws (1: DiscoveryException e);
  
  string addDevice(1:required DeviceInfo details, 2:DeviceNetwork toNet,
     3: Context cxt) throws (1: DiscoveryException e);

  void updateVisibility(1: string devID, 2: DeviceNetwork net,
      3: list<string> rights,
      4: Context cxt) throws (1: DiscoveryException e);

  void createSubscription(1: string IMEI, 2: string IMSI,
      3: Party account,
      4: DeviceNetwork in_network,
      /* 5: DeviceLocation dev_location, */
      5: Context cxt) throws (1: DiscoveryException e);

  void enrollDevice(1:required DeviceInfo details,
      2: Party account,
      3: DeviceNetwork in_network,
      4: DeviceLocation dev_location
      5: Context cxt) throws (1: DiscoveryException e);
      
  void updateDeviceIPAddress(1:required PhysAddr phys_details,
     2: IPAddress addr, 3: Context cxt) throws (1: DiscoveryException e);

  list<DeviceNetwork> getDeviceNetworks(1: Context cxt) throws (1: DiscoveryException e);
  
  list<DeviceInfo> findDevices(1:required DeviceProfile devtype,
     2: DeviceLocation in_location,
     3: DeviceNetwork in_network,
     4: Context cxt) throws (1: DiscoveryException e);

  string registerToDevice(1:required string uid,
     2: string notify_uri, 3: Context cxt) throws (1: DiscoveryException e);
     
  void unregisterFromDevice(1:required string uid,
     2: string notify_uri, 3: string auth_token, 4: Context cxt)
     throws (1: DiscoveryException e);

  list<IPAddress> getIPAddresses(1:required string uid, 2: Context cxt)
     throws (1: DiscoveryException e);
     
  list<string> getDeviceSelfDescription(1: required string uid, 2: string getconfig,
     3: PassThroughArgs passargs,  4: Context cxt)
     throws (1: DiscoveryException e);
  
  void addProxy(1: required PhysAddr phys_dev, 2: PhysAddr phys_proxy, 3: Context cxt)
     throws(1: DiscoveryException e);
     
  void removeProxy(1: required PhysAddr phys_dev, 2: Context cxt)
     throws(1: DiscoveryException e);

  list<ConnectPath> establishExternalPath(1:required string uid,
     2: string purpose,
     3: PathType type,
     4: AccessType access,
     5: Context cxt) throws (1: DiscoveryException e);

  ConnectPath establishConnectionPath(1:required string uid1,
     2: string purpose_uid1,
     3: string uid2,
     4: string purpose_uid2,
     5: PathType type,
     6: AccessType access,
     7: Context cxt) throws (1: DiscoveryException e);
     
  void closePath(1:required ConnectPath path,
     2: Context cxt) throws (1: DiscoveryException e);

  void load(1:required string dumpFile, 2: bool json) throws (1: DiscoveryException e);
  void dump(1:required bool toConsole, 2: string dumpFile, 3: bool json) throws (1: DiscoveryException e);
}

