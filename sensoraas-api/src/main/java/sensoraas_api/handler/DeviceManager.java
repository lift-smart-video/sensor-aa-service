// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

/*
 @purpose Thrift Device Discovery Server Prototype
 
*/

package sensoraas_api.handler;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import org.apache.commons.lang3.RandomStringUtils;
import org.apache.thrift.TException;
import sensoraas_api.api.*;
import sensoraas_api.core.client.ExternalCallClientInterface;
import sensoraas_api.db.DeviceCredentialsPool;
import sensoraas_api.db.DeviceGeoLocationDetails;
import sensoraas_api.db.DevicePool;
import sensoraas_api.dtos.BaseSubDetails;
import sensoraas_api.onvif.client.JakDeviceOnvifDetails;

import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.lang.reflect.Type;
import java.net.URL;
import java.util.*;
import java.util.Map.Entry;

public class DeviceManager {
    ObjectLocators Locator = null;
    DeviceNetwork DefaultNetwork = null;
    boolean CreateNewDevFromIP = false;
    boolean CheckVisibility = true;
    Set<String> callbackTokens = new HashSet<>();
    Set<String> pathTokens = new HashSet<>();
    //    Device3GPPSubscriptionDetails coreInfo = null;
    DeviceCapabilities devCaps = null;
    ExternalCallClientInterface externalCallClientInterface = null;

    public DeviceManager(ObjectLocators ol, SensoraaSHandler sh) throws Exception {
        Locator = ol;
        DefaultNetwork = new DeviceNetwork(ol.conf.getItem("global", "default-network"), false, ol.UIDGen.getNextUID(DeviceNetwork.class));
        DeviceNetwork dn = new DeviceNetwork(DefaultNetwork);
        devCaps = new DeviceCapabilities(ol.conf);
        String udb = Locator.conf.getItem("global", "locator");
        if (udb != null && udb.equals("db")) {
            Locator.Pool = new DevicePool(Locator);
            Locator.Dev = new DeviceLocator(Locator);
            Locator.Net = new NetworkLocator(Locator);
            Locator.DevCred = new DeviceCredentialsPool(Locator);
        } else {
            Locator.Pool = new DevicePool(Locator);
            Locator.Dev = new DeviceLocator(Locator);
            Locator.Net = new NetworkLocator(Locator);
            Locator.Net.put(new NetworkDevices(dn, Locator), null);
            Locator.DevCred = new DeviceCredentialsPool(Locator);
        }
        Locator.Geo = new DeviceGeoLocationDetails(Locator.conf, Locator.Pool);
    }

    public boolean allow(Object[] extCxt, Privileges to) throws SensoraaSException {
        boolean res = Locator.AuthMgr.allow(extCxt, to);
        return res;
    }

    public void addNetwork(DeviceNetwork net, Object[] extCxt) throws SensoraaSException {
        // NetworkDevices fnd = null;

        if (net.isSetNetwork_id()) {
            if (Locator.useDB) {
                Locator.Pool.insertDeviceNetwork(net, extCxt);
            } else {
                throw new SensoraaSException(SensoraaSErrorNos.API_VERSION_2_DB_ONLY,
                        new String("Sensor-aaS V2 DB Only, check config file.'"), SensoraaSErrorLevels.ERR);
            }
        }

    }

    void addToLocator(DeviceInfo dev, NetworkDevices netDev) {
        if (dev.isSetPhys_identifiers()) {
            for (PhysAddr pa : dev.phys_identifiers) {
                if (pa.isSetT3gpp_identifier())
                    Locator.Dev.DevByIMEI.put(pa.t3gpp_identifier.IMEI, netDev);

                if (pa.isSetMac_identifier())
                    Locator.Dev.DevByMAC.put(pa.mac_identifier.MAC, netDev);
            }
        }
        Locator.Dev.DevByUID.put(dev.uid, netDev);
    }

    public String addDevice(DeviceInfo details, DeviceNetwork toNet, Object[] extCxt) throws SensoraaSException {
        String res = "";
        NetworkDevices InTab = null;
        DeviceInfo newd = null;

        if (toNet.isSetNetwork_id()) {
            InTab = Locator.Net.get(toNet, extCxt);
        } else {
            InTab = Locator.Net.get(DefaultNetwork, null);
        }

        if (InTab == null) {
            throw new SensoraaSException(SensoraaSErrorNos.NETWORK_NOT_FOUND,
                    new String("Network Not Found: '" + toNet.toString() + "'"), SensoraaSErrorLevels.INFO);
        }

        if (Locator.useDB) {
            newd = Locator.Pool.insertDeviceInNetwork(details, InTab.Net, extCxt);
            if (newd != null) {
                res = newd.uid;
            } else {
                System.out.printf("%nDBG>> %s AddDevice - Add Device in Network is failing for device details: %s%n", this.getClass().getSimpleName(), details);
            }
        } else {
            throw new SensoraaSException(SensoraaSErrorNos.API_VERSION_2_DB_ONLY,
                    new String("Sensor-aaS V2 DB Only, check config file.'"), SensoraaSErrorLevels.ERR);
        }

        for (PhysAddr physAddr : details.getPhys_identifiers()) {
            System.out.printf("%nDBG>> %s AddDevice - Add Device in Network Iterating PhysAddress: %s%n", this.getClass().getSimpleName(), physAddr);

            DeviceProxy deviceProxy = Locator.Dev.findDevice(physAddr, "pa,px,ip", null, extCxt);
            System.out.printf("%nDBG>> %s AddDevice - Add Device in Network Iterating PhysAddress - DeviceProxy: %s%n", this.getClass().getSimpleName(), deviceProxy);
            String iFKey = DeviceProxy.phyKey(physAddr);
            System.out.printf("%nDBG>> %s AddDevice - Add Device in Network Iterating PhysAddress - PhysKey: %s%n", this.getClass().getSimpleName(), iFKey);
            IPAddress srcIPAddress = deviceProxy.ipAddrs.get(iFKey);
            System.out.printf("%nDBG>> %s AddDevice - Add Device in Network Iterating PhysAddress - IPAddress: %s%n", this.getClass().getSimpleName(), srcIPAddress);
            if (physAddr.getT3gpp_identifier() != null) {
                IPAddress ipAddress = pullDeviceDetailsBySubscriberInfo(InTab, physAddr, srcIPAddress, "auto-set", deviceProxy);
                updateDeviceIPAddress(physAddr, ipAddress, extCxt);
            }
        }


        return res;
    }

