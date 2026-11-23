/*
 @what Sensor-As-A-Service Discovery API
 
 @version 0.2.19
 
 @note This is for prototype / testing purposes and is subject to change 

*/

namespace java sensoraas_api.api
namespace py sensoraas_api

enum Privileges {
/* @type Is this request for exclusive access or shared access */
  ALL = 0,
  DEVICE_CREATE = 1,
  DEVICE_READ = 2,
  DEVICE_UPDATE = 3,
  DEVICE_DELETE = 4,
  LOCATION_CREATE = 5,
  LOCATION_READ = 6,
  LOCATION_UPDATE = 7,
  LOCATION_DELETE = 8,
  NETWORK_CREATE = 9,
  NETWORK_READ = 10,
  NETWORK_UPDATE = 11,
  NETWORK_DELETE = 12,
  ROLE_CREATE = 13,
  ROLE_READ = 14,
  ROLE_UPDATE = 15,
  ROLE_DELETE = 16,
  APP_CREATE = 17,
  APP_READ = 18,
  APP_UPDATE = 19,
  APP_DELETE = 20,
  DEVICE_ADMIN = 21,
  DEVICE_OPERATE = 22,
  DEVICE_USE = 23,
  DEVICE_DIRECT = 24,
  DEVICE_INDIRECT = 25,
  TENANCY_CREATE = 26,
  TENANCY_READ = 27,
  TENANCY_UPDATE = 28,
  TENANCY_DELETE = 29
}

enum Roles {
/* @type What are the roles that parties can play ? */
  GROUP = 0,
  API_ADMIN = 1,
  APP_PROVIDER = 2,
  USER = 3,
  TENANCY = 4
}

struct Party {
/* @type the role-player/org/person object against which agreements are established */
  1: Roles role,
  2: optional string name,
  3: optional string contact 
}

struct AppOrgRoleContext {
/* Delegation / Security Context */
  1: Party agent,
  2: string authority,
  3: list<Party> representing
}

struct SensoraaSContext {
/* Encrypted tokens, keys maintained by Server */
  1: list<string> tokens
}

enum SensoraaSErrorNos {
  DEV_NOT_FOUND = 1, INVALID_CONTEXT = 2,
  NETWORK_NOT_FOUND = 3, UNAUTHOURISED_OPERATION = 4, INVALID_AUTH_TOKEN = 5,
  NO_3GPP_SUBCRIPTION_FOUND = 6, NO_DEVICE_WITH_PHY_ADDR_FOUND = 7,
  DEV_NOT_LOCATED_OR_NOT_AUTHORISED = 8, NO_INTERFACE_FOR_PURPOSE = 9,
  INTERFACE_ID_NOT_FOUND = 10, PROXY_CHAIN_TRAVERSAL_FAILED = 11,
  INTERFACE_HAS_NO_IP = 12, DB_MAPPING_FAILED = 13, AUTHENTICATION_FAILED = 14, KEY_SIGN_FAILURE = 15,
  AMBIGUOUS_CONTROLLER = 16, API_VERSION_2_DB_ONLY = 17, ROLE_CONTACT_DUPLICATE_FAILURE = 18,
  ROLE_CONTACT_NOT_FOUND = 19, ROLE_ALREADY_DEFINED = 20, ROLE_DUPLICATE_FAILURE = 21
}

enum SensoraaSErrorLevels {
  EMERG = 0, ALERT = 1, CRIT = 2,
  ERR = 3, WARNING = 4, NOTICE = 5, INFO = 6, DEBUG = 7
}

exception SensoraaSException {
// @type Things can go wrong ...
  1: SensoraaSErrorNos errno,
  2: string info,
  3: SensoraaSErrorLevels level
}

