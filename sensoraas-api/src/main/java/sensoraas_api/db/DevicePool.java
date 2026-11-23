// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

/*
 @what - Device Persistence Interface

 */

package sensoraas_api.db;

import org.apache.commons.lang3.StringUtils;
import sensoraas_api.api.*;
import sensoraas_api.handler.*;

import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.*;

public class DevicePool extends SensoraaSPool {
  String device_network_tab[] = {"netid", "network_id",
            "plmn_id", "snssai_id",
            "admin_visibility", "created", "deleted", "status"};
  String phys_type[] = {"MAC", "3GPP"};
  String Status[] = {"active", "deleted"};

  public DevicePool(ObjectLocators ol) {
    super(ol);
  }

    String[] selectDeviceNetworksSQL(PartyRole pr) {
        String[] res = null;

        if (pr == null) {
            String q = "select dn.* from device_network dn where dn.status = 'active'";
            res = new String[1];
            res[0] = q;
        } else {

            StringBuilder qm = new StringBuilder(selectTenantObjectSQL("ob.*", "device_network", "netid", null, "NETWORK_READ", pr));
            qm.append(" and ob.status = 'active'");

            res = new String[1];
            res[0] = qm.toString();
            /* res[1] = qm.toString(); */
        }
        return res;
    }

    /*
     @note - this code only allows for "owner" and not "group" to find successfully!
     */
    String selectTenantObjectWithJoinsSQL(String res, String pobj, String pobjid, String ppv,
                                          String sobj, String sobjid, String spv,
                                          String psobj,
                                          String extra, PartyRole pr) {

        // String res = "ob.*";
        // String pobj = "device_network";
        // String pobjid = "netid";
        // String ppv = "NETWORK_READ";
        // String sobjid = "uid";
        // String spv = "DEVICE_READ";


        StringBuilder qm = new StringBuilder("select distinct " + res + " from " + pobj + " ob" +
                " inner join " + psobj + " psob on psob." + pobjid + " = ob." + pobjid);
        if (sobj != null) {
            qm.append(" inner join " + sobj + " sob on sob." + sobjid + " = psob." + sobjid);
        }
        if (extra != null) {
            qm.append(extra);
        }
        qm.append(" inner join party_role__device_info__device_network__party_role__location prdidnlp on prdidnlp." + pobjid + " = ob." + pobjid +
                " inner join party_role uprp on uprp.partyid = prdidnlp.partyid" +
                " inner join party_role__device_info__device_network__party_role__location prdidnls on prdidnls." + sobjid + " = psob." + sobjid +
                " inner join party_role uprs on uprs.partyid = prdidnls.partyid" +
                " left join party_role__privileges uprpvp" +
                "  inner join privileges upvp on upvp.privid = uprpvp.privid" +
                " on uprpvp.partyid = uprp.partyid" +
	    	  /* " left join party_role__privileges gprpvp" +
	    	  "  inner join party_role__party_role superp on superp.partyid = gprpvp.partyid" +
	    	  "  inner join party_role__party_role subp on subp.partyid = superp.counter_partyid" +
	    	  "  inner join party_role gprp on gprp.partyid = superp.partyid" +
	    	  "   and gprp.role = 'GROUP'" +
	    	  "  inner join privileges gpvp on gpvp.privid = gprpvp.privid" +
	    	  " on gprpvp.partyid = uprp.partyid" + */
                " left join party_role__privileges uprpvs" +
                "  inner join privileges upvs on upvs.privid = uprpvs.privid" +
                " on uprpvs.partyid = uprs.partyid" +
	    	  /* " left join party_role__privileges gprpvs" +
	    	  "  inner join party_role__party_role supers on supers.partyid = gprpvs.partyid" +
	    	  "  inner join party_role__party_role subs on subs.partyid = supers.counter_partyid" +
	    	  "  inner join party_role gprs on gprs.partyid = supers.partyid" +
	    	  "   and gprs.role = 'GROUP'" +
	    	  "  inner join privileges gpvs on gpvs.privid = gprpvs.privid" +
	    	  " on gprpvs.partyid = uprs.partyid" + */
                " where " +
//                "(uprp.partyid ='" + pr.partyid + "' and uprp.status = 'active'" +
//                /* " and (gpvp.name in ('ALL', '" + ppv + "') or upvp.name in ('ALL', '" + ppv + "')))" + */
//                " and upvp.name in ('ALL', '" + ppv + "'))" +
//                " and" +
                " (uprs.partyid = '" + pr.partyid + "' and uprs.status = 'active'" +
                /* " and (gpvs.name in ('ALL', '" + spv + "') or upvs.name in ('ALL', '" + spv + "')))"); */
                " and (upvs.name in ('ALL', '" + spv + "')))");

        return qm.toString();
    }

    String selectTenantDeviceNetworkByDeviceSQL(String res, String extra, PartyRole pr) {
        return selectTenantObjectWithJoinsSQL(res, "device_network", "netid", "NETWORD_READ",
                null, "uid", "DEVICE_READ", "device_info__device_network", extra, pr);

    }

    String selectDeviceNetworkSQL(String res, String uid, PartyRole pr) {
        StringBuilder sb = null;

        String extra = " inner join device_info di on di.uid = psob.uid";
        if (pr == null) {
            sb = new StringBuilder(res + " from device_network ob "
                    + "inner join device_info__device_network psob on psob.netid = ob.netid ");
        } else {
            sb = new StringBuilder(selectTenantDeviceNetworkByDeviceSQL(res, extra, pr));
        }
        sb.append("and di.status = 'active' and ob.status = 'active' and psob.uid = '" + uid + "'");

        return sb.toString();
    }

    String selectDeviceNetworkSQL(String res, PhysAddr pad, PartyRole pr) {
        StringBuilder sb = null;
        String extra = " inner join device_info di on di.uid = psob.uid" +
                " inner join device_info__physical_address dipa on dipa.uid = di.uid" +
                " inner join physical_address pa on pa.phyid = dipa.phyid";

        if (pr == null) {
            sb = new StringBuilder(res + " from device_network ob" +
                    " inner join device_info__device_network psob on psob.netid = ob.netid" +
                    extra);
        } else {
            sb = new StringBuilder(selectTenantDeviceNetworkByDeviceSQL(res, extra, pr));
        }
        if (pad.isSetT3gpp_identifier()) {
            sb.append("and pa.type = '" + phys_type[1] + "' and pa.IMEI = '" + pad.t3gpp_identifier.IMEI + "'");
        } else if (pad.isSetMac_identifier()) {
            sb.append("and pa.type = '" + phys_type[0] + "' and pa.MAC = '" + pad.mac_identifier.MAC + "'");
        }
        sb.append(" and di.status = 'active' and ob.status = 'active'");

        return sb.toString();
    }

    String selectDeviceByPhySQL(PhysAddr pad, PartyRole pr) {
        String extra = " inner join device_info__physical_address dipa on dipa.uid = ob.uid"
                + " inner join physical_address pa on pa.phyid = dipa.phyid";
        StringBuilder sb = null;

        if (pr == null) {
            sb = new StringBuilder("select ob.* from device_info ob");
            sb.append(extra);
        } else {
            sb = new StringBuilder(selectTenantObjectSQL("ob.*", "device_info", "uid", extra, "DEVICE_READ", pr));
        }

        if (pad.isSetIf_id() && Objects.nonNull(pad.if_id)) {
            sb.append(" and (pa.if_id = '" + pad.if_id + "'");
        }

        if (pad.isSetIf_vid() && pad.if_vid != null) {
            if (pad.isSetIf_id()) {
                sb.append(" and  ");
            } else {
                sb.append(" ( pa.if_vid = '" + pad.if_vid + "'");
            }
        }
        if (pad.isSetT3gpp_identifier()) {
            if (pad.isSetIf_id()) {
                sb.append(" and  ");
            }
            sb.append(" pa.type = '" + phys_type[1] + "' and pa.IMEI = '" + pad.t3gpp_identifier.IMEI + "')");
        } else if (pad.isSetMac_identifier()) {
            if (pad.isSetIf_id()) {
                sb.append(" and  ");
            } else if (!pad.isSetIf_vid() && !pad.isSetIf_id()) {
                sb.append(" and ( ");
            }
            sb.append(" pa.type = '" + phys_type[0] + "' and pa.MAC = '" + pad.mac_identifier.MAC + "')");
        }
        sb.append(" and ob.status = 'active'");

        return sb.toString();
    }