    public void updateVisibility(String devID, DeviceNetwork net, List<String> rights, Object[] extCxt)
            throws SensoraaSException, TException {
        if (net != null) {
            if (devID == null || devID.isBlank()) {
                /* Network Vis Change */

                NetworkDevices fnd = Locator.Net.get(net, extCxt);
                if (fnd != null) {
                    fnd.Net.visible = net.visible;
                }
            } else {
                /* Device Vis Change */
                DeviceSubscribers ds = Locator.Dev.findDeviceSubscribers(devID, extCxt);
                if (ds != null) {
                    ds.dev.devInf.visible = net.visible;
                }
            }
        }
    }

    public void updateDevicePhysicalAddress(DeviceProxy dev, PhysAddr pif) throws SensoraaSException {
        boolean[] res = null;

        if (Locator.useDB) {
            if (dev != null) {
                int updated = Locator.Pool.updateDevicePhysicalAddress(dev.devInf, pif);
                if (updated == 1) {
                    res = new boolean[2];
                    res[0] = true;
                    res[1] = false;
                }
            }
        } else {
            throw new SensoraaSException(SensoraaSErrorNos.API_VERSION_2_DB_ONLY,
                    new String("Sensor-aaS V2 DB Only, check config file.'"), SensoraaSErrorLevels.ERR);

        }

        if (res == null || res[0] == false) {
            throw new SensoraaSException(SensoraaSErrorNos.NO_DEVICE_WITH_PHY_ADDR_FOUND,
                    "No device found, for physical address: '" +
                            pif.toString() + "'.", SensoraaSErrorLevels.WARNING);
        }
    }

    public DeviceInfo findDeviceByPhysAddr(PhysAddr phys_details, Object[] extCxt) throws SensoraaSException {
        return Locator.Pool.findDeviceByPhy(phys_details, "pa,px,ip", null,extCxt);
    }

    public void updateDeviceIPAddress(PhysAddr phys_details, IPAddress addr,
                                      Object[] extCxt) throws SensoraaSException {
        boolean res[] = null;

        if (Locator.useDB) {
            DeviceProxy dev = Locator.Dev.findDevice(phys_details, "pa,px,ip", null, extCxt);
            if (dev != null) {
                PhysAddr pif = dev.setIPAddress(phys_details.t3gpp_identifier, phys_details.mac_identifier, addr, null);
                if (pif != null) {
                    int updated = Locator.Pool.updateDeviceIPAddress(dev.devInf, pif, addr);
                    if (updated == 1) {
                        res = new boolean[2];
                        res[0] = true;
                        res[1] = false;
                    }
                }
            }
        } else {
            throw new SensoraaSException(SensoraaSErrorNos.API_VERSION_2_DB_ONLY,
                    new String("Sensor-aaS V2 DB Only, check config file.'"), SensoraaSErrorLevels.ERR);
        }

        if (res == null || res[0] == false) {
            throw new SensoraaSException(SensoraaSErrorNos.NO_DEVICE_WITH_PHY_ADDR_FOUND,
                    new String("No device found, for physical address: '" +
                            phys_details.toString() + "'."), SensoraaSErrorLevels.WARNING);
        }
    }

    public List<DeviceInfo> findDevices(DeviceProfile devtype, DeviceLocation in_location,
                                        DeviceNetwork in_network, Object[] extCxt) throws SensoraaSException {
        //
        // 1. Get Subset Dev by Network & Loc with Agreement
        // 2. Check these by profile
        //

        List<DeviceInfo> res = null;

        if (Locator.useDB) {
            res = Locator.Pool.findDevices(devtype, in_location, in_network, extCxt);
        } else {
            throw new SensoraaSException(SensoraaSErrorNos.API_VERSION_2_DB_ONLY,
                    new String("Sensor-aaS V2 DB Only, check config file.'"), SensoraaSErrorLevels.ERR);
        }
        updateNetworkMonitor(in_network, res, extCxt);

        return Objects.isNull(res) ? new ArrayList<>() : res;
    }