struct PhysAddr {
/* @type The physical device interface address and the IP address that it has been allocated */
  1: string if_id,
  2: optional string if_vid,
  3: optional T3GPPDev t3gpp_identifier,
  4: optional MACDev  mac_identifier,
  5: optional string token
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

struct IPAddress {
/* @type The IP address, which could be a FQDN, ipv4 or ipv6 address and
     as a device can have multiple interfaces, each can be ascribed a purpose, to distinguish these */
  1: string ipv4,
  2: optional string ipv6,
  3: optional string purpose,
  4: string if_id,
  5: optional string if_vid
}

struct DeviceProfile {
/* @type Defines the type of the device */
  1: set<FeatureSets> features,
  2: optional set<OnvifProfiles> onvif_profiles
}

struct ProxyRef {
  1: bool has_proxy = false;
  2: optional string uid,
  3: optional string if_id,
  4: optional string if_vid,
  5: optional string for_id,
  6: optional string for_vid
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
  NETWORKING = 18,
  DISCOVERY = 19,
  PREVIEW = 20
}

struct SourceCharacteristics {
/* @type to specify stream consumption "have" & "wish" */
  1: SourceType type,
  2: Hint match,
  3: optional VideoFormat format,
  4: optional AudioFormat aformat,
  5: optional string hvratequal,
  6: optional string codec,
  7: optional string jitter,
  8: optional string latency,
  9: optional string protocol,
  10: optional string mime,
  11: optional string audio,
  12: optional string encoding,
  13: optional string apply
}

enum AudioFormat {
/* @type High Level Audio Formats */
  A_OTHER = 0,
  A_NONE = 1,
  A_MONO = 2,
  A_STEREO = 3
}

enum VideoFormat {
/* @type High Level Video Formats */
  V_OTHER = 0,
  V_RESERVED = 1,
  V_NTSC = 2 /* (720X480) */,
  V_PAL = 3 /* (720X576) */,
  V_QNTSC = 4 /* (352X240) */,
  V_QPAL = 5 /* (352X288) */,
  V_SNTSC = 6 /* (640X480) */,
  V_SPAL = 7 /* (768X576) */,
  V_FILM = 8 /* (352X240) */,
  V_NTSC_FILM = 9 /* (352X240) */,
  V_SQCIF = 10 /* (128X96) */,
  V_QCIF = 11 /* (176X144) */,
  V_CIF = 12 /* (352X288) */,
  V_4CIF = 13 /* (704X576) */,
  V_16CIF = 14 /* (1408X1152) */,
  V_QQVGA = 15 /* (160X120) */,
  V_QVGA = 16 /* (320X240) */,
  V_VGA = 17 /* (640X480) */,
  V_SVGA = 18 /* (800X600) */,
  V_XGA = 19 /* (1024X768) */,
  V_UXGA = 20 /* (1600X1200) */,
  V_QXGA = 21 /* (2048X1536) */,
  V_SXGA = 22 /* (1280X1024) */,
  V_QSXGA = 23 /* (2560X2048) */,
  V_HSXGA = 24 /* (5120X4096) */,
  V_WVGA = 25 /* (852X480) */,
  V_WXGA = 26 /* (1366X768) */,
  V_WSXGA = 27 /* (1600X1024) */,
  V_WUXGA = 28 /* (1920X1200) */,
  V_WOXGA = 29 /* (2560X1600) */,
  V_WQSXGA = 30 /* (3200X2048) */,
  V_WQUXGA = 31 /* (3840X2400) */,
  V_WHSXGA = 32 /* (6400X4096) */,
  V_WHUXGA = 33 /* (7680X4800) */,
  V_CGA = 34 /* (320X200) */,
  V_EGA = 35 /* (640X350) */,
  V_HD480 = 36 /* (852X480) */,
  V_HD720 = 37 /* (1280X720) */,
  V_HD720i = 38 /* (1280X720 - interlaced) */,
  V_HD1080 = 39 /* (1920X1080) */,
  V_HD1080i = 40 /* (1920X1080) - interlaced */,
  V_2K = 41 /* (2048X1080) */,
  V_2KFLAT = 42 /* (1998X1080) */,
  V_2KSCOPE = 43 /* (2048X858) */,
  V_4K = 44 /* (4096X2160) */,
  V_4KFLAT = 45 /* (3996X2160) */,
  V_4KSCOPE = 46 /* (4096X1716) */,
  V_NHD = 47 /* (640X360) */,
  V_HQVGA = 48 /* (240X160) */,
  V_WQVGA = 49 /* (400X240) */,
  V_FWQVGA = 50 /* (432X240) */,
  V_HVGA = 51 /* (480X320) */,
  V_QHD = 52 /* (960X540) */,
  V_2KDCI = 53 /* (2048X1080) */,
  V_4KDCI = 54 /* (4096X2160) */,
  V_UHD2160 = 55 /* (3840X2160) */,
  V_UHD4320 = 56 /* (7680X4320) */
}

enum SourceType {
/* @ how is source data provided */
  Stream = 0,
  Push = 1,
  Pull = 2
}

enum Hint {
  /* @ approach */
  Strict,
  Any,
  Closest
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
  11: optional list<SourceCharacteristics> generates,
  12: optional list<ProxyRef> proxies,
  13: bool visible = true
}