    String selectDevicesSQLTemp(DeviceProfile devtype,PartyRole pr) {
        return "select di.* from device_info di " +
                "left join party_role__device_info__device_network__party_role__location prdidnprl on " +
                "di.uid  = prdidnprl.uid " +
                "where prdidnprl.partyid ='"+pr.partyid+"';";

    }
    String selectDevicesSQL(DeviceProfile devtype, DeviceLocation in_location,
                            DeviceNetwork in_network, PartyRole pr) {
        String q = null;
        StringBuilder sb = null;
        StringBuilder features = null, onvif = null, network = null;
        String extra = null;

        if (devtype != null) {
            if (devtype.features != null) {
                for (FeatureSets fs : devtype.features) {
                    if (features == null) {
                        features = new StringBuilder("dp.feature = '" + fs.name() + "'");
                    } else {
                        features.append(" and dp.feature = '" + fs.name() + "'");
                    }
                }
            }
            if (devtype.onvif_profiles != null) {
                for (OnvifProfiles of : devtype.onvif_profiles) {
                    if (onvif == null) {
                        onvif = new StringBuilder("dp.onvif = '" + of.name() + "'");
                    } else {
                        onvif.append(" and dp.onvif = '" + of.name() + "'");
                    }
                }
            }
        }

        if (in_network != null) {
            if (in_network.network_id != null) {
                if (!(in_network.network_id.equals("*") || in_network.network_id.isBlank())) {
                    network = new StringBuilder("sob.network_id = '" + in_network.network_id + "'");
                    if (in_network.plmn_id != null && !in_network.plmn_id.isBlank()) {
                        network.append(" and sob.plnm_id = '" + in_network.plmn_id + "'");
                    }
                    if (in_network.snssai_id != null && !in_network.snssai_id.isBlank()) {
                        network.append(" and sob.snsai_id = '" + in_network.snssai_id + "'");
                    }
                }
            }
        }

        if (pr == null) {

            q = "select di.* from device_info ob ";
            sb = new StringBuilder(q);
            if (features != null || onvif != null || network != null) {
                if (network != null) {
                    sb.append(" inner join device_info__device_network din on din.uid = ob.uid");
                    sb.append(" inner join device_network sob on sob.netid = din.netid");
                }
                if (features != null || onvif != null) {
                    sb.append(" inner join device_info__device_profile didp on dps.uid = ob.uid");
                    sb.append(" inner join device_profile dp on dp.profid = didp.profid");
                }
            }
            sb.append(" where ob.status = 'active'");
            if (network != null) {
                sb.append(" and sob.status = 'active'");
            }
        } else {

            if (features != null || onvif != null) {
                extra = " inner join  device_info__device_profile didp on didp.uid = ob.uid" +
                        " inner join device_profile dp on dp.profid = didp.profid";
            }
            q = selectTenantObjectWithJoinsSQL("ob.*", "device_info", "uid", "DEVICE_READ",
                    "device_network", "netid", "NETWORK_READ",
                    "device_info__device_network", extra, pr);
            sb = new StringBuilder(q);
            sb.append(" and ob.status = 'active' and sob.status = 'active'");
        }

        if (features != null || onvif != null) {
            if (features == null) {
                sb.append(" and (" + onvif.toString() + ")");
            } else if (onvif == null) {
                sb.append(" and (" + features.toString() + ")");
            } else {
                sb.append(" and ((" + features.toString() + ") or (" + onvif.toString() + "))");
            }
        }
        if (network != null) {
            sb.append(" and (" + network.toString() + ")");
        }

        return sb.toString();
    }

    String selectDeviceByUIDSQL(String UID, PartyRole pr) {
        StringBuilder sb = null;

        if (pr == null) {
            sb = new StringBuilder("select ob.* from device_info ob");
            sb.append(" where ob.uid = '" + UID + "'");
        } else {
            sb = new StringBuilder(selectTenantObjectSQL("ob.*", "device_info", "uid", null, "DEVICE_READ", pr));
            sb.append(" and ob.uid = '" + UID + "'");
        }
        sb.append(" and ob.status = 'active'");

        return sb.toString();
    }

    String[] selectDeviceNetworkSQL(DeviceNetwork dnet, String selres, PartyRole pr) {
        String[] res = null;
        StringBuilder sb = null;

        if (pr == null) {
            sb = new StringBuilder("select " + selres + " from device_network ob" +
                    " where ob.network_id = '" + dnet.network_id + "'");

        } else {
            String pv = "NETWORK_READ";
            String obj = "device_network";
            String objid = "netid";

            sb = new StringBuilder(selectTenantObjectSQL(selres, obj, objid, null, pv, pr));

            sb.append(" and ob.network_id = '" + dnet.network_id + "'");

        }

        if (dnet.isSetPlmn_id()) {
            sb.append(" and ob.plmn_id = '" + dnet.getPlmn_id() + "'");
        }
        if (dnet.isSetSnssai_id()) {
            sb.append(" and ob.snssai_id = '" + dnet.getSnssai_id() + "'");
        }
        sb.append(" and ob.status = 'active'");

        res = new String[1];
        res[0] = sb.toString();

        return res;
    }

    String selectDevProfileSQL(String uid) {
        String q = "select dp.* from device_profile dp "
                + "inner join device_info__device_profile didp on didp.profid = dp.profid "
                + "inner join device_info di on di.uid = didp.uid "
                + "and didp.uid = '" + uid + "' and di.status = 'active'";

        return q;
    }

    String selectDevProxySQL(String uid) {
        String q = "select dpx.* from proxy_interface dpx "
                + "inner join device_info__proxy_interface dipi on dipi.proxid = dpx.proxid "
                + "inner join device_info di on di.uid = dipi.uid "
                + "and dipi.uid = '" + uid + "' and di.status = 'active'";

        return q;
    }

    String selectDevIPSQL(String uid) {
        String q = "select dip.* from ip_address dip "
                + "inner join device_info__ip_address__physical_address diippa on diippa.ipid = dip.ipid "
                + "inner join device_info di on di.uid = diippa.uid "
                + "and diippa.uid = '" + uid + "' and di.status = 'active'";

        return q;
    }

    String selectDevPhySQL(String uid, String get, String ifid, String ifvid) {
        StringBuffer q = new StringBuffer("select " + get + " from physical_address phya "
                + "inner join device_info__physical_address dp on dp.phyid = phya.phyid "
                + "inner join device_info di on di.uid = dp.uid "
                + "and dp.uid = '" + uid + "' and di.status = 'active'");
        if (ifid != null) {
            q.append(" and phya.if_id = '" + ifid + "'");
        }
        if (ifvid != null) {
            q.append(" and phya.if_vid = '" + ifvid + "'");
        }

        return q.toString();
    }

    String[] insertDeviceNetworkSQL(DeviceNetwork dnet, PartyRole pr) {
        StringBuilder qc = new StringBuilder("insert into device_network (netid, network_id");
        StringBuilder qv = new StringBuilder("('" + dnet.netid + "', '" + dnet.network_id + "'");
        String qp = new String("insert into party_role__device_info__device_network__party_role__location (partyid, netid)" +
                " values ('" + pr.partyid + "', '" + dnet.netid + "')");

        if (dnet.isSetPlmn_id()) {
            qc.append(", plmn_id");
            qv.append(", '" + dnet.getPlmn_id() + "'");
        }
        if (dnet.isSetSnssai_id()) {
            qc.append(", snssai_id");
            qv.append(", '" + dnet.getSnssai_id() + "'");
        }
        qc.append(", admin_visibility, created, status)");
        qv.append(", " + dnet.visible + ", current_timestamp, 'active')");

        String[] res = null;
        String qm = null;

        if (pr == null) {

            res = new String[2];
            res[0] = qc.toString() + " values " + qv.toString();
            res[1] = qp;

        } else {

            qm = selectPartyRoleWithPrivilegesSQL(pr, "count(upr.*)", Privileges.NETWORK_CREATE.name());

            res = new String[3];
            res[0] = qm;
            res[1] = qc.toString() + " values " + qv.toString();
            res[2] = qp;

        }

        return res;
    }

    String[] insertDeviceSQL(DeviceInfo di, PartyRole pr) {
        StringBuilder qc = new StringBuilder("insert into device_info (uid, name");
        StringBuilder qv = new StringBuilder("('" + di.uid + "', '" + di.name + "'");
        String qp = new String("insert into party_role__device_info__device_network__party_role__location (partyid, uid)" +
                " values ('" + pr.partyid + "', '" + di.uid + "')");
        if (di.isSetManufacturer()) {
            qc.append(", manufacturer");
            qv.append(", '" + di.getManufacturer() + "'");
        }
        if (di.isSetModel()) {
            qc.append(", model");
            qv.append(", '" + di.getModel() + "'");
        }
        if (di.isSetFirmware_version()) {
            qc.append(", firmware_version");
            qv.append(", '" + di.getFirmware_version() + "'");
        }
        if (di.isSetSerial_number()) {
            qc.append(", serial_number");
            qv.append(", '" + di.getSerial_number() + "'");
        }
        if (di.isSetHardware_id()) {
            qc.append(", hardware_id");
            qv.append(", '" + di.getHardware_id() + "'");
        }
        qc.append(", admin_visibility, created, status)");
        qv.append(", " + di.visible + ", current_timestamp, 'active')");

        String[] res = null;
        String qmd = null;
        String qmn = null;

        if (pr != null) {

            qmd = selectPartyRoleWithPrivilegesSQL(pr, "count(upr.*)", Privileges.DEVICE_CREATE.name());
            qmn = selectPartyRoleWithPrivilegesSQL(pr, "count(upr.*)", Privileges.NETWORK_UPDATE.name());

            res = new String[4];
            res[0] = qmd;
            res[1] = qmn;
            res[2] = qc.toString() + " values " + qv.toString();
            res[3] = qp;
        } else {
            res = new String[2];
            res[0] = qc.toString() + " values " + qv.toString();
            res[1] = qp;
        }

        return res;
    }

    String updateDeviceByUIDSQL(DeviceInfo di) {
        StringBuilder qc = new StringBuilder("update device_info set ");

        if (di.isSetModel()) {
            qc.append(" model = ");
            qc.append("'").append(di.getModel()).append("'");
        }
        if (di.isSetManufacturer()) {
            qc.append(", manufacturer = ");
            qc.append("'").append(di.getManufacturer()).append("'");
        }
        if (di.isSetFirmware_version()) {
            qc.append(", firmware_version = ");
            qc.append("'").append(di.getFirmware_version()).append("'");
        }
        if (di.isSetSerial_number()) {
            qc.append(", serial_number = ");
            qc.append("'").append(di.getSerial_number()).append("'");
        }
        if (di.isSetHardware_id()) {
            qc.append(", hardware_id = ");
            qc.append("'").append(di.getHardware_id()).append("'");
        }
        qc.append(" where uid = '");
        qc.append(di.getUid());
        qc.append("' ");


        return qc.toString();
    }

    String updateDevicePhysicalAddressSQL(DeviceInfo di, PhysAddr pha) {
        StringBuilder qb = new StringBuilder("update physical_address ");

        if (pha.isSetT3gpp_identifier() && !StringUtils.isBlank(pha.t3gpp_identifier.IMSI)) {
            qb.append("set imsi = '").append(pha.t3gpp_identifier.IMSI).append("'");
        }

        if (pha.isSetT3gpp_identifier() && !StringUtils.isBlank(pha.t3gpp_identifier.MSISDN)) {
            qb.append("set MSISDN = '").append(pha.t3gpp_identifier.MSISDN).append("'");
        }

        if (pha.token != null) {
            qb.append(" SET token = '").append(pha.token).append("'");
        }

        qb.append(" where if_id = '").append(pha.if_id).append("'");

        if (pha.if_vid != null) {
            qb.append(" AND if_vid = '").append(pha.if_vid).append("'");
        }

        qb.append(" AND phyid in (select phyid from device_info__ip_address__physical_address where uid = '").append(di.uid).append("')");

        return qb.toString();
    }