    /* V2 Obselete
    private boolean hasFeaturesAndOnvifProfile(DeviceInfo dev, Set<FeatureSets> wantFeatures, Set<OnvifProfiles> wantOnvif) {
        boolean res = true;
        boolean checkOnv = false,
                checkFeature = false;

        checkFeature = wantFeatures != null && wantFeatures.size() > 0;
        checkOnv = wantOnvif != null && wantOnvif.size() > 0;

        if (checkFeature && checkOnv) {
            res = (wantFeatures.size() <= dev.profile.features.size()) &&
                    (dev.profile.isSetOnvif_profiles() &&
                            (wantOnvif.size() <= dev.profile.onvif_profiles.size()));
            for (FeatureSets fs : wantFeatures) {
                if (!dev.profile.features.contains(fs)) {
                    res = false;
                    break;
                }
            }
            if (res) {
                for (OnvifProfiles op : wantOnvif) {
                    if (!dev.profile.onvif_profiles.contains(op)) {
                        res = false;
                        break;
                    }
                }
            }
        } else if (checkFeature) {
            res = (wantFeatures.size() <= dev.profile.features.size());
            if (res) {
                for (FeatureSets fs : wantFeatures) {
                    if (!dev.profile.features.contains(fs)) {
                        res = false;
                        break;
                    }
                }
            }
        } else if (checkOnv) {
            res = (dev.profile.isSetOnvif_profiles() &&
                    (wantOnvif.size() <= dev.profile.onvif_profiles.size()));
            if (res) {
                for (OnvifProfiles op : wantOnvif) {
                    if (!dev.profile.onvif_profiles.contains(op)) {
                        res = false;
                        break;
                    }
                }
            }
        }
        return res;
    } */

    public String registerToDevice(String uid, String notify_uri, Object[] extCxt)
            throws SensoraaSException {
        String res = null;

        res = RandomStringUtils.random(28, true, true);

        callbackTokens.add(res);
        return res;
    }

    public void unregisterFromDevice(String uid, String notify_uri, String authToken,
                                     Object[] extCxt) throws SensoraaSException {

        if (callbackTokens.contains(authToken)) {
            callbackTokens.remove(authToken);
        } else {
            throw new SensoraaSException(SensoraaSErrorNos.INVALID_AUTH_TOKEN, "Invalid authourisation token.",
                    SensoraaSErrorLevels.ERR);
        }
    }

    public List<IPAddress> getIPAddresses(String uid, Object[] extCxt) throws SensoraaSException {
        List<IPAddress> ips = new ArrayList<>();
        boolean throwEx = true;

        DeviceSubscribers ds = Locator.Dev.findDeviceSubscribers(uid, extCxt);
        if (ds != null) {
            ds.dev.NewIPAddrList();
            for (IPAddress ipa : ds.dev.devInf.ip_addresses) {
                ips.add(ipa);
            }
            throwEx = false;
        }

        if (throwEx) {
            throw new SensoraaSException(SensoraaSErrorNos.DEV_NOT_LOCATED_OR_NOT_AUTHORISED,
                    "Unable to locate device: '" + uid + "' - Likely stale or unauthorised uid.",
                    SensoraaSErrorLevels.ERR);
        }
        return ips;
    }

    public List<String> requestDevicePassThrough(String uid, String getthis,
                                                 PassThroughArgs passargs, String notify_uri, Object[] extCxt) throws SensoraaSException, TException {
        List<String> res = new LinkedList<>();
        boolean throwEx = false;

        DeviceSubscribers ds = Locator.Dev.findDeviceSubscribers(uid, extCxt);
        if (ds != null) {
            DeviceProxy dp = ds.dev;
            String purpose = Locator.conf.getItem(dp.devInf.name, "purpose");
            if (purpose == null) {
                purpose = Locator.conf.getItem(dp.devInf.model, "purpose");
            }

            NetworkDevices toNet = Locator.Dev.findNetwork(uid, extCxt);
            String[] ipv4n6 = getDeviceAccessAddresses(uid, purpose, dp, toNet, extCxt);

            if (ipv4n6 != null) {
                if (dp.onvifDev == null) {
                    dp.onvifDev = new JakDeviceOnvifDetails(Locator.conf, NetworkDevices.genKey(DefaultNetwork));
                }
                String got = dp.onvifDev.getOnvifDeviceService(dp, ipv4n6[0], getthis, passargs.passargs);
                if (got != null) {
                    res.add(got);
                }
            }
        } else {
            throwEx = true;
        }

        if (throwEx) {
            throw new SensoraaSException(SensoraaSErrorNos.DEV_NOT_LOCATED_OR_NOT_AUTHORISED,
                    "Unable to locate device: '" + uid + "' - Likely stale or unauthorised uid.",
                    SensoraaSErrorLevels.ERR);
        }

        return res;
    }

