import sys
from pathlib import Path
'''
Add gen-py folder to your PYTHONPATH for below imports to work
    1. Go to properties in your project root directory
    2. Click on PyDev - PYTHONPATH
    3. Add gen-py as a source folder (lab-discovery/target/generated-sources/thrift/gen-py)
    
'''

import configparser

#WHY CANT YOU FIGURE OUT THE FILE PATH! :(
#sys.path.insert(0, '/home/edubnid/Downloads/lab-discovery/target/generated-sources/thrift/gen-py')
import lab_discovery.LabDiscovery as LD
from lab_discovery.ttypes import *
import client_functions

import thrift
from thrift import Thrift
from thrift.transport import TSocket
from thrift.transport import TTransport
from thrift.protocol import TBinaryProtocol

'''

Trivial solution for connecting to server through the command line 

Function expects IP addresses to be valid IP addresses to connect to. If connectively fails it will
be caught later on in the code when executing transport.open()

4 possible command line argument combinations:
  -2 Arguments: "-c", filename (Get the name of config/ini file and read from that
  -2 Arguments:  ServerName, IPAddr (Add a server name and an associated IP address to a file 
                                    and then connect to that IP Address)
  -2 Arguments: "IP", IPAddr (if you directly want to enter IP address and not register it
                             within the file)
  -1 Argument: ServerName (searches for IP address associated with that serverName, will terminate program
                          if serverName doesn't exist within the file)
                          
 Can also modify file directly and then search for IP addrs'''

 

def findServerIP(config):
    ret = None
    if(len(sys.argv) == 1):
        return ret
    
    if('discovery' in config):
    	return config['discovery']['host']
    	
    map = {}
    
    fle = Path('/tmp/ServerDNS.txt')
    fle.touch(exist_ok=True)
    file = open(fle, "r")
    
    for line in file:
        vals = line.split(":")
        map[vals[0]] = vals[1].rstrip("\n") 
        
    #if you want to just give it an IP and not register a name for it
    if(sys.argv[1] == "IP" and len(sys.argv) == 3):
        return sys.argv[2]
    
    #if only one argument, argument should be server name, and should exist as entry in ServerDNS
    if(len(sys.argv) == 2):
        if sys.argv[1] not in map:
            return None
        else:
            ret = map[sys.argv[1]] #associated IP Address
        
    #if given 2 arguments, register server name and IP (may replace old IP if server name already exists)
    if(len(sys.argv) == 3):
        map[sys.argv[1]] = sys.argv[2]
        ret = sys.argv[2]
    
    file.close()
    
    file = open("/tmp/ServerDNS.txt", "w")
    for key in map:
        string = key + ":" + map[key]
        file.write(string)
        file.write("\n")
    
    file.close()
    return ret
    
