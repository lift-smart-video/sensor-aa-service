// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

package sensoraas_api.handler;

import sensoraas_api.api.*;
import sensoraas_api.dtos.BaseSubDetails;
import sensoraas_api.onvif.client.JakDeviceOnvifDetails;

import java.util.*;

public class DeviceProxy {
    public DeviceInfo devInf = null;
    Map<String, PhysAddr> interfacesByPhys = new HashMap<>();
    Map<String, PhysAddr> interfacesById = new HashMap<>();
    Map<String, String> IMSI2IMEI = new HashMap<>();
    Map<String, String> MSISDN2IMEI = new HashMap<>();
    public Map<String, IPAddress> ipAddrs = new LinkedHashMap<>();
    Map<String, IPAddress> ipPurpose = new HashMap<>();
    Map<String, String> monitorIdByIfId = new HashMap<>();
    Map<String, ProxyRef> ifProxies = new HashMap<>();
    List<Streams> streams = new ArrayList<>();
    JakDeviceOnvifDetails onvifDev = null;

    public DeviceProxy(DeviceInfo di) {
        devInf = di;
        LoadMaps();
    }

    public DeviceProxy() {
        devInf = new DeviceInfo();
    }

    public DeviceProxy(DeviceProxy dp) {
        devInf = new DeviceInfo(dp.devInf);
        LoadMaps();
    }

    void LoadMaps() {
        for (PhysAddr pa : devInf.phys_identifiers) {
            if (pa.isSetT3gpp_identifier()) {
                interfacesByPhys.put(pa.t3gpp_identifier.IMEI, pa);
                IMSI2IMEI.put(pa.t3gpp_identifier.IMSI, pa.t3gpp_identifier.IMEI);
                if (pa.t3gpp_identifier.MSISDN != null)
                    MSISDN2IMEI.put(pa.t3gpp_identifier.MSISDN, pa.t3gpp_identifier.IMEI);
            } else if (pa.isSetMac_identifier())
                interfacesByPhys.put(pa.mac_identifier.MAC, pa);
            interfacesById.put(phyKey(pa), pa);
        }

        for (IPAddress ipa : devInf.ip_addresses) {
            String ifkey = phyKey(ipa.if_id, ipa.if_vid);
            ipAddrs.put(ifkey, ipa);
            ipPurpose.put(ipa.purpose, ipa);
        }
        if(devInf.getProxies()!=null) {
            for (ProxyRef pr : devInf.getProxies()) {
                String ifkey = phyKey(pr.for_id, pr.if_vid);
                ifProxies.put(ifkey, pr);
            }
        }
    }

    @Override
    public String toString() {
        return "DeviceProxy{" +
                "devInf=" + devInf +
                ", interfacesByPhys=" + interfacesByPhys +
                ", interfacesById=" + interfacesById +
                ", IMSI2IMEI=" + IMSI2IMEI +
                ", MSISDN2IMEI=" + MSISDN2IMEI +
                ", ipAddrs=" + ipAddrs +
                ", ipPurpose=" + ipPurpose +
                ", monitorIdByIfId=" + monitorIdByIfId +
                ", ifProxies=" + ifProxies +
                ", streams=" + streams +
                ", onvifDev=" + onvifDev +
                '}';
    }

    void NewIPAddrList() {
        devInf.ip_addresses = new LinkedList<>();
        for (IPAddress i : ipAddrs.values()) {
            devInf.ip_addresses.add(i);
        }
    }

    PhysAddr findInterface(PhysAddr phy_addr) {
        PhysAddr ifRes = null;

        if (phy_addr.isSetT3gpp_identifier()) {
            ifRes = interfacesByPhys.get(phy_addr.t3gpp_identifier.IMEI);
        } else if (phy_addr.isSetMac_identifier()) {
            ifRes = interfacesByPhys.get(phy_addr.mac_identifier.MAC);
        }

        return ifRes;
    }

    public PhysAddr setIPAddress(T3GPPDev idT3GPP, MACDev idMAC, IPAddress addr, DevicesTable tab) {
        PhysAddr res = null;

        if (idT3GPP != null) {
            String imei = IMSI2IMEI.get(idT3GPP.IMSI);
            if (Objects.isNull(imei))
                imei = MSISDN2IMEI.get(idT3GPP.MSISDN);

            if (imei != null) {
                res = interfacesByPhys.get(imei);
            }
        } else if (idMAC != null) {
            res = interfacesByPhys.get(idMAC.MAC);
        }

        if (res != null) {
            String ifkey = phyKey(res);
            IPAddress ipAddr = ipAddrs.get(ifkey);
            if (ipAddr != addr && ipAddr != null) {
                ipAddrs.remove(ifkey);
                addr.if_id = res.if_id;
                addr.if_vid = res.if_vid;
                addr.purpose = ipAddr.purpose;
                ipAddrs.put(ifkey, addr);
            }

            if (tab != null)
                tab.notifySubscribers(this, res);

        }
        return res;
    }

    public PhysAddr set3GPPDetails(BaseSubDetails details) {
        PhysAddr res = null;

        res = interfacesByPhys.get(details.imei);
        if (res != null) {
            res.t3gpp_identifier.IMSI = details.imsi;
            res.t3gpp_identifier.SIM = details.sim;
            res.t3gpp_identifier.MSISDN = details.msisdn;
            if (details.imsi != null && details.imei.length() > 0)
                IMSI2IMEI.put(details.imsi, details.imei);
            if (details.msisdn != null && details.imei.length() > 0)
                MSISDN2IMEI.put(details.msisdn, details.imei);
        }

        return res;
    }

    public static String phyKey(PhysAddr pif) {
        String ifkey = pif.if_id;
        if (pif.isSetIf_vid()) {
            ifkey = ifkey + "." + pif.if_vid;
        }
        return ifkey;
    }

    public static String phyKey(String id, String vid) {
        String ifkey = id;
        if (vid != null && !vid.isBlank()) {
            ifkey = ifkey + "." + vid;
        }
        return ifkey;
    }

    ProxyRef isProxied(PhysAddr pif) {
        ProxyRef res = null;
        String ifkey = phyKey(pif);

        res = ifProxies.get(ifkey);
        return res;
    }

    public List<Streams> getStreams() {
        return this.streams;
    }

    public void setStreams(List<Streams> streams) {
        this.streams.addAll(streams);
    }
}