    String updateDeviceIPSQL(DeviceInfo di, PhysAddr pha, IPAddress ipa) {
        StringBuilder qb = new StringBuilder("update ip_address set ipv4 = '" + ipa.ipv4 + "'");

        if (ipa.ipv6 != null) {
            qb.append(", ipv6 = '" + ipa.ipv6 + "'");
        }
        // if (!Objects.isNull(pha)) {
        // if pha is null then somethings has gone wrong, so allow null pointer exception
        qb.append(" where if_id = '" + pha.if_id + "'");

        if (pha.if_vid != null) {
            qb.append(" AND if_vid = '" + pha.if_vid + "'");
        }
        // }

        qb.append(" AND ipid in (select ipid from device_info__ip_address__physical_address where uid = '" + di.uid + "')");

        return qb.toString();
    }

    String[] insertStreamsSQL(DeviceInfo di, Streams streams) {
        String[] res = null;
        StringBuilder qc = new StringBuilder("insert into streams (streamid");
        StringBuilder qv = new StringBuilder("('" + streams.streamId + "'");
        if (Objects.nonNull(streams.getUrl())) {
            qc.append(", url ");
            qv.append(", '").append(streams.getUrl()).append("'");
        }
        if (Objects.nonNull(streams.getResolution())) {
            qc.append(", resolution ");
            qv.append(", '").append(streams.getResolution()).append("'");
        }
        if (Objects.nonNull(streams.getCodec())) {
            qc.append(", codec ");
            qv.append(", '").append(streams.getCodec()).append("'");
        }
        if (Objects.nonNull(streams.getProtcol())) {
            qc.append(", protocol ");
            qv.append(", '").append(streams.getProtcol()).append("'");
        }
        qc.append(", created_date) ");
        qv.append(", '").append(new Timestamp(System.currentTimeMillis())).append("')");

        String qr = "insert into device_info__streams (deviceid, streamid) values ('" + di.getUid() + "', '" + streams.getStreamId() + "')";

        res = new String[2];
        res[0] = qc.toString() + " values " + qv.toString();
        res[1] = qr;
        return res;
    }

    private String selectStreamsByDeviceUIDSQL(DeviceInfo di) {
        StringBuilder qr = new StringBuilder("select st.* from streams st ");
        qr.append(" left join device_info__streams dis  on dis.streamid = st.streamid  ");
        qr.append(" where dis.deviceid = '").append(di.uid).append("' ;");
        return qr.toString();
    }

    String[] insertDeviceProxySQL(DeviceInfo di, ProxyRef pr, String pxid) {
        String[] res = null;
        StringBuilder qc = new StringBuilder("insert into proxy_interface (proxid, uid, if_id, ");
        StringBuilder qv = new StringBuilder("('" + pxid + "', '" + pr.uid + "', '" + pr.if_id + "', ");
        String qr = new String("insert into device_info__proxy_interface (proxid, uid) values ('" + pxid + "', '" + di.uid + "')");

        if (pr.isSetIf_vid()) {
            qc.append("if_vid, ");
            qv.append("'" + pr.if_vid + "', ");
        }
        qc.append("for_id");
        qv.append("'" + pr.for_id + "'");
        if (pr.isSetFor_vid()) {
            qc.append(", for_vid");
            qv.append(", '" + pr.for_vid + "'");
        }
        qc.append(")");
        qv.append(")");

        res = new String[2];
        res[0] = qc.toString() + " values " + qv.toString();
        res[1] = qr;
        return res;
    }

    String[] deleteDeviceProxySQL(DeviceInfo di, ProxyRef pr) {
        String[] res = null;
        String qr = "delete from device_info__proxy_interface where uid = '" + di.uid + "' and proxid = "
                + "(select proxid from ";
        StringBuilder qpi = new StringBuilder("proxy_interface where uid = '" + pr.uid + "' and if_id = '"
                + pr.if_id + "' and ");

        if (pr.isSetIf_vid()) {
            qpi.append("if_vid = '" + pr.if_vid + "' and ");
        }
        qpi.append("for_id = '" + pr.for_id + "'");
        if (pr.isSetFor_vid()) {
            qpi.append(" and for_vid = '" + pr.for_vid + "'");
        }

        res = new String[2];
        res[0] = qr + qpi.toString() + ")";
        res[1] = "delete from " + qpi.toString();
        return res;
    }

    public int deleteDeviceStreams(DeviceInfo di) {
        int res = 0;
        String[] dq = deleteStreamsByDevice(di);
        System.out.printf("%nDBG>> DevicePool: deleteStreamsByDevice - queries[0]: %s - queries[1]:  %s", dq[0], dq[1]);

        int deleted = 0;

        if (connect()) {
            try {
                try (Statement s = conn.dbc.createStatement()) {
                    conn.dbc.setAutoCommit(false);
                    List<Streams> streamsList = findStreamsByDevice(di);
                    deleted = s.executeUpdate(dq[0]);
                    if (!streamsList.isEmpty() && deleted > 0) {
                        for (Streams streams : streamsList) {
                            try {
                                deleted = s.executeUpdate(dq[1].concat("'" + streams.getStreamId() + "'"));
                                res = deleted;
                            } catch (Exception ex) {
                                System.out.println(ex);
                                System.out.println("ERR>> DevicePool: deleteStreamsByDevice - sql error from mapping , from: '" + di.uid + "' streamid '" + streams.getStreamId() + "'.");
                                try {
                                    conn.dbc.rollback();
                                } catch (Exception eex) {
                                    System.out.println(eex);
                                }
                            }
                        }
                    }
                    conn.dbc.commit();
                    conn.dbc.setAutoCommit(true);
                } catch (Exception ex) {
                    System.out.println(ex);
                    System.out.println("ERR>> DevicePool: deleteStreamsByDevice - sql error from mapping , from device: '" + di.uid + "'.");
                    try {
                        conn.dbc.rollback();
                    } catch (Exception eex) {
                        System.out.println(eex);
                    }
                }

            } catch (Exception ex) {
                System.out.println(ex);
                System.out.println("ERR>> DevicePool: deleteStreamsByDevice - sql error deleting, for DeviceId: '" + di.uid + "'");
            }
        }
        return res;
    }

    private String[] deleteStreamsByDevice(DeviceInfo di) {
        String[] res = null;

        String deleteStreamsDeviceMapping = "delete from device_info__streams where deviceid = '" + di.uid + "'";
        String deleteStreamsWithStreamsId = "delete from streams where streamid = ";
        res = new String[2];
        res[0] = deleteStreamsDeviceMapping;
        res[1] = deleteStreamsWithStreamsId;
        return res;
    }

    String[][] insertDevProfileSQL(DeviceInfo di) {
        String res[][] = null;
        List<String> pho = new LinkedList<>();
        List<String> phr = new LinkedList<>();
        int sz = 0;

        if (di.isSetProfile()) {
            if (di.profile.isSetFeatures()) {
                for (FeatureSets fs : di.profile.features) {

                    String profid = Locator.UIDGen.getNextUID(di.profile.getClass());
                    StringBuilder qd = new StringBuilder("insert into device_profile (profid, feature, role)");
                    StringBuilder qv = new StringBuilder("( '" + profid + "', '" + fs.name() + "', 'provider')");
                    String qr = "insert into device_info__device_profile (uid, profid) values ('" + di.uid +
                            "', '" + profid + "')";

                    pho.add(qd + " values " + qv);
                    phr.add(qr);
                }
            }
            if (di.profile.isSetOnvif_profiles()) {
                for (OnvifProfiles op : di.profile.onvif_profiles) {

                    String profid = Locator.UIDGen.getNextUID(di.profile.getClass());
                    StringBuilder qd = new StringBuilder("insert into device_profile (profid, onvif, role)");
                    StringBuilder qv = new StringBuilder("( '" + profid + "', '" + op.name() + "', 'provider')");
                    String qr = "insert into device_info__device_profile (uid, profid) values ('" + di.uid +
                            "', '" + profid + "')";

                    pho.add(qd + " values " + qv);
                    phr.add(qr);
                }
            }
        }

        sz = pho.size();
        if (sz > 0) {
            res = new String[2][sz];
            for (int i = 0; i < sz; i++) {
                res[0][i] = pho.get(i);
                res[1][i] = phr.get(i);
            }
        }
        return res;
    }

    String[][] insertDevPhySQL(DeviceInfo di) {
        String res[][] = null;
        List<String> pho = new LinkedList<>();
        List<String> phr = new LinkedList<>();
        int sz = 0;

        if (di.isSetPhys_identifiers()) {
            for (PhysAddr pa : di.phys_identifiers) {
                String phyid = Locator.UIDGen.getNextUID(di.phys_identifiers.getClass());
                StringBuilder qd = new StringBuilder("insert into physical_address (phyid, if_id, ");
                StringBuilder qv = new StringBuilder("( '" + phyid + "', '" + pa.if_id + "', ");
                String qr = "insert into device_info__physical_address (uid, phyid) values ('" + di.uid +
                        "', '" + phyid + "')";

                if (pa.isSetIf_vid()) {
                    qd.append("if_vid, ");
                    qv.append(", '" + pa.if_vid + "', ");
                }

                if (pa.isSetT3gpp_identifier()) {

                    qd.append("type, IMEI");
                    qv.append("'" + phys_type[1] + "', '" + pa.t3gpp_identifier.IMEI + "'");

                    if (pa.t3gpp_identifier.isSetIMSI()) {
                        qd.append(", IMSI");
                        qv.append(", '" + pa.t3gpp_identifier.IMSI + "'");

                    }
                } else if (pa.isSetMac_identifier()) {
                    qd.append("type, MAC");
                    qv.append("'" + phys_type[0] + "', '" + pa.mac_identifier.MAC + "'");
                }
                qd.append(")");
                qv.append(")");
                pho.add(qd + " values " + qv);
                phr.add(qr);
            }
        }

        sz = pho.size();
        if (sz > 0) {
            res = new String[2][sz];
            for (int i = 0; i < sz; i++) {
                res[0][i] = pho.get(i);
                res[1][i] = phr.get(i);
            }
        }
        return res;
    }