def main():
    print('beginning')
    
    config = null;
    #handle -c config file case first
    if (sys.argv[1] == "-c" and len(sys.argv) == 3):
    	config = configparser.ConfigParser()
    	config.read(sys.argv[2])
    
    print("setting up transport..")
    
    
    # Make socket
    
    serverip = findServerIP(config)
    if(serverip == None):
        print('Could not find Server')
        return 
    transport = TSocket.TSocket(serverip, config['discovery']['port'])   
    # Buffering is critical. Raw sockets are very slow
    transport = TTransport.TBufferedTransport(transport)
    
    # Wrap in a protocol
    if (config['discovery']['encode'] == "json"):
      protocol = TJSONProtocol.TJSONProtocol(transport)
    else:
      protocol = TBinaryProtocol.TBinaryProtocol(transport)
      
    # Create a client to use the protocol encoder
    print("creating a client...")
    client = LD.Client(protocol)
    print("client created")
    # Connect!
    try:
        transport.open()
    except thrift.transport.TTransport.TTransportException as e:
        print(e)
        return
    
    
    CF = client_functions.ClientFunctions()
    client.load("/tmp/lab-discovery-dump.json", True)
    
    orgrole = LD.AppOrgRoleContext()
    inNet = LD.DeviceNetwork()
    cxt = client.establishContext(orgrole, "http://localhost/expirynotice")
    
    #dummy values for function testing
    uid = ["1", "2", "3", "4", "5", "6"]
    manufacturers = ["SoftIron", "DR", "dahua", "dahua", "CradlePoint", "CradlePoint"]
    hwID = ["hc-35", "hw2", "hw3", "hw4", "350884580286873 CradlePoint#2 n48", "350884580287533 CradlePoint#1 n41"]
    MAC = ["e0:ff:f7:00:1f:43", "00:00:00:00:00:00", "c0:39:5a:3b:ec:66","c0:39:5a:3b:ec:7c","", ""]   
    #IP should not be included
    IP = ["10.97.119.70", "0.0.0.0", "0.0.0.0", "0.0.0.0", "", ""]
    IMEI = ["", "2", "3", "4", "350884580286873", "350884580287533"]
    serial_number = ["78563412-3412-7856-90AB-CDDEEFAABBCC", "2222", "c0:39:5a:3b:ec:66", "c0:39:5a:3b:ec:7c", "350884580286873", "350884580287533"]
    devmodel = ["Hypercast", "camera", "dh-ipc", "dh-ipc", "cradlepoint", "cradlepoint"]
    
    onvif = {0: {}, 
             1: {OnvifProfiles.S, OnvifProfiles.G}, 
             2: {OnvifProfiles.S},
             3: {OnvifProfiles.S},
             4: {},
             5: {}}
    feature = {0: {FeatureSets.VIDEO, FeatureSets.TRANSCODE}, 
               1: {FeatureSets.AUDIO, FeatureSets.VIDEO, FeatureSets.ANALYTICS}, 
               2: {FeatureSets.AUDIO, FeatureSets.VIDEO},
               3: {FeatureSets.AUDIO, FeatureSets.VIDEO},
               4: {FeatureSets.NETWORKING},
               5: {FeatureSets.NETWORKING}}
    address = {0: {"MAC": [["I1", "e0:ff:f7:00:1f:43", ["10.97.119.70", "", "Mgt"]], ["I2", "e0:ff:f7:00:1f:44",["", "", "Stream#1"]]]},
               1: {"MAC": [["I1", "00:00:00:00:00:00", ["","","Stream"]]]},
               2: {"MAC": [["I1", "c0:39:5a:3b:ec:66", ["","","Stream"]]]},
               3: {"MAC": [["I1", "c0:39:5a:3b:ec:7c", ["","","Stream"]]]},
               4: {"3GPP": [["I1", "350884580286873", ["10.10.200.10", "", "WWan"]]],
                   "MAC": [["I2", "01:00:00:00:00:04", ["","","Lan"]]]},
               5: {"3GPP": [["I1", "350884580287533", ["10.20.200.20", "", "WWan"]]],
                   "MAC": [["I2", "02:00:00:00:00:05", ["","","Lan"]]]}}

    
    #add 3 test devices
    for i in range(6):
        
        attributes = {"uid": uid[i], "SerialNumber": serial_number[i], "Manufacturer" : manufacturers[i], "Model": devmodel[i],
                      "address": address[i], "ONVIF": onvif[i], "Features": feature[i], "HWID": hwID[i]}
        
        CF.addDevice(client, attributes, inNet, cxt)
        
        
    fordev = PhysAddr()
    fordev.if_id = address[2]["MAC"][0][0]
    fordev.mac_identifier = MACDev()
    print("DEBUG>> ", address[2])
    datarr = address[2]
    print("DEBUG>> ", datarr["MAC"])
    fordev.mac_identifier.MAC = address[2]["MAC"][0][1]
    print("DEBUG>> ", address[2]["MAC"][0][1])
    withdev = PhysAddr()
    print("DEBUG>> ", address[4])
    print("DEBUG>>", address[4]["3GPP"])
    withdev.if_id = address[4]["3GPP"][0][0]
    withdev.t3gpp_identifier = T3GPPDev()
    withdev.t3gpp_identifier.IMEI = address[4]["3GPP"][0][1]
    CF.addProxy(client, fordev, withdev, cxt)
    
    fordev = PhysAddr()
    fordev.if_id = address[3]["MAC"][0][0]
    fordev.mac_identifier = MACDev()
    print("DEBUG>> ", address[3])
    datarr = address[3]
    print("DEBUG>> ", datarr["MAC"])
    fordev.mac_identifier.MAC = address[3]["MAC"][0][1]
    print("DEBUG>> ", address[3]["MAC"][0][1])
    withdev = PhysAddr()
    print("DEBUG>> ", address[5])
    print("DEBUG>>", address[5]["3GPP"])
    withdev.if_id = address[5]["3GPP"][0][0]
    withdev.t3gpp_identifier = T3GPPDev()
    withdev.t3gpp_identifier.IMEI = address[5]["3GPP"][0][1]
    CF.addProxy(client, fordev, withdev, cxt)
    
    #onvif profiles and features we are looking for    
    reqOnvif = {}
    reqFeatures = {}
    #find device

    #onvif profiles and features we are looking for    
    reqOnvif = {}
    reqFeatures = {}
    #find device    
    found = CF.findDevices(client, reqOnvif, reqFeatures, False, cxt)  
      
    for nxtDev in found:
        device = DeviceInfo();
        device = nxtDev
        for nextPA in device.phys_identifiers:
            pa = PhysAddr();
            pa = nextPA
            if (((pa.t3gpp_identifier is None) == False) and (pa.t3gpp_identifier.IMEI != "")):
                attributes = {"no-location!": (33.07532,-96.83526), "IMEI": pa.t3gpp_identifier.IMEI,
                              "network": "__default__"}
                CF.createSubscription(client, attributes, Party(), cxt)

    #onvif profiles and features we are looking for    
    reqOnvif = {}
    reqFeatures = {}
    #find device    
    found = CF.findDevices(client, reqOnvif, reqFeatures, False, cxt)
    client.dump(True, "", False)
    
    #update ip address for given MAC/3GPP identifier
    CF.updateIPAddress(client, "0.1.2.3", "00:00:00:00:00:00", "", cxt)
    client.dump(True, "/tmp/lab-discovery-dump.json", True)
    #client.load("/tmp/lab-discovery-dump.json", True)
    # Close!
    
    attributes = {"location": (33.07532,-96.83526), "MAC": "", "IMEI": "350884580286873"}
    CF.enrollDevice(client,attributes,Party(), cxt)
    transport.close()
    
#call main
main()