    Object[] traverseProxyChain(DeviceProxy dev, PhysAddr pif, Object[] extCxt) throws SensoraaSException {
        Object[] res = null;
        String startUID = dev.devInf.uid;
        ProxyRef pref = dev.isProxied(pif);

        if (dev.devInf.isSetProxies() && pref != null) {
            res = new Object[3];
            res[0] = res[1] = dev;
            do {
                pref = ((DeviceProxy) res[0]).isProxied(pif);

                DeviceSubscribers ds = Locator.Dev.findDeviceSubscribers(pref.uid, extCxt);
                if (ds != null) {
                    res[0] = res[1];
                    res[1] = ds.dev;
//                    res[2] = ds.dev.interfacesById.get(DeviceProxy.phyKey(pref.if_id, pref.if_vid));
                    //TODO: MANOj -> reading dev object as the proxy doesn't have any proxy associated
                    res[2] = dev.ifProxies.get(DeviceProxy.phyKey(pref.for_id, pref.if_vid));
                } else {
                    res = null;
                    break;
                }
            } while (((DeviceProxy) res[1]).devInf.isSetProxies() && (((DeviceProxy) res[1]).devInf.uid.equals(startUID) != true));
        }

        if (res == null || startUID.equals(((DeviceProxy) res[1]).devInf.uid)) {
            throw new SensoraaSException(SensoraaSErrorNos.PROXY_CHAIN_TRAVERSAL_FAILED,
                    "Proxy chain traversal failed device(" + dev.devInf.uid + "): '" + dev.devInf.manufacturer +
                            "' to: Proxy('" + pref.uid + "','" + DeviceProxy.phyKey(pref.if_id, pref.if_vid) + "'), data error.",
                    SensoraaSErrorLevels.ERR);
        }

        return res;
    }

    void updateNetworkMonitor(DeviceNetwork in_network, List<DeviceInfo> devs, Object[] extCxt) throws SensoraaSException {
        DeviceNetwork dn = in_network;
        if (dn.network_id == null || dn.network_id.length() == 0) {
            dn = DefaultNetwork;
        }
        String netKey = NetworkDevices.genKey(dn);
        String monitor = Locator.conf.getItem("monitor", netKey);
        String re_register = Locator.conf.getItem(monitor, "re-register");
        if (monitor != null && !Objects.isNull(devs)) {

            for (DeviceInfo dv : devs) {
                if (dv.isSetPhys_identifiers()) {

                    for (PhysAddr pa : dv.phys_identifiers) {
                        if (pa.t3gpp_identifier != null && (pa.t3gpp_identifier.IMSI != null && pa.t3gpp_identifier.IMSI.length() > 0)) {

                            DeviceSubscribers ds = Locator.Dev.findDeviceSubscribers(dv.uid, extCxt);

                            String res = ds.dev.monitorIdByIfId.get(pa.if_id);

                            if (res == null || re_register.equals("always")) {
                                externalCallClientInterface = new ExternalCallClientInterface(Locator.conf, netKey);
                                res = externalCallClientInterface.notifyNetworkMonitor(monitor, dv, pa);
                                if (res != null && (!res.isBlank())) {
                                    ds.dev.monitorIdByIfId.put(pa.if_id, res);
                                }
                            }
                        }
                    }
                }
            }
        }
    }


    /**
     * Pull 3GPP Device Details by calling EP5G or CCES APIs via Subscriber-Id
     *
     * @param net
     * @param phyIf
     * @param ipIf
     * @param purpose
     * @param dp
     * @return
     * @throws SensoraaSException
     */
    IPAddress pullDeviceDetailsBySubscriberInfo(NetworkDevices net, PhysAddr phyIf, IPAddress ipIf, String purpose, DeviceProxy dp) throws SensoraaSException {

        IPAddress res = ipIf;
        String subscriber = Locator.conf.getItem("subscriber", NetworkDevices.genKey(net.Net));
        String mode = Locator.conf.getItem(subscriber, "pull-imsi");
        String ip_overwrite = Locator.conf.getItem(subscriber, "ip-overwrite");
        if (subscriber != null && mode.equals("pull")) {
            if (phyIf.isSetT3gpp_identifier()) {
                externalCallClientInterface = new ExternalCallClientInterface(Locator.conf, NetworkDevices.genKey(net.Net));
                BaseSubDetails subd = null;
                if (phyIf.getT3gpp_identifier().getIMEI() != null) {
                    subd = externalCallClientInterface.getDevSubDetailsBySubscriberId(subscriber, phyIf.getT3gpp_identifier().getIMEI());
                }
                if (subd != null) {
                    IPAddress newIP = new IPAddress();
                    newIP.ipv4 = subd.ipv4A;
                    newIP.ipv6 = subd.ipv4A;
                    newIP.purpose = purpose;
                    newIP.if_id = ipIf.if_id;
                    if ((newIP.ipv4 != null && (!newIP.ipv4.isBlank())) || ip_overwrite.equals("always")) {
                        if (subd.imsi != null && subd.imei.length() > 0) {
                            phyIf.getT3gpp_identifier().setIMSI(subd.imsi);
                            phyIf.getT3gpp_identifier().setMSISDN(subd.msisdn);
                            dp.IMSI2IMEI.put(subd.imsi, subd.imei);
                            updateDevicePhysicalAddress(dp, phyIf);
                            ;
                        }
                        dp.setIPAddress(phyIf.t3gpp_identifier, null, newIP, net.DevTab);
                        res = newIP;
                    }
                } else {
                    throw new SensoraaSException(SensoraaSErrorNos.NO_3GPP_SUBCRIPTION_FOUND,
                            new String("No 3GPP Subscription Found on Network: '" + net.Net.toString() +
                                    "' IMEI: '" + phyIf.t3gpp_identifier.IMEI + "'."),
                            SensoraaSErrorLevels.ERR);
                }
            }
        }
        return res;
    }