    String findIPAddressByMAC(PhysAddr physAddr) {
        StringBuilder q = new StringBuilder(" select ia.* from ip_address ia ");
        q.append(" left join device_info__ip_address__physical_address diiapa on diiapa.ipid = ia.ipid   ");
        q.append(" where phyid = '").append(physAddr.mac_identifier).append("' ;");
        return q.toString();
    }

    String[][] insertDevIPSQL(DeviceInfo di) {
        String res[][] = null;
        List<String> ipo = new LinkedList<>();
        List<String> ipr = new LinkedList<>();
        int sz = 0;

        if (di.isSetIp_addresses()) {
            for (IPAddress ipa : di.ip_addresses) {
                String ipid = Locator.UIDGen.getNextUID(di.ip_addresses.getClass());
                String selphyid = selectDevPhySQL(di.uid, "phya.phyid", ipa.if_id, ipa.if_vid);
                StringBuilder qd = new StringBuilder("insert into ip_address (ipid, if_id");
                StringBuilder qv = new StringBuilder("( '" + ipid + "', '" + ipa.if_id + "'");
                String qr = "insert into device_info__ip_address__physical_address (uid, ipid, phyid) values ('" + di.uid +
                        "', '" + ipid + "', (" + selphyid + "))";

                if (ipa.isSetIf_vid()) {
                    qd.append(", if_vid");
                    qv.append(", '" + ipa.if_vid + "'");
                }

                if (ipa.isSetIpv4()) {
                    qd.append(", ipv4");
                    qv.append(", '" + ipa.ipv4 + "'");
                }
                if (ipa.isSetIpv6()) {
                    qd.append(", ipv6");
                    qv.append(", " + ipa.ipv6 + "'");
                }

                if (ipa.isSetPurpose()) {
                    qd.append(", purpose");
                    qv.append(", '" + ipa.purpose + "'");
                }

                qd.append(")");
                qv.append(")");

                ipo.add(qd + " values " + qv);
                ipr.add(qr);
            }
        }
        sz = ipo.size();
        if (sz > 0) {
            res = new String[2][sz];
            for (int i = 0; i < sz; i++) {
                res[0][i] = ipo.get(i);
                res[1][i] = ipr.get(i);
            }
        }
        return res;
    }

    String insertDevToNetRelationSQL(DeviceInfo di, DeviceNetwork dnet) {
        String q = "insert into device_info__device_network (uid, netid) values ('" + di.uid + "', '" + dnet.netid + "')";
        return q;
    }

    String selectDeviceByManufactorSQL(DeviceInfo di, String getRes, PartyRole pr) {
        StringBuilder sb = null;
        String condition = " and";

        if (pr == null) {
            sb = new StringBuilder("select " + getRes + " from device_info ob where");
        } else {
            sb = new StringBuilder(selectTenantObjectSQL(getRes, "device_info", "uid", null, "DEVICE_READ", pr));
            sb.append(condition);
        }

        if (di.isSetManufacturer() && di.isSetSerial_number()) {
            sb.append(" ob.manufacturer = '" + di.manufacturer + "' and ob.serial_number = '" + di.serial_number + "'");
        } else if (di.isSetManufacturer() && di.isSetModel() && di.isSetHardware_id()) {
            sb.append(" ob.manufacturer = '" + di.manufacturer + "' and ob.model = '" + di.model + "' and ob.hardware_id = '" +
                    di.hardware_id + "'");
        }
        return sb.toString();
    }

    String selectPhySQL(DeviceInfo di, String getRes, PartyRole pr) {
        StringBuilder q = new StringBuilder("select " + getRes + " from physical_address ");
        boolean addOr = false;

        if (di.isSetPhys_identifiers()) {
            q.append(" where ");
            for (PhysAddr id : di.phys_identifiers) {
                if (id.isSetT3gpp_identifier()) {
                    if (addOr) {
                        q.append(" or ");
                    }
                    q.append(" (type = '" + phys_type[1] + "' and (IMEI = '" + id.t3gpp_identifier.IMEI + "'");
                    addOr = true;
                    if (id.t3gpp_identifier.isSetIMSI()) {
                        if (addOr) {
                            q.append(" or ");
                        }
                        q.append(" IMSI = '" + id.t3gpp_identifier.IMSI + "'))");
                        addOr = true;
                    } else {
                        q.append("))");
                    }
                }
                if (id.isSetMac_identifier()) {
                    if (addOr) {
                        q.append(" or ");
                    }
                    q.append(" (type = '" + phys_type[0] + "' and MAC = '" + id.mac_identifier.MAC + "')");
                    addOr = true;
                }
            }
        }
        return q.toString();
    }

    DeviceNetwork resultDeviceNetwork(ResultSet r) throws Exception {
        DeviceNetwork res = new DeviceNetwork();

        res.network_id = r.getString("network_id");
        res.plmn_id = r.getString("plmn_id");
        res.snssai_id = r.getString("snssai_id");
        res.netid = r.getString("netid");
        res.visible = r.getBoolean("admin_visibility");

        return res;
    }

    Streams resultStreams(ResultSet r) throws Exception {
        Streams res = new Streams();

        res.setStreamId(r.getString("streamid"));
        res.setUrl(r.getString("url"));
        res.setResolution(r.getString("resolution"));
        res.setCodec(r.getString("codec"));
        res.setProtcol(r.getString("protocol"));
        return res;
    }

    DeviceInfo resultDeviceInfo(ResultSet r) throws Exception {
        DeviceInfo res = null;

        res = new DeviceInfo();
        res.uid = r.getString("uid");
        res.name = r.getString("name");
        res.manufacturer = r.getString("manufacturer");
        res.model = r.getString("model");
        res.firmware_version = r.getString("firmware_version");
        res.serial_number = r.getString("serial_number");
        res.hardware_id = r.getString("hardware_id");
        res.visible = r.getBoolean("admin_visibility");

        return res;
    }

//    PhysAddr resultPhysAddr(ResultSet r) throws Exception {
//        PhysAddr res = new PhysAddr();
//        IPAddress res = new IPAddress();
//        res.ipi r.getString("uid");
//        res.name = r.getString("name");
//        res.manufacturer = r.getString("manufacturer");
//        res.model = r.getString("model");
//        res.firmware_version = r.getString("firmware_version");
//        res.serial_number = r.getString("serial_number");
//        res.hardware_id = r.getString("hardware_id");
//        res.visible = r.getBoolean("admin_visibility");
//
//        return res;
//    }
  
  /* PartyRole usePartyRole(Object[] extCxt, Privileges prefer) throws SensoraaSException {
    PartyRole res = null;
    PartyRole by = null;
    
	List<PartyRole> prl = Locator.AuthMgr.getController(extCxt, prefer);
	if (prl == null || prl.size() == 0) {
	  by = (PartyRole)extCxt[ExtendedContext.PARTYROLE];
	} else if (prl != null) {
	  if (prl.size() == 1) {
		by = (PartyRole)extCxt[ExtendedContext.PARTYROLE];  
	  } else if (prl.size() == 2) {
		if (prl.get(0).primaryContact.contactid.equals(prl.get(1).primaryContact.contactid)) {
		  // top role and lower role have same contact so use high level role as "owner"
		  by = (PartyRole)extCxt[ExtendedContext.PARTYROLE];
		} else {
		  // otherwise use over-riding role
		  by = prl.get(1);
		}
	  } else {
		// throw exception has have ambiguity of owner
		throw new SensoraaSException(SensoraaSErrorNos.AMBIGUOUS_CONTROLLER,
		                  new String("Multiple candidate 'Controllers', unable to resolve abiguity."), SensoraaSErrorLevels.ERR);
	  }
	}
	if (by != null) {
	  res = by;
	}
    return res;
  } */

    public NetworkDevices insertDeviceNetwork(DeviceNetwork dnet, Object[] extCxt) throws SensoraaSException {
        NetworkDevices res = null;
        PartyRole by = usePartyRole(extCxt, Privileges.NETWORK_CREATE);
        res = insertDeviceNetwork(dnet, by);
        return res;
    }

    public NetworkDevices insertDeviceNetwork(DeviceNetwork dnet, PartyRole by) throws SensoraaSException {
        NetworkDevices res = null;
        int added = 0;
        boolean throwEx = false;
        String exString = null;
        SensoraaSErrorNos err = SensoraaSErrorNos.findByValue(0);
        int j = 0;
        int cnt = 0;

        String[] q = selectDeviceNetworkSQL(dnet, "count(ob.*)", by);
        if (connect()) {
            try (Statement s = conn.dbc.createStatement();
                 ResultSet r = s.executeQuery(q[j])) {
                cnt = resultCount(r);

                if (cnt != 0) {
                    if (cnt > 1) {
                        System.out.println("ERR>> DevicePool: insertDeviceNetwork - multiple instances of same networks: '" +
                                NetworkDevices.genKey(dnet) + "'.");
                    }
                } else {

                    try {
                        dnet.netid = Locator.UIDGen.getNextUID(NetworkDevices.class);
                        String[] iqs = insertDeviceNetworkSQL(dnet, by);
                        j = 0;
                        int havePV = 0;

                        if (iqs.length == 3) {
                            try (ResultSet uc = s.executeQuery(iqs[j++])) {
                                havePV = resultCount(uc);
                                if (havePV == 0) {
                                    throwEx = true;
                                    err = SensoraaSErrorNos.UNAUTHOURISED_OPERATION;
                                    exString = new String("Role does not have create network privileges: '" + by.name + "'.");
                                }
                            } catch (Exception eeex) {
                                throwEx = true;
                                err = SensoraaSErrorNos.UNAUTHOURISED_OPERATION;
                                exString = new String("Role does not have create network privileges: '" + by.name + "'.");
                            }
                        }

                        if (!throwEx) {
                            conn.dbc.setAutoCommit(false);

                            added = s.executeUpdate(iqs[j++]);
                            if (iqs[j] != null) {
                                added = s.executeUpdate(iqs[j]);
                            }

                            conn.dbc.commit();
                            conn.dbc.setAutoCommit(true);
                            res = new NetworkDevices(dnet, Locator);
                        }
                    } catch (Exception eex) {
                        System.out.println(eex);
                        System.out.println("ERR>> DevicePool: insertDeviceNetwork - sql error inserting: '" +
                                NetworkDevices.genKey(dnet) + "'.");
                        try {
                            conn.dbc.rollback();
                            conn.dbc.setAutoCommit(true);
                        } catch (Exception eeex) {
                            System.out.println(eeex);
                        }
                    }
                }
            } catch (Exception ex) {
                System.out.println(ex);
                System.out.println("ERR>> DevicePool: insertDeviceNetwork - sql error inserting: '" +
                        NetworkDevices.genKey(dnet) + "'.");

            }
            if (throwEx) {
                throw new SensoraaSException(err, exString, SensoraaSErrorLevels.ERR);
            }
        }
        return res;
    }

