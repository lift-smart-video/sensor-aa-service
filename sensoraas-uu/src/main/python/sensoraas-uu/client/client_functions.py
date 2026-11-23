import lab_discovery.LabDiscovery as LD
from lab_discovery.ttypes import *
from thrift import Thrift
# from chardet.langcyrillicmodel import latin5_char_to_order_map

class ClientFunctions:
    '''
    @summary creates a DeviceInfo from the given attributes and calls the client's addDevice() function
              to add the device into the server-side DB
    @param client: the thrift LabDiscovery client 
    @param attributes: all of the necessary DeviceInfo attributes formatted as a dictionary
    @return dev: the device that was added; null if the device already exists
    
    
    '''
    def addDevice(self, client, attributes, inNet, cxt):
        try:       
            device = DeviceInfo(attributes["uid"], attributes["Manufacturer"], attributes["Model"])           
            #MACDev
            device.phys_identifiers = []
            device.ip_addresses = []
            
            addrvals = attributes["address"]
            if("MAC" in addrvals):
                '''
                @mac {"MAC": {["I1", "e0:ff:f7:00:1f:43", ["10.97.119.70", "", "Mgt"]], ["I2", "e0:ff:f7:00:1f:44", ["", "", "Stream#1"]]}}
                '''
                macList = addrvals["MAC"]
                for macPhy in macList:
                    phyAddr = PhysAddr()
                    phyAddr.if_id = macPhy[0]
                    macID = MACDev()
                    macID.MAC = macPhy[1]
                    ip_addr = IPAddress();
                    ip_addr.ipv4 = macPhy[2][0]
                    ip_addr.ipv6 = macPhy[2][1]
                    ip_addr.purpose = macPhy[2][2]
                    ip_addr.if_id = macPhy[0]
                    device.ip_addresses.append(ip_addr)
                    phyAddr.mac_identifier = macID
                    phyAddr.ip_addr = ip_addr
                    device.phys_identifiers.append(phyAddr)

            if("3GPP" in addrvals):
                '''
                @mac {"3GPP": {["I1", "e0:ff:f7:00:1f:43", ["10.97.119.70", "", "Mgt"]], ["I2", "e0:ff:f7:00:1f:44", ["", "", "Stream#1"]]}}
                '''
                t3gList = addrvals["3GPP"]
                for t3gPhy in t3gList:
                    phyAddr = PhysAddr()
                    phyAddr.if_id = t3gPhy[0]
                    t3gID = T3GPPDev()
                    t3gID.IMEI = t3gPhy[1]
                    ip_addr = IPAddress();
                    ip_addr.ipv4 = t3gPhy[2][0]
                    ip_addr.ipv6 = t3gPhy[2][1]
                    ip_addr.purpose = t3gPhy[2][2]
                    ip_addr.if_id = t3gPhy[0]
                    device.ip_addresses.append(ip_addr)
                    phyAddr.t3gpp_identifier = t3gID
                    phyAddr.ip_addr = ip_addr
                    device.phys_identifiers.append(phyAddr)
                                       
            if ("SerialNumber" in attributes):
                device.serial_number = attributes["SerialNumber"]
                
            
            #ONVIF profiles and features
            onvif_profiles = attributes["ONVIF"]
            features = attributes["Features"]
        
            dp = DeviceProfile()
            dp.features = features
            dp.onvif_profiles = onvif_profiles
            device.profile = dp
            #hardware ID
            device.hardware_id = attributes["HWID"]
            #add device
            dev = client.addDevice(device, inNet, cxt)    
            return dev
        #exception thrown when null is returned
        except TApplicationException as e:
            #print(e)
            print("Couldn't register device: (already exists)", end=" ")
            print(device)
    
    '''
    @summary: establish proxy relationship
    '''
    
    def addProxy(self, client, fordev, withdev, cxt):
        print("Adding proxy: ", fordev, " -> ", withdev)
        try:
            client.addProxy(fordev, withdev, cxt)
        except DiscoveryException as ex:
            print("Discovery Exception:" + str(ex)) 
                
    '''
    @summary: queries the server using the findDevices() function for all the devices that satisfy the 
              ONVIF profile and feature requirements
    @param client: the thrift LabDiscovery client 
    @param reqOnvif: the required ONVIF profiles for the device
    @param reqFeatures: the requires features for the device
    @return ret: the list of all the devices that match the requirements; null if something is invalid
    '''
            
    def findDevices(self, client, reqOnvif, reqFeatures, useloc, cxt):
        try:     #device profile we are going to search for
            dp2 = DeviceProfile()
            dp2.features = reqFeatures
            dp2.onvif_profiles = reqOnvif
            
            #find devices in Plano, TX, USA (for testing, 2 devices in plano, one in austin)
            lc = DeviceLocation()
            lc.type = LocType.NONE
            if (useloc == True):
                lc.type = LocType.GEOPOLITICAL
                lc.value = LocationValue()
                lc.value.geopolitical_boundary = LocationGeoPolitical()
                lc.value.geopolitical_boundary.lines = []
            
                lc.value.geopolitical_boundary.lines.append("Plano")
                lc.value.geopolitical_boundary.lines.append("Texas")
                lc.value.geopolitical_boundary.lines.append("USA")


            nc = DeviceNetwork()
                
            #find devices with given feature/onvif parameters
            ret = client.findDevices(dp2, lc, nc, cxt)
            print("list of found devices:")
            for i in ret:
                print(i)     
            return ret
        except TApplicationException as e:
            print(e)
            
    #not sure what physical identifier will be used to enroll device and add it to a location and/or network
    def createSubscription(self, client, attributes, party, cxt):
        '''
        pass in a dictionary: attributes = {"location": (lat,long), "MAC": MACID, "IMSI" IMSIID, "network": networkID}
                
        '''
        #attributes={"location":(33.96, -96.07), "MAC": "00:00:00:00:00:00", "IMEI": "################", "network": "network_id"}
        
        #create and set up DeviceLocation object (lots of instantiations to do since all the internal fields are null at first)   
        '''
        deviceloc = DeviceLocation();
        if "location" in attributes:
        
            lc = deviceLoc
            lc.type = LocType.POLYGON            
            lc.value = LocationValue()
            
            polygon = Polygon()        
            polygon.geo_point = []
            geopoint = GeoPoint()
            geopoint.latitude = attributes["location"][0]           
            geopoint.longtitude = attributes["location"][1] 
            polygon.geo_point.append(geopoint)
            
            lc.value.boundary = polygon
        else:
            deviceloc.type = LocType.NONE
        '''
        
        network = DeviceNetwork()
        if "network" in attributes:
            network.network_id = attributes["network"]
            
        if "IMEI" in attributes:
            devIMEI = attributes["IMEI"]
        devIMSI = ""
        
        try:
            client.createSubscription(devIMEI, devIMSI, party, network, cxt)
        except DiscoveryException as ex:
            print("Discovery Exception:" + str(ex))
            
    '''
    @summary: updates the IP address of the device specified by MAC and/or 3GPP identifier
    @param client: the thrift LabDiscovery client 
    @param IP: IP address to update to
    @param MAC: the device's MAC address
    @param MAC: the device's 3GPP identifier 
    '''
        
    def updateIPAddress(self, client, IP, MAC, T3GPP, cxt): 
        try: #update IP address
            ip_add = IPAddress()
            ip_add.ipv4 = IP
            #physical identifier of device we want to update
            phys2 = PhysAddr()
            mac = MACDev()
            mac.MAC = MAC #mac identifier is what we will use to find device
            phys2.mac_identifier = mac
            #update ip address for device with given physical identifier
            client.updateDeviceIPAddress(phys2,ip_add, cxt)
            print("devices updated")
            #dump to check for change
            
            #exception when device does not exist
        except DiscoveryException as d:
            print(d) 
       
    #not sure what physical identifier will be used to enroll device and add it to a location and/or network
    def enrollDevice(self, client, attributes, party, cxt):
        '''
        pass in a dictionary: attributes = {"location": (lat,long), "MAC": MACID, "IMSI" IMSIID, "network": networkID}
                
        '''
        #attributes={"location":(33.96, -96.07), "MAC": "00:00:00:00:00:00", "IMEI": "################", "network": "network_id"}
        
        #create and set up DeviceLocation object (lots of instantiations to do since all the internal fields are null at first)   
        deviceloc = DeviceLocation();
        if "location" in attributes:
        
            lc = DeviceLocation()
            lc.type = LocType.POLYGON            
            lc.value = LocationValue()
            
            polygon = Polygon()        
            polygon.geo_point = []
            geopoint = GeoPoint()
            geopoint.latitude = attributes["location"][0]           
            geopoint.longtitude = attributes["location"][1] 
            polygon.geo_point.append(geopoint)
            
            lc.value.boundary = polygon
                       
            # area = Area()
            # areaval = AreaValue()
            # areaval.boundary = polygon
            
            # area.value = areaval   
            # area.type = lc.type
            
            # lc.value.area = area

            
        else:
            deviceloc.type = LocType.NONE
        
        
        network = DeviceNetwork()
        if "network" in attributes:
            network.network_id = networkID
               
        phys = PhysAddr();
        phys.mac_identifier = MACDev()
        phys.t3gpp_identifier = T3GPPDev()
        
        if "MAC" in attributes:
            phys.mac_identifier.MAC = attributes["MAC"]
            
        if "IMEI" in attributes:
            phys.t3gpp_identifier.IMEI = attributes["IMEI"]
        
        
        device = DeviceInfo()
        physaddrlist = []
        physaddrlist.append(phys)
        device.phys_identifiers = physaddrlist
        
        client.enrollDevice(device, party, network, lc, cxt)
        
        
        
        
        
        
        