    /**
     * Pull 3GPP IPs by calling EP5G or CCES APIs via Monitor-Id
     *
     * @param net
     * @param phyif
     * @param ipif
     * @param purpose
     * @param dp
     * @return
     * @throws SensoraaSException
     */
    IPAddress checkPull3GPPIP(DeviceInfo details, NetworkDevices net, PhysAddr phyif, IPAddress ipif, String purpose, DeviceProxy dp) throws SensoraaSException {

        IPAddress res = ipif;
        String monitor = Locator.conf.getItem("monitor", NetworkDevices.genKey(net.Net));
        String mode = Locator.conf.getItem(monitor, "pull-ip");
        String nullmode = Locator.conf.getItem(monitor, "null-id");
        String ip_overwrite = Locator.conf.getItem(monitor, "ip-overwrite");
        if (monitor != null && mode.equals("pull")) {
            if (phyif.isSetT3gpp_identifier()) {
                String coreid = dp.monitorIdByIfId.get(phyif.if_id);
                if ((coreid == null || coreid.isBlank()) && nullmode.equals("pull")) {
                    externalCallClientInterface = new ExternalCallClientInterface(Locator.conf, NetworkDevices.genKey(net.Net));
                    coreid = externalCallClientInterface.notifyNetworkMonitor(monitor, dp.devInf, phyif);
                    if (coreid != null) {
                        dp.monitorIdByIfId.put(phyif.if_id, coreid);
                    }
                }
                externalCallClientInterface = new ExternalCallClientInterface(Locator.conf, NetworkDevices.genKey(net.Net));
                BaseSubDetails subd = null;
                if (phyif.getT3gpp_identifier() != null && phyif.getT3gpp_identifier().getIMSI() != null) {
                    subd = externalCallClientInterface.getDevSubDetailsByMonitorId(monitor, phyif.getT3gpp_identifier().getIMSI());
                }

                if (subd != null) {
                    IPAddress newIP = new IPAddress();
                    newIP.ipv4 = subd.ipv4A;
                    newIP.ipv6 = subd.ipv4A;
                    newIP.purpose = purpose;
                    newIP.if_id = ipif.if_id;
                    if ((newIP.ipv4 != null && (!newIP.ipv4.isBlank())) || ip_overwrite.equals("always")) {
                        dp.setIPAddress(phyif.t3gpp_identifier, null, newIP, net.DevTab);
                        res = newIP;
                    }
                } else {
                    throw new SensoraaSException(SensoraaSErrorNos.NO_3GPP_SUBCRIPTION_FOUND,
                            new String("No 3GPP Subscription Found on Network: '" + net.Net.toString() +
                                    "' IMSI: '" + phyif.t3gpp_identifier.IMSI + "'."),
                            SensoraaSErrorLevels.ERR);
                }
            }
        }
        return res;
    }


    public String[] getDeviceAccessAddresses(String uid, String purpose, DeviceProxy dp, NetworkDevices toNet, Object[] extCxt)
            throws SensoraaSException {
        String res[] = null;
        String loPurpose = purpose.toLowerCase();

        if (dp != null) {
            IPAddress ipif = dp.ipPurpose.get(purpose);
            if (ipif != null) {
                String ifkey = DeviceProxy.phyKey(ipif.if_id, ipif.if_vid);

                PhysAddr phyif = dp.interfacesById.get(ifkey);
                if (phyif != null) {
                    ipif = checkPull3GPPIP(dp.devInf, toNet, phyif, ipif, loPurpose, dp);

                    /* Get the right uri for this device and purpose */
                    // String token = null;
                    String ipv4 = ipif.ipv4;

                    if (dp.devInf.isSetProxies() && dp.isProxied(phyif) != null) {
                        /* DeviceProxy */
                        Object[] pdp = traverseProxyChain(dp, phyif, extCxt);
                        if (pdp != null) {
                            ProxyRef pref = (ProxyRef) pdp[2];
                            String phyKey = DeviceProxy.phyKey(pref.if_id, pref.if_vid);
                            PhysAddr ppa = ((DeviceProxy) pdp[1]).interfacesById.get(phyKey);
                            IPAddress pipa = ((DeviceProxy) pdp[1]).ipAddrs.get(phyKey);
                            if (ppa != null && pipa != null) {
                                if (Locator.Dev.DevByUID != null) {
                                    NetworkDevices pdNet = Locator.Dev.DevByUID.get(((DeviceProxy) pdp[1]).devInf.uid);
                                    ipif = checkPull3GPPIP(dp.devInf, pdNet, ppa, pipa, pipa.purpose.toLowerCase(), (DeviceProxy) pdp[1]);
                                } else {
                                    ipif.ipv4 = pipa.ipv4;
                                    ipif.ipv6 = pipa.ipv6;
                                }
                            }
                            ipv4 = ipif.ipv4;
                        }
                    }
                    if (ipv4 == null || ipv4.isBlank()) {
                        throw new SensoraaSException(SensoraaSErrorNos.INTERFACE_HAS_NO_IP,
                                "Device(" + uid + "): '" + dp.devInf.manufacturer + "' interface has no ip - '" + ipif.if_id + "'.",
                                SensoraaSErrorLevels.ERR);

                    } else {
                        res = new String[2];
                        res[0] = ipv4;
                    }
                } else {
                    throw new SensoraaSException(SensoraaSErrorNos.INTERFACE_ID_NOT_FOUND,
                            "Device(" + uid + "): '" + dp.devInf.manufacturer + "' Interface ID: '" +
                                    ipif.if_id + "' not found, data error.",
                            SensoraaSErrorLevels.ERR);
                }
            } else {
                throw new SensoraaSException(SensoraaSErrorNos.NO_INTERFACE_FOR_PURPOSE,
                        "Device(" + uid + "): '" + dp.devInf.manufacturer + "' has no interface - '" + purpose + "'.",
                        SensoraaSErrorLevels.ERR);
            }
        }

        return res;
    }