    public DeviceInfo updateDeviceInfo(DeviceInfo dev, List<Streams> streamsList, Object[] ctx) throws
            SensoraaSException {
        DeviceInfo res = null;

        int sz = -1;
        String q = null;
        int added = 0;
        int j = 0;
        int updated = 0;
        boolean throwEx = false;
        String exString = null;
        SensoraaSErrorNos err = SensoraaSErrorNos.findByValue(0);
        PartyRole pr = usePartyRole(ctx, Privileges.DEVICE_READ);

        if (connect()) {
            try (Statement s = conn.dbc.createStatement()) {

                q = updateDeviceByUIDSQL(dev);
                System.out.printf("%nDBG>> %s : updateDeviceInfo - Updating Device with Id: %s, Name: %s - SQL: %s%n", this.getClass().getSimpleName(), dev.getUid(), dev.getName(), q);
                conn.dbc.setAutoCommit(false);
                // Updating Device
                try {
                    updated = s.executeUpdate(q);
                } catch (Exception ex) {
                    throwEx = true;
                    System.out.println(ex);
                    System.out.println("ERR>> DevicePool: UpdateDeviceByUID - sql error '" + dev.uid + "'.");
                }

                if (updated > 0) {

                    // Updating IP Address

                    try {
                        // Inserting Streams
                        int havePV = 0;
                        for (Streams streams : streamsList) {
                            j = 0;
                            streams.setStreamId(Locator.UIDGen.getNextUID(Streams.class));
                            String[] query = insertStreamsSQL(dev, streams);
                            System.out.printf("%nDBG>> %s : Inserting Streams - Device with Id: %s, Name: %s - SQL: %s - %s - length: %d%n", this.getClass().getSimpleName(), dev.getUid(), dev.getName(), query[0], query[1], query.length);

                            if (query.length == 2) {
                                for (; j < 2; j++) {
                                    havePV = s.executeUpdate(query[j]);
                                    if (havePV == 0) {
                                        throwEx = true;
                                        err = SensoraaSErrorNos.UNAUTHOURISED_OPERATION;
                                        exString = new String("Role does not have create stream privileges: '" + pr.name + "'.");
                                        break;
                                    }
                                }
                            }
                        }

                        conn.dbc.commit();
                        conn.dbc.setAutoCommit(true);
                    } catch (Exception eeex) {
                        throwEx = true;
                        System.out.println(eeex);
                        try {
                            conn.dbc.rollback();
                        } catch (Exception eex) {
                            System.out.println(eex);
                        }
                        conn.dbc.setAutoCommit(true);
                    }

                    res = findDeviceByUID(dev.uid, "ip,pa,sc", null, ctx);

                } else {
                    System.out.println("Unable to update DeviceInfo for DeviceId: " + dev.uid + " name: " + dev.name);
                    throwEx = true;
                }
            } catch (Exception ex) {
                throwEx = true;
                System.out.println(ex);
                System.out.println("ERR>> DevicePool: UpdateDeviceInfo - sql error inserting dev: " + dev.name);

            }
            if (throwEx) {
                throw new SensoraaSException(err, exString, SensoraaSErrorLevels.ERR);
            }
        }
        return res;
    }

    public DeviceInfo insertDeviceInNetwork(DeviceInfo dev, DeviceNetwork dnet, Object[] extCxt) throws
            SensoraaSException {
        DeviceInfo res = null;
        int sz = -1;
        String q = null;
        int added = 0;
        int j = 0;
        boolean throwEx = false;
        String exString = null;
        SensoraaSErrorNos err = SensoraaSErrorNos.findByValue(0);

        PartyRole pr = usePartyRole(extCxt, Privileges.DEVICE_READ);

        if (connect()) {
            try (Statement s = conn.dbc.createStatement()) {
                q = selectDeviceByManufactorSQL(dev, "count(ob.*)", pr);

                try (ResultSet r = s.executeQuery(q)) {
                    sz = resultCount(r);
                } catch (Exception ex) {
                    System.out.println(ex);
                    System.out.println("ERR>> DevicePool: insertDeviceInNetwork - sql error select by dev/manfactorer: '" +
                            dev.manufacturer + "'.");
                }

                if (sz == 0) {
                    sz = -1;
                    q = selectPhySQL(dev, "count(*)", pr);

                    System.out.printf("%nDBG>> %s insertDeviceInNetwork - Add Device in Network for Select PhyQL: %s%n",this.getClass().getSimpleName(),q);

                    try (ResultSet r = s.executeQuery(q)) {
                        sz = resultCount(r);
                    } catch (Exception ex) {
                        System.out.println(ex);
                        System.out.println("ERR>> DevicePool: insertDeviceInNetwork - sql error select dev/phy: '" +
                                dev.getPhys_identifiersSize() + "'.");
                    }
                }
                System.out.printf("%nDBG>> %s insertDeviceInNetwork - Add Device in Network for Executed Count PhyQL: %s%n",this.getClass().getSimpleName(),sz);
                if (sz == 0) {

                    DeviceInfo di = new DeviceInfo();
                    dev.visible = di.visible;
                    dev.uid = Locator.UIDGen.getNextUID(DeviceInfo.class);

                    String[] insertDev = insertDeviceSQL(dev, pr);
                    int havePV = 0;

                    if (insertDev.length == 4) {
                        for (; j < 2; j++) {
                            try (ResultSet uc = s.executeQuery(insertDev[j])) {
                                havePV = resultCount(uc);
                                if (havePV == 0) {
                                    throwEx = true;
                                    err = SensoraaSErrorNos.UNAUTHOURISED_OPERATION;
                                    exString = new String("Role does not have create network privileges: '" + pr.name + "'.");
                                    break;
                                }else{
                                    System.out.printf("%nDBG>> %s insertDeviceInNetwork - Add Device in Network for Device Inserted: %s%n",this.getClass().getSimpleName(),havePV);
                                }
                            } catch (Exception eeex) {
                                System.out.println(eeex);
                                System.out.println("ERR>> DevicePool: insertDeviceInNetwork - sql error select : '" +
                                        dev.getPhys_identifiersSize() + "'.");
                                throwEx = true;
                                err = SensoraaSErrorNos.UNAUTHOURISED_OPERATION;
                                exString = new String("Role does not have create network privileges: '" + pr.name + "'.");
                                break;
                            }
                        }
                    }
                    System.out.printf("%nDBG>> %s insertDeviceInNetwork - Add Device in Network for throwEx value: %s%n",this.getClass().getSimpleName(),throwEx);

                    if (!throwEx) {
                        try {
                            conn.dbc.setAutoCommit(false);

                            String insertNet = insertDevToNetRelationSQL(dev, dnet);
                            String[][] insertPhys = insertDevPhySQL(dev);
                            String[][] insertProf = insertDevProfileSQL(dev);
                            String[][] insertIP = insertDevIPSQL(dev);

                            added = s.executeUpdate(insertDev[j++]);
                            added = s.executeUpdate(insertDev[j++]);
                            added = s.executeUpdate(insertNet);
                            for (int i = 0; i < insertPhys[0].length; i++) {
                                added = s.executeUpdate(insertPhys[0][i]);
                                added = s.executeUpdate(insertPhys[1][i]);
                            }
                            for (int i = 0; i < insertProf[0].length; i++) {
                                added = s.executeUpdate(insertProf[0][i]);
                                added = s.executeUpdate(insertProf[1][i]);
                            }
                            for (int i = 0; i < insertIP[0].length; i++) {
                                added = s.executeUpdate(insertIP[0][i]);
                                added = s.executeUpdate(insertIP[1][i]);
                            }
                            System.out.printf("%nDBG>> %s insertDeviceInNetwork - Add Device in Network Added IPs: %s%n",this.getClass().getSimpleName(),dev);
                            res = dev;
                            conn.dbc.commit();
                            conn.dbc.setAutoCommit(true);
                        } catch (Exception eeex) {
                            System.out.println(eeex);
                            try {
                                conn.dbc.rollback();
                            } catch (Exception eex) {
                                System.out.println(eex);
                            }
                            conn.dbc.setAutoCommit(true);
                        }
                    }
                }
            } catch (Exception ex) {
                System.out.println(ex);
                System.out.println("ERR>> DevicePool: insertDeviceInNetwork - sql error inserting dev: '" +
                        dev.name + "' into '" + dnet.network_id + "'.");

            }
            if (throwEx) {
                throw new SensoraaSException(err, exString, SensoraaSErrorLevels.ERR);
            }
        }
        return res;
    }

    public NetworkDevices findNetworkDevices(DeviceNetwork dnet, Object[] extCxt) throws SensoraaSException {
        NetworkDevices res = null;
        PartyRole by = usePartyRole(extCxt, Privileges.NETWORK_READ);
        res = findNetworkDevices(dnet, by);
        return res;
    }

    public NetworkDevices findNetworkDevices(DeviceNetwork dnet, PartyRole pr) {
        NetworkDevices res = null;
        String[] qs = selectDeviceNetworkSQL(dnet, "ob.*", pr);
        List<NetworkDevices> rl = null;
        int i = 0;

        if (connect()) {
            try (Statement s = conn.dbc.createStatement()) {

                try (ResultSet r = s.executeQuery(qs[i])) {
                    while (r.next()) {
                        DeviceNetwork dn = resultDeviceNetwork(r);
                        if (dn != null) {
                            if (rl == null) {
                                rl = new LinkedList<>();
                            }
                            NetworkDevices nd = new NetworkDevices(dn, Locator);
                            rl.add(nd);
                        }
                    }

                    if (rl != null) {
                        if (rl.size() > 1) {
                            System.out.println("ERR>> DevicePool: findNetworkDevices - multiple instances of same networks: '" +
                                    NetworkDevices.genKey(dnet) + "'.");
                        } else {
                            res = rl.get(0);
                        }
                    }
                } catch (Exception ex) {
                    System.out.println("ERR>> DevicePool: findNetworkDevices - sql select: '" +
                            NetworkDevices.genKey(dnet) + "'.");
                }
            } catch (Exception eex) {
                System.out.println(eex);
                System.out.println("ERR>> DevicePool: findNetworkDevices - sql select: '" +
                        NetworkDevices.genKey(dnet) + "'.");
            }
        }
        return res;
    }

    public NetworkDevices findNetworkDevices(String uid, Object[] extCxt) throws SensoraaSException {
        NetworkDevices res = null;
        PartyRole by = usePartyRole(extCxt, Privileges.NETWORK_READ);
        String q = selectDeviceNetworkSQL("ob.*", uid, by);
        res = findNetworkDevicesByKey(q, uid);
        return res;
    }


    public NetworkDevices findNetworkDevices(PhysAddr padd, Object[] extCxt) throws SensoraaSException {
        NetworkDevices res = null;
        PartyRole by = usePartyRole(extCxt, Privileges.NETWORK_READ);
        String q = selectDeviceNetworkSQL("ob.*", padd, by);
        res = findNetworkDevicesByKey(q, DeviceProxy.phyKey(padd));
        return res;
    }

    public NetworkDevices findNetworkDevicesByKey(String q, String Key) {
        NetworkDevices res = null;
        List<NetworkDevices> rl = null;

        if (connect()) {
            try (Statement s = conn.dbc.createStatement();
                 ResultSet r = s.executeQuery(q)) {
                while (r.next()) {
                    DeviceNetwork dn = resultDeviceNetwork(r);
                    if (dn != null) {
                        if (rl == null) {
                            rl = new LinkedList<>();
                        }
                        NetworkDevices nd = new NetworkDevices(dn, Locator);
                        rl.add(nd);
                    }
                }

            } catch (Exception ex) {
                System.out.println(ex);
                System.out.println("ERR>> DevicePool: findNetworkDevicesByKey - sql select failed physaddr: '" +
                        Key + "'.");
            }

            if (rl != null) {
                if (rl.size() > 1) {
                    System.out.println("ERR>> DevicePool: findNetworkDevices - unsupported configuration, device on multiple networks");
                }
                res = rl.get(0);
            }
        }
        return res;
    }

    public DeviceInfo findDeviceByPhy(PhysAddr padd, String flags, List<Object> extra, Object[] extCxt) throws SensoraaSException {
        DeviceInfo res = null;
        PartyRole by = usePartyRole(extCxt, Privileges.DEVICE_READ);
        String qdi = selectDeviceByPhySQL(padd, by);

        System.out.printf("%nDBG>> FindDeviceByPhysAdd : Query :%s%n", qdi);

        String key = DeviceProxy.phyKey(padd);

        res = findDeviceByKey(qdi, key, flags, extra);
        return res;
    }

    public List<Streams> findStreamsByDevice(DeviceInfo deviceInfo) throws SensoraaSException {
        String qdi = selectStreamsByDeviceUIDSQL(deviceInfo);
        System.out.printf("%nDBG>> DevicePool: findStreamsByDevice - queries:  %s%n", qdi);
        List<Streams> streams = getStreamsByDeviceUID(qdi, deviceInfo.uid);

        if (Objects.isNull(streams)) {
            return Collections.emptyList();
        }
        return streams;
    }

    public DeviceInfo findDeviceByUID(String UID, String flags, List<Object> extra, Object[] extCxt) throws SensoraaSException {
        DeviceInfo res = null;
        PartyRole by = usePartyRole(extCxt, Privileges.NETWORK_READ);
        String qdi = selectDeviceByUIDSQL(UID, by);

        res = findDeviceByKey(qdi, UID, flags, extra);
        return res;
    }

  public DeviceInfo fillDeviceInfo(DeviceInfo tdi, String flags, String key, List<Object> extra) {
    DeviceInfo res = null;
    String qprof = null, qphy = null, qip = null, qpx = null;

    try (Statement s = conn.dbc.createStatement()) {
      if (tdi != null && flags.indexOf("pf") >= 0) {
        qprof = selectDevProfileSQL(tdi.uid);
        try (ResultSet r = s.executeQuery(qprof)) {
          tdi = resultDeviceAddProfile(r, tdi);
        } catch (Exception ex) {
          tdi = null;
          System.out.println(ex);
          System.out.println("ERR>> DevicePool: fillDeviceInfo - sql select failed, adding profiles Key: '" +
                            key + "'.");
        }
      }

      if (tdi != null && flags.indexOf("pa") >= 0) {
        qphy = selectDevPhySQL(tdi.uid, "phya.*", null, null);
        try (ResultSet r = s.executeQuery(qphy)) {
          tdi = resultDeviceAddPhysical(r, tdi);
        } catch (Exception eex) {
          tdi = null;
          System.out.println(eex);
          System.out.println("ERR>> DevicePool: fillDeviceInfo - sql select failed, adding phys Key: '" +
                            key + "'.");
        }
      }

      if (tdi != null && flags.indexOf("ip") >= 0) {
        qip = selectDevIPSQL(tdi.uid);
        try (ResultSet r = s.executeQuery(qip)) {
          tdi = resultDeviceAddIP(r, tdi);
        } catch (Exception eeex) {
          tdi = null;
          System.out.println(eeex);
          System.out.println("ERR>> DevicePool: fillDeviceInfo - sql select failed, adding ip Key: '" +
                            key + "'.");
        }
      }

      if (tdi != null && flags.indexOf("px") >= 0) {
        qpx = selectDevProxySQL(tdi.uid);
        try (ResultSet r = s.executeQuery(qpx)) {
          tdi = resultDeviceAddProxy(r, tdi);
        } catch (Exception eeeex) {
          tdi = null;
          System.out.println(eeeex);
          System.out.println("ERR>> DevicePool: fillDeviceInfo - sql select failed, adding proxy Key: '" +
                            key + "'.");
        }
      }

      boolean issx = tdi != null && flags.indexOf("sx") >= 0;
      if (tdi != null && (flags.indexOf("sc") >= 0 || issx)) {
        qpx = selectStreamsByDeviceUIDSQL(tdi);
        try (ResultSet r = s.executeQuery(qpx)) {
          tdi = resultDeviceAddSourceCharacteristics(r, tdi, issx, extra );
        } catch (Exception eeeex) {
          tdi = null;
          System.out.println(eeeex);
          System.out.println("ERR>> DevicePool: fillDeviceInfo - sql select failed, adding SourceCharacteristics Key: '" +
                            key + "'.");
        }
      }
      
      if (tdi != null && issx) {
    	Credentials devcred = Locator.DevCred.findCredentialsByDevice(tdi);
    	Object[] ex = null;
    	if (devcred != null && ! extra.isEmpty()) {
          for(int i =0; i< extra.size();i++){
              ex = (Object[])extra.get(i);
              ex[1] = new String(devcred.userId + ":" + devcred.password);
          }
    	} else {
    	  devcred = Locator.DevCred.findCredentialsByDeviceInSecurityGroup(tdi);
    	  if (devcred != null && ! extra.isEmpty()) {
              for(int i =0; i< extra.size();i++){
                  ex = (Object[])extra.get(i);
                  ex[1] = new String(devcred.userId + ":" + devcred.password);
              }
    	  }
    	}
      }

    } catch (Exception eeeeex) {
      tdi = null;
      System.out.println(eeeeex);
      System.out.println("ERR>> DevicePool: fillDeviceInfo - sql select failed, Key: '" +
                    key + "'.");
    }
    if (tdi != null) {
      res = tdi;
    } else {
      System.out.println("ERR>> DevicePool: findDeviceByKey - no device found: '" + key + "'.");
    }
    return res;
  }

    private List<Streams> getStreamsByDeviceUID(String query, String uid) {
        List<Streams> res = new ArrayList<>();

        if (connect()) {
            try (Statement s = conn.dbc.createStatement()) {
                try (ResultSet r = s.executeQuery(query)) {
                    while (r.next()) {
                        Streams streams = resultStreams(r);
                        res.add(streams);
                    }
                } catch (Exception eex) {
                    System.out.println(eex);
                    System.out.println("ERR>> DevicePool: getStreamsByDeviceUID - sql select failed Key: '" + uid + "'.");
                }
            } catch (Exception ex) {
                System.out.println(ex);
                System.out.println("ERR>> DevicePool: getStreamsByDeviceUID - Unable to open connection with DB sql select failed Key: '" + uid + "'.");
            }
        }
        return res;
    }