  public List<ConnectPath> establishExternalPath(String uid, String purpose, PathType type, AccessType access,
                                                   SourceCharacteristics want, Object[] extCxt)
            throws SensoraaSException {
    List<ConnectPath> paths = new LinkedList<>();
    boolean throwEx = false;
    List<Object> extra = new ArrayList<>();
    
    DeviceProxy dp = Locator.Dev.findDevice(uid, "ip,pa,px,sx", extra, extCxt);
    if (dp != null) {
        //TODO: -> COMMENTED OUT THE NETWORK_READ PERMISSION CHECK IN FIND NETWORK - ENABLE IT AND TEST
      NetworkDevices toNet = Locator.Dev.findNetwork(uid, extCxt);
      String[] ip4n6 = getDeviceAccessAddresses(uid, purpose, dp, toNet, extCxt);

      if (ip4n6 != null) {

        String ipv4 = ip4n6[0];
        // String[] uri = devCaps.getURI(dp.devInf, ipv4, purpose);
        
        int i = 0;
        for (SourceCharacteristics dsc: dp.devInf.generates) {
          if (dsc.type == want.type && dsc.codec.equals(want.codec) &&
        	  dsc.format == want.format && dsc.protocol.equals(want.protocol)) {
            Object[] ex = (Object[])extra.get(i);
            URL strmurl = null;
            try {
                String url = "";
                if(ex[0].toString().contains("rtsp")){
                    url = ex[0].toString().replace("rtsp", "http");
                }else if(ex[0].toString().contains("rtsps")){
                    url = ex[0].toString().replace("rtsps", "https");
                }
              strmurl = new URL(url);
              
              StringBuilder authurl = new StringBuilder(strmurl.getProtocol() + "://");
              authurl.append((String)ex[1] + "@" + ipv4);
              String port = Integer.toString(strmurl.getPort());
              if (!port.equals("-1")) {
                authurl.append(":" + port);
              }
              authurl.append(strmurl.getPath()+"?"+strmurl.getQuery());

                if(authurl.toString().contains("http")){
                    url = authurl.toString().replace("http", "rtsp");
                }else if(ex[0].toString().contains("https")){
                    url = authurl.toString().replace("https", "rtsps");
                }

              String token = RandomStringUtils.random(28, true, true);
              pathTokens.add(token);

              ConnectPath pathRes = new ConnectPath();
              pathRes.provided = dsc;
              pathRes.source_uid = uid;
              pathRes.uri = url;
              pathRes.type = type;
              pathRes.authToken = token;
              paths.add(pathRes);
            } catch (Exception eex) {
              eex.printStackTrace();
            }
          }
          i++;
        }

        /* if (uri != null) {

          for (String u : uri) {
            String token = RandomStringUtils.random(28, true, true);
            pathTokens.add(token);

            ConnectPath pathRes = new ConnectPath();
            pathRes.source_uid = uid;
            pathRes.uri = u;
            pathRes.type = type;
            pathRes.authToken = token;
            paths.add(pathRes);
          } */
      }
    } else {
      throwEx = true;
    }

    if (throwEx) {
      throw new SensoraaSException(SensoraaSErrorNos.DEV_NOT_LOCATED_OR_NOT_AUTHORISED,
                    "Unable to locate device: '" + uid + "' - Likely stale or unauthorised uid.",
                    SensoraaSErrorLevels.ERR);
    }

    return paths;
  }