  public DeviceInfo findDeviceByKey(String qdi, String key, String flags, List<Object> extra) {
    DeviceInfo res = null, tdi = null;
    String qprof = null, qphy = null, qip = null;

    if (connect()) {
      try (Statement s = conn.dbc.createStatement()) {

        try (ResultSet r = s.executeQuery(qdi)) {
          r.next();
          tdi = resultDeviceInfo(r);

        } catch (Exception eex) {
          tdi = null;
          System.out.println(eex);
          System.out.println("ERR>> DevicePool: findDeviceByKey - sql select failed Key: '" +
                            key + "'.");
        }

        if (tdi != null) {
          tdi = fillDeviceInfo(tdi, flags, key, extra);
          res = tdi;
        }

      } catch (Exception ex) {
        System.out.println(ex);
        System.out.println("ERR>> DevicePool: findDeviceByKey - sql select failed Key: '" +
                        key + "'.");
      }
    }
    return res;
  }

  public List<DeviceInfo> findDevices(DeviceProfile devtype, DeviceLocation in_location,
                                      DeviceNetwork in_network, Object[] extCxt) throws SensoraaSException {
    List<DeviceInfo> res = null;
    PartyRole pr = usePartyRole(extCxt, Privileges.DEVICE_READ);

//    String q = selectDevicesSQL(devtype, in_location, in_network, pr);
    String q = selectDevicesSQLTemp(devtype,pr);
    DeviceInfo tdi = null;

    if (connect()) {
      try (Statement s = conn.dbc.createStatement()) {

        try (ResultSet r = s.executeQuery(q)) {
          while (r.next()) {
            tdi = resultDeviceInfo(r);
            if (res == null) {
              res = new ArrayList<>();
            }
            tdi = fillDeviceInfo(tdi, "pf,pa,ip,sc", tdi.uid, null);
            if (tdi == null) {
              res = null;
              break;
            }
            res.add(tdi);
          }
        } catch (Exception eex) {
          tdi = null;
          System.out.println(eex);
          System.out.println("ERR>> DevicePool: findDevices - sql select failed.");
        }

      } catch (Exception ex) {
        System.out.println(ex);
        System.out.println("ERR>> DevicePool: findDevices - sql select failed.");
      }
    }
    return res;
  }

    public List<DeviceNetwork> getDeviceNetworks(Object[] extCxt) throws SensoraaSException {
        List<DeviceNetwork> res = null;
        PartyRole by = usePartyRole(extCxt, Privileges.NETWORK_READ);
        String[] qs = selectDeviceNetworksSQL(by);
        DeviceNetwork tdn = null;

        if (connect()) {
            try (Statement s = conn.dbc.createStatement()) {

                for (int i = 0; i < qs.length; i++) {
                    try (ResultSet r = s.executeQuery(qs[i])) {
                        while (r.next()) {
                            tdn = resultDeviceNetwork(r);
                            if (res == null) {
                                res = new ArrayList<>();
                            }
                            res.add(tdn);
                        }
                    } catch (Exception eex) {
                        tdn = null;
                        System.out.println(eex);
                        System.out.println("ERR>> DevicePool: getDeviceNetworks - sql select failed.");
                    }
                    if (res != null) {
                        break;
                    }
                }
            } catch (Exception ex) {
                System.out.println(ex);
                System.out.println("ERR>> DevicePool: getDeviceNetworks - sql select failed.");
            }
        }
        return res;
    }

    DeviceInfo resultDeviceAddPhysical(ResultSet r, DeviceInfo tdi) throws Exception {
        DeviceInfo res = null;
        ArrayList<PhysAddr> paList = new ArrayList<>();
        PhysAddr pa = null;
        boolean throwEx = false;
        ;
        String exString = null;

        while (r.next()) {

            pa = new PhysAddr();

            pa.if_id = r.getString("if_id");
            if (r.wasNull()) {
                exString = new String("DB Mapping Eror: Physical Address null value 'if_id', dev is: '" +
                        tdi.uid + "'.");
                throwEx = true;
            } else {
                String type = r.getString("type");
                if (r.wasNull()) {
                    exString = new String("DB Mapping Eror: Physical Address null value 'type', dev is: '" +
                            tdi.uid + "'.");
                    throwEx = true;
                    break;
                } else {
                    if (type.equals(phys_type[0])) {
                        pa.mac_identifier = new MACDev();
                        pa.mac_identifier.MAC = r.getString("MAC");
                        if (r.wasNull()) {
                            exString = new String("DB Mapping Eror: Physical Address null value 'MAC', dev is: '" +
                                    tdi.uid + "'.");
                            throwEx = true;
                            break;
                        }
                    } else if (type.equals(phys_type[1])) {
                        pa.t3gpp_identifier = new T3GPPDev();
                        pa.t3gpp_identifier.IMEI = r.getString("IMEI");
                        if (r.wasNull()) {
                            exString = new String("DB Mapping Eror: Physical Address null value 'IMEI', dev is: '" +
                                    tdi.uid + "'.");
                            throwEx = true;
                            break;
                        }
                        pa.t3gpp_identifier.IMSI = r.getString("IMSI");
                    } else {
                        exString = new String("DB Mapping Eror: Physical Address unknown phy_type '" + type +
                                "', dev is: '" + tdi.uid + "'.");
                        throwEx = true;
                        break;
                    }
                }
            }
            pa.if_vid = r.getString("if_vid");
            pa.token = r.getString("token");
            paList.add(pa);
        }

        if (throwEx) {
            throw new SensoraaSException(SensoraaSErrorNos.DB_MAPPING_FAILED,
                    exString, SensoraaSErrorLevels.ERR);
        }
        if (paList != null) {
            tdi.phys_identifiers = paList;
            res = tdi;
        }
        return res;
    }

    DeviceInfo resultDeviceAddProfile(ResultSet r, DeviceInfo tdi) throws Exception {
        DeviceInfo res = null;
        DeviceProfile dp = null;

        while (r.next()) {

            if (dp == null) {
                dp = new DeviceProfile();
            }

            String onv = r.getString("onvif");
            if (r.wasNull()) {
                String ft = r.getString("feature");
                if (r.wasNull()) {
                    String exString = new String("DB Mapping Eror: DeviceProfile null values record, dev is: '" +
                            tdi.uid + "'.");
                    throw new SensoraaSException(SensoraaSErrorNos.DB_MAPPING_FAILED,
                            exString, SensoraaSErrorLevels.ERR);
                } else {
                    dp.addToFeatures(FeatureSets.valueOf(ft));
                }
            } else {
                dp.addToOnvif_profiles(OnvifProfiles.valueOf(onv));
            }
        }
        if (dp != null) {
            tdi.profile = dp;
        }
        res = tdi;
        return res;
    }

    DeviceInfo resultDeviceAddProxy(ResultSet r, DeviceInfo tdi) throws Exception {
        boolean throwEx = false;
        String exString = null;
        DeviceInfo res = null;
        ProxyRef pr = null;
        List<ProxyRef> prl = null;

        while (r.next()) {

            if (prl == null) {
                prl = new LinkedList<>();
            }

            String uid = r.getString("uid");
            if (r.wasNull()) {
                exString = new String("DB Mapping Eror: DeviceProxy null uid, dev is: '" +
                        tdi.uid + "'.");
                throwEx = true;
                break;
            } else {
                String ifid = r.getString("if_id");
                if (r.wasNull()) {
                    exString = new String("DB Mapping Eror: DeviceProxy null if_id record, dev is: '" +
                            tdi.uid + "'.");
                    throwEx = true;
                    break;
                } else {
                    String forid = r.getString("for_id");
                    if (r.wasNull()) {
                        exString = new String("DB Mapping Eror: DeviceProxy null for_id record, dev is: '" +
                                tdi.uid + "'.");
                        throwEx = true;
                        break;
                    } else {
                        pr = new ProxyRef();
                        pr.uid = uid;
                        pr.if_id = ifid;
                        pr.if_vid = r.getString("if_vid");
                        pr.for_id = forid;
                        pr.for_vid = r.getString("for_vid");
                        prl.add(pr);
                    }
                }
            }
        }
        if (throwEx) {
            throw new SensoraaSException(SensoraaSErrorNos.DB_MAPPING_FAILED,
                    exString, SensoraaSErrorLevels.ERR);
        }
        if (prl != null) {
            tdi.proxies = prl;
        }
        res = tdi;
        return res;
    }

    DeviceInfo resultDeviceAddIP(ResultSet r, DeviceInfo tdi) throws Exception {
        DeviceInfo res = null;
        ArrayList<IPAddress> ipList = new ArrayList<>();
        IPAddress dip = null;

        while (r.next()) {

            dip = new IPAddress();

            String purpose = r.getString("purpose");
            if (r.wasNull()) {
                String exString = new String("DB Mapping Eror: IPAddress null value 'purpose', dev is: '" +
                        tdi.uid + "'.");
                throw new SensoraaSException(SensoraaSErrorNos.DB_MAPPING_FAILED,
                        exString, SensoraaSErrorLevels.ERR);
            } else {
                dip.purpose = purpose;

                String ifid = r.getString("if_id");
                if (r.wasNull()) {
                    String exString = new String("DB Mapping Eror: DeviceProfile null value 'if_id', dev is: '" +
                            tdi.uid + "'.");
                    throw new SensoraaSException(SensoraaSErrorNos.DB_MAPPING_FAILED,
                            exString, SensoraaSErrorLevels.ERR);
                } else {
                    dip.if_id = ifid;
                    dip.if_vid = r.getString("if_vid");
                    dip.ipv4 = r.getString("ipv4");
                    dip.ipv6 = r.getString("ipv6");
                    ipList.add(dip);
                }
            }
        }
        tdi.ip_addresses = ipList;
        res = tdi;
        return res;
    }

    public int updateDeviceIPAddress(DeviceInfo di, PhysAddr pha, IPAddress ipa) {
        int res = 0;
        int updated = 0;
        String uq = updateDeviceIPSQL(di, pha, ipa);

        if (uq != null && connect()) {
            try (Statement s = conn.dbc.createStatement()) {

                updated = s.executeUpdate(uq);

                res = updated;

            } catch (Exception ex) {
                System.out.println(ex);
                System.out.println("ERR>> DevicePool: updateDeviceIPAddress - sql error updating IP , for: '" +
                        di.uid + "' to '" + ipa.ipv4 + "'.");
            }
        }
        return res;
    }

    public int updateDevicePhysicalAddress(DeviceInfo di, PhysAddr pha) {
        int res = 0;
        int updated = 0;
        String uq = updateDevicePhysicalAddressSQL(di, pha);

        if (uq != null && connect()) {
            try (Statement s = conn.dbc.createStatement()) {

                updated = s.executeUpdate(uq);

                res = updated;

            } catch (Exception ex) {
                System.out.println(ex);
                System.out.println("ERR>> DevicePool: updateDevicePhysicalAddress - sql error updating IMSI , for: '" +
                        di.uid + "for IMEI: '" + (pha.isSetT3gpp_identifier() ? pha.t3gpp_identifier.getIMEI() : null) + "' to '" + (pha.isSetT3gpp_identifier() ? pha.t3gpp_identifier.getIMSI() : null) + "'.");
            }
        }
        return res;
    }

  DeviceInfo resultDeviceAddSourceCharacteristics(ResultSet r, DeviceInfo tdi, boolean sx, List<Object> extra) throws Exception {
    DeviceInfo res = null;
    ArrayList<SourceCharacteristics> scList = new ArrayList<>();
    SourceCharacteristics dsc = null;

    while (r.next()) {

      dsc = new SourceCharacteristics();
      dsc.type = SourceType.Stream;
      dsc.match = Hint.Strict;
      
      String vf = r.getString("resolution");
      if (r != null) {

        dsc.hvratequal = vf;
        
    	switch(vf) {
          case "720x480": dsc.format = VideoFormat.V_NTSC;
        		          break;
          case "720x576": dsc.format = VideoFormat.V_PAL;
        		          break;
          case "352x240": dsc.format = VideoFormat.V_QNTSC;
        		          break;
          case "352x288": dsc.format = VideoFormat.V_QPAL;
                          break;
          /* case "640x480": dsc.format = VideoFormat.V_SNTSC;
                          break; */
          case "768x576": dsc.format = VideoFormat.V_SPAL;
                          break;
          /* case "352x240": dsc.format = VideoFormat.V_FILM;
        		          break; */
          /* case "352x240": dsc.format = VideoFormat.V_NTSC_FILM;
        		          break;*/
          case "128x96": dsc.format = VideoFormat.V_SQCIF;
        		         break;
          case "176x144": dsc.format = VideoFormat.V_QCIF;
        		          break;
          /* case "352x288": dsc.format = VideoFormat.V_CIF;
        		             break */
          case "704x576": dsc.format = VideoFormat.V_4CIF;
        		          break;
          case "1408x1152": dsc.format = VideoFormat.V_16CIF;
        		            break;
          case "160x120": dsc.format = VideoFormat.V_QQVGA;
        		          break;
          case "320x240": dsc.format = VideoFormat.V_QVGA;
        		          break;
          case "640x480": dsc.format = VideoFormat.V_VGA;
                          break; 
          case "800x600": dsc.format = VideoFormat.V_SVGA;
        		          break;
          case "1024x768": dsc.format = VideoFormat.V_XGA;
        		           break;
          case "1600x1200": dsc.format = VideoFormat.V_UXGA;
        		            break;
          case "2048x1536": dsc.format = VideoFormat.V_QXGA;
        		            break;
          case "1280x1024": dsc.format = VideoFormat.V_SXGA;
        		            break;
          case "2560x2048": dsc.format = VideoFormat.V_QSXGA;
        		            break;
          case "5120x4096": dsc.format = VideoFormat.V_HSXGA;
        		            break;
          /* case "852x480": dsc.format = VideoFormat.V_WVGA;
        		          break; */
          case "1366x768": dsc.format = VideoFormat.V_WXGA;
        		           break;
          case "1600x1024": dsc.format = VideoFormat.V_WSXGA;
        		            break;
          case "1920x1200": dsc.format = VideoFormat.V_WUXGA;
        		            break;
          case "2560x1600": dsc.format = VideoFormat.V_WOXGA;
        		            break;
          case "3200x2048": dsc.format = VideoFormat.V_WQSXGA;
        		            break;
          case "3840x2400": dsc.format = VideoFormat.V_WQUXGA;
        		            break;
          case "6400x4096": dsc.format = VideoFormat.V_WHSXGA;
        		            break;
          case "7680x4800": dsc.format = VideoFormat.V_WHUXGA;
        		            break;
          case "320x200": dsc.format = VideoFormat.V_CGA;
        		          break;
          case "640x350": dsc.format = VideoFormat.V_EGA;
        		          break;
          case "852x480": dsc.format = VideoFormat.V_HD480;
        		          break;
          case "1280x720": dsc.format = VideoFormat.V_HD720;
        		           break;
          case "1280x720i": dsc.format = VideoFormat.V_HD720i;
        		            break;
          case "1920x1080": dsc.format = VideoFormat.V_HD1080;
        		            break;
          case "1920x1080i": dsc.format = VideoFormat.V_HD1080i;
        		             break;
          case "2048x1080": dsc.format = VideoFormat.V_2K;
        		            break;
          case "1998x1080": dsc.format = VideoFormat.V_2KFLAT;
        		            break;
          case "2048x858": dsc.format = VideoFormat.V_2KSCOPE;
        		           break;
          case "4096x2160": dsc.format = VideoFormat.V_4K;
        		            break;
          case "3996x2160": dsc.format = VideoFormat.V_4KFLAT;
        		            break;
          case "4096x1716": dsc.format = VideoFormat.V_4KSCOPE;
        		            break;
          case "640x360": dsc.format = VideoFormat.V_NHD;
        		          break;
          case "240x160": dsc.format = VideoFormat.V_HQVGA;
        		          break;
          case "400x240": dsc.format = VideoFormat.V_WQVGA;
        		          break;
          case "432x240": dsc.format = VideoFormat.V_FWQVGA;
        		          break;
          case "480x320": dsc.format = VideoFormat.V_HVGA;
        		          break;
          case "960x540": dsc.format = VideoFormat.V_QHD;
        		          break;
          /* case "2048x1080": dsc.format = VideoFormat.V_2KDCI;
        		            break; */
          /* case "4096x2160": dsc.format = VideoFormat.V_4KDCI;
        		            break; */
          case "3840x2160": dsc.format = VideoFormat.V_UHD2160;
        		            break;
          case "7680x4320": dsc.format = VideoFormat.V_UHD4320;
        		            break;
    	  default: dsc.format = VideoFormat.V_OTHER;
    	}
      }
      
      dsc.codec = r.getString("codec");
      dsc.protocol = r.getString("protocol");
      
      if (sx) {
        Object[] ex = new Object[2];
        ex[0] = r.getString("url");
        extra.add(ex);
      }
      scList.add(dsc);
    }
    tdi.generates = scList;
    res = tdi;
    return res;
  }

    public int deleteDeviceProxy(DeviceInfo di, ProxyRef pr) {
        int res = 0;
        String[] dq = deleteDeviceProxySQL(di, pr);
        int deleted = 0;

        if (dq != null && connect()) {
            try (Statement s = conn.dbc.createStatement()) {
                conn.dbc.setAutoCommit(false);

                deleted = s.executeUpdate(dq[0]);
                deleted = s.executeUpdate(dq[1]);

                conn.dbc.commit();
                conn.dbc.setAutoCommit(true);

                res = deleted;

            } catch (Exception ex) {
                System.out.println(ex);
                System.out.println("ERR>> DevicePool: deleteDeviceProxy - sql error deleting Proxy, from: '" +
                        di.uid + "' to '" + pr.uid + "'.");
                try {
                    conn.dbc.rollback();
                } catch (Exception eex) {
                    System.out.println(eex);
                }
            }
        }
        return res;
    }

    public int insertDeviceProxy(DeviceInfo di, ProxyRef pr) {
        int res = 0;
        int added = 0;
        String pxid = Locator.UIDGen.getNextUID(pr.getClass());
        String[] iq = insertDeviceProxySQL(di, pr, pxid);

        if (iq != null && connect()) {
            try (Statement s = conn.dbc.createStatement()) {
                conn.dbc.setAutoCommit(false);

                added = s.executeUpdate(iq[0]);
                added = s.executeUpdate(iq[1]);

                conn.dbc.commit();
                conn.dbc.setAutoCommit(true);

                res = added;

            } catch (Exception ex) {
                System.out.println(ex);
                System.out.println("ERR>> DevicePool: insertDeviceProxy - sql error inserting Proxy, from: '" +
                        di.uid + "' to '" + pr.uid + "'.");
                try {
                    conn.dbc.rollback();
                } catch (Exception eex) {
                    System.out.println(eex);
                }
            }
        }
        return res;
    }

    public List<DumpDevices> fillDumpDevicesList(Object[] extCxt) throws SensoraaSException {
        List<DumpDevices> res = null;
        DumpDevices dumpDev = null;
        PartyRole by = usePartyRole(extCxt, Privileges.ALL);
        String[] qs = selectDeviceNetworksSQL(by);
        DeviceNetwork tdn = null;
        List<DeviceInfo> ldi = null;

        if (connect()) {
            try (Statement s = conn.dbc.createStatement()) {
                for (int i = 0; i < qs.length; i++) {
                    try (ResultSet r = s.executeQuery(qs[i])) {
                        while (r.next()) {
                            tdn = resultDeviceNetwork(r);
                            if (tdn != null) {
                                if (res == null) {
                                    res = new ArrayList<>();
                                }
                                ldi = findDevices(null, null, tdn, extCxt);
                                if (ldi != null) {
                                    dumpDev = new DumpDevices(tdn, ldi);
                                    res.add(dumpDev);
                                }
                            }
                        }
                    } catch (Exception eex) {
                        tdn = null;
                        System.out.println(eex);
                        System.out.println("ERR>> DevicePool: fillDumpDeviceList - sql select failed.");
                    }
                    if (res != null) {
                        break;
                    }
                }
            } catch (Exception ex) {
                System.out.println(ex);
                System.out.println("ERR>> DevicePool: getFillDumpDevicesList - sql select failed.");
            }
        }
        return res;
    }
}