    public void addProxy(PhysAddr phys_dev, PhysAddr phys_proxy, Object[] extCxt)
            throws SensoraaSException, TException {
        boolean throwEx = false;
        boolean notifySubs = false;
        String exString = null;

        DeviceProxy srcdev = Locator.Dev.findDevice(phys_dev, "pa,px,ip", null, extCxt);
        DeviceProxy pxdev = Locator.Dev.findDevice(phys_proxy, "pa,ip", null, extCxt);

        if (srcdev != null && pxdev != null) {
            NetworkDevices srcnet = Locator.Dev.findNetwork(srcdev.devInf.uid, extCxt);
            NetworkDevices pxnet = Locator.Dev.findNetwork(pxdev.devInf.uid, extCxt);

            if (srcnet.Net.netid.equals(pxnet.Net.netid)) {

                if (srcdev.devInf.isSetProxies()) {
                    notifySubs = true;
                }

                PhysAddr pxif = pxdev.findInterface(phys_proxy);

                ProxyRef pxid = new ProxyRef();
                pxid.has_proxy = true;
                pxid.uid = pxdev.devInf.uid;
                pxid.if_id = pxif.if_id;
                pxid.if_vid = pxif.if_vid;
                pxid.for_id = phys_dev.if_id;
                pxid.for_vid = phys_dev.if_vid;
                String haveKey = DeviceProxy.phyKey(phys_dev);
                if (srcdev.devInf.isSetProxies()) {
                    int i = 0;
                    for (; i < srcdev.devInf.proxies.size(); i++) {
                        ProxyRef pr = srcdev.devInf.proxies.get(i);
                        String on = DeviceProxy.phyKey(pr.for_id, pr.for_vid);
                        if (on.equals(haveKey)) {
                            srcdev.devInf.proxies.remove(i);
                            srcdev.devInf.proxies.add(pxid);
                            Locator.Dev.removeDeviceProxy(srcdev.devInf, pr);
                            Locator.Dev.addDeviceProxy(srcdev.devInf, pxid);

                            break;
                        }
                        if (i == srcdev.devInf.proxies.size()) {
                            srcdev.devInf.proxies.add(pxid);
                            Locator.Dev.addDeviceProxy(srcdev.devInf, pxid);
                        }
                    }
                } else {
                    srcdev.devInf.proxies = new ArrayList<>();
                    srcdev.devInf.proxies.add(pxid);
                    Locator.Dev.addDeviceProxy(srcdev.devInf, pxid);
                }

                if (notifySubs) {
                    DeviceSubscribers devsub = Locator.Dev.findDeviceSubscribers(srcdev.devInf.uid, extCxt);
                    devsub.Notify(null, "proxychange");
                }
            } else {
                throwEx = true;
                exString = new String("No proxy device found, for physical address: '" +
                        phys_proxy.toString() + "'.");
            }
        } else {
            throwEx = true;
            exString = new String("No device found, for physical address: '" +
                    phys_dev.toString() + "'.");
        }

        if (throwEx) {
            throw new SensoraaSException(SensoraaSErrorNos.NO_DEVICE_WITH_PHY_ADDR_FOUND,
                    exString, SensoraaSErrorLevels.WARNING);
        }
    }

    public void removeProxy(PhysAddr phys_dev, Object[] extCxt)
            throws SensoraaSException, TException {
    }

    public void closePaths(List<ConnectPath> paths, Object[] extCxt)
            throws SensoraaSException {

        if (paths != null) {
            for (ConnectPath path : paths) {
                if (pathTokens.contains(path.authToken)) {
                    pathTokens.remove(path.authToken);
                } else {
                    throw new SensoraaSException(SensoraaSErrorNos.INVALID_AUTH_TOKEN, "Invalid authourisation token.",
                            SensoraaSErrorLevels.ERR);
                }
            }
        }
    }

    List<DeviceInfo> getDevicesBy(DeviceLocation in_location, DeviceNetwork in_network) throws SensoraaSException {
        List<DeviceInfo> res = null;

        // find network ...
        NetworkDevices fnd = null;
        if (in_network.isSetNetwork_id()) {
            fnd = Locator.Net.get(in_network, null);
            if (fnd == null)
                throw new SensoraaSException(SensoraaSErrorNos.NETWORK_NOT_FOUND,
                        new String("Network Not Found: '" + in_network.toString() + "'"), SensoraaSErrorLevels.INFO);
        } else {
            fnd = Locator.Net.get(DefaultNetwork, null);
        }


        if (fnd != null && fnd.DevTab.DevByUID.size() > 0) {

            // Put in Location Search here
            Set<String> devInLoc = Locator.Geo.getLocationCandidateFilter(in_location);
            res = new LinkedList<DeviceInfo>();
            DeviceProxy dp = null;

            Iterator<Entry<String, DeviceSubscribers>> it = fnd.DevTab.DevByUID.entrySet().iterator();
            while (it.hasNext()) {
                dp = it.next().getValue().dev;
                dp.NewIPAddrList();
                if (devInLoc != null) {
                    if (devInLoc.contains(dp.devInf.uid)) {
                        res.add(dp.devInf);
                    }
                } else {
                    res.add(dp.devInf);
                }
            }
        }
        return res;
    }

    public void updateSubscriptionDetails(String IMEI, String IMSI, Party account, DeviceNetwork in_network,
                                          Object[] extCxt) throws SensoraaSException {
        boolean throwEx = true;

        String netKey = NetworkDevices.genKey(in_network);
        String subscriber = Locator.conf.getItem("subscriber", netKey);
        String mode = Locator.conf.getItem(subscriber, "pull-imsi");

        if ((IMSI == null || IMSI.length() == 0) && mode.equals("pull")) {
            externalCallClientInterface = new ExternalCallClientInterface(Locator.conf, NetworkDevices.genKey(in_network));
            BaseSubDetails sub = externalCallClientInterface.getDevSubDetailsBySubscriberId(subscriber, IMEI);

            if (sub != null) {
                NetworkDevices nd = Locator.Net.get(in_network, extCxt);

                if (nd != null) {
                    DeviceProxy devp = nd.DevTab.DevByIMEI.get(IMEI);
                    if (devp != null) {
                        PhysAddr pad = devp.set3GPPDetails(sub);
                        if (pad != null) {
                            IPAddress ipa = devp.ipAddrs.get(pad.if_id);
                            ipa.ipv4 = sub.ipv4A;
                            ipa.ipv6 = sub.ipv6A;
                            devp.setIPAddress(pad.t3gpp_identifier, null, ipa, null);
                            throwEx = false;
                        }
                    }
                }
            }
        }

        if (throwEx) {
            throw new SensoraaSException(SensoraaSErrorNos.NO_3GPP_SUBCRIPTION_FOUND,
                    new String("No 3GPP Subscription Found on Network: '" + in_network.toString() +
                            "' IMEI: '" + IMEI + "'."),
                    SensoraaSErrorLevels.ERR);
        }
        /*
         * 1. add device
         * 2. create subscription (set up billing account)
         * 3. enroll device (field install)
         * 4. IP allocation can occur at any point, but only interested in getting IP address when we findDevice
         */
    }

    public void updateLocationInstallDetails(DeviceInfo details, Party account, DeviceNetwork in_network,
                                             DeviceLocation dev_location, Object[] extCxt) throws SensoraaSException {
        //field install, add location to a device in the network

        String deviceUID = "";
        if (!details.isSetPhys_identifiers()) {
            return;
        }

        NetworkDevices InTab;
        if (in_network.isSetNetwork_id()) {
            InTab = Locator.Net.get(in_network, extCxt);
        } else {
            InTab = Locator.Net.get(DefaultNetwork, extCxt);
        }


        //assumption is that physAddr that is used to find the device is the first in the list
        //might be more straightforward to send physAddr as the parameter rather than DeviceInfo
        PhysAddr p = details.getPhys_identifiers().get(0);

        DeviceProxy d = null;
        DeviceProxy T3gpp = null;
        DeviceProxy MAC = null;

        if (p.isSetT3gpp_identifier()) {
            T3gpp = InTab.DevTab.DevByIMSI.get(p.t3gpp_identifier.IMSI);
            d = T3gpp;
        }
        if (p.isSetMac_identifier()) {
            MAC = InTab.DevTab.DevByMAC.get(p.mac_identifier.MAC);
            d = MAC;
        }


        if ((T3gpp != null && MAC != null) && (T3gpp != MAC)) {
            System.out.print("MAC and IMEI don't refer to same device");
            return;
        }
        if (d != null) {
            deviceUID = d.devInf.uid;
            if (dev_location.getType() != LocType.NONE)
                Locator.Geo.addDeviceToLocationDB(deviceUID, dev_location);

        }

    }

  /* public ConnectPath establishConnectionPath(String uid1, String purpose_uid1, String uid2, String purpose_uid2,
           PathType type, AccessType access, Object[] extCxt) throws SensoraaSException {
    return null;
  } */

    public List<DeviceNetwork> getDeviceNetworks(Object[] extCxt) throws SensoraaSException {
        List<DeviceNetwork> netRes = null;

        netRes = Locator.Net.getDeviceNetworks(extCxt, this);

        return Objects.isNull(netRes) ? new ArrayList<>() : netRes;
    }

    public void load(String dumpFile, boolean fromJSON, Object[] extCxt) throws SensoraaSException {

        if (dumpFile != null && dumpFile.isBlank() == false) {
            /* deserialise from json */
            try {
                List<DumpDevices> dumpDevs = null;
                FileReader loadFrom = new FileReader(dumpFile);
                Type dumpListType = new TypeToken<LinkedList<DumpDevices>>() {
                }.getType();

                Gson deser = new Gson();

                // String peek = ser.toJson(devs.get(arg0));
                dumpDevs = (List<DumpDevices>) deser.fromJson(loadFrom, dumpListType);
                loadFrom.close();

                if (dumpDevs != null) {
                    NetworkDevices net = null;
                    for (DumpDevices dd : dumpDevs) {
                        net = Locator.Net.get(dd.dev_net, extCxt);
                        if (net == null) {
                            if (Locator.useDB) {
                                net = Locator.Net.put(net, extCxt);
                            } else {
                                if (dd.dev_net.netid == null || dd.dev_net.netid.isBlank()) {
                                    dd.dev_net.netid = Locator.UIDGen.getNextUID(dd.dev_net.netid.getClass());
                                }
                                net = new NetworkDevices(dd.dev_net, Locator);
                                Locator.Net.put(net, null);
                            }
                        }
                        for (DeviceInfo dev : dd.devices) {
                            net.DevTab.addDevice(dev, true);
                        }
                    }
                }
            } catch (IOException e) {
                /* hmmmm */
                e.printStackTrace();
            }
        }
    }

    public void dump(boolean toConsole, String dumpFile, boolean toJSON, Object[] extCxt) throws SensoraaSException {
        boolean toFile = dumpFile != null && dumpFile.isBlank() == false;

        if (toConsole == true || toFile) {
            try {
                List<DumpDevices> netDevs = new LinkedList<>();
                // DumpDevices dumpDev = null;

                OutputStreamWriter console = null, dumpTo = null;
                if (toConsole) {
                    console = new OutputStreamWriter(System.out);
                }
                if (toFile) {
                    dumpTo = new FileWriter(dumpFile);
                }

                if (Locator.useDB) {

                    netDevs = Locator.Pool.fillDumpDevicesList(extCxt);

                } else {
                    throw new SensoraaSException(SensoraaSErrorNos.API_VERSION_2_DB_ONLY,
                            new String("Sensor-aaS V2 DB Only, check config file.'"), SensoraaSErrorLevels.ERR);
                }
                Gson ser = new GsonBuilder().setPrettyPrinting().serializeNulls().create();

                // String peek = ser.toJson(devs.get(arg0));
                if (toFile) {
                    ser.toJson(netDevs, dumpTo);
                    dumpTo.close();
                }
                if (toConsole) {
                    ser.toJson(netDevs, console);
                    console.flush();
                }

            } catch (IOException e) {
                /* hmmmm */
                e.printStackTrace();
            }
        }
    }
}
