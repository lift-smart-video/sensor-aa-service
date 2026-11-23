// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

package sensoraas_api.core.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.reflect.TypeToken;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import fence.util.ConfigurationData;
import org.apache.http.HttpStatus;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.impl.conn.PoolingHttpClientConnectionManager;
import org.apache.http.util.EntityUtils;
import sensoraas_api.api.DeviceInfo;
import sensoraas_api.api.PhysAddr;
import sensoraas_api.dtos.BaseSubDetails;
import sensoraas_api.handler.ep5g.ImsiResponse;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

public class EP5GIntegrationLayer implements ExternalCallClient {
    ConfigurationData conf = null;

    Gson gson = new GsonBuilder().create();

    static PoolingHttpClientConnectionManager poolingConnManager = new PoolingHttpClientConnectionManager();

    static {
        poolingConnManager = new PoolingHttpClientConnectionManager();
        poolingConnManager.setDefaultMaxPerRoute(200);
        poolingConnManager.setMaxTotal(100);
        poolingConnManager.setDefaultMaxPerRoute(20);
    }


    public EP5GIntegrationLayer(ConfigurationData cd, String defaultNetwork) {
        this.conf = cd;
    }

    @Override
    public String notifyNetworkMonitor(String monitor, DeviceInfo dv, PhysAddr pa) {
        return null;
    }

    /**
     * LIST IMSIs API CALL for EP5G
     *
     * @param subscriber
     * @param imei
     * @return IMSIResponse object
     */
    @Override
    public BaseSubDetails getDevSubDetailsBySubscriberId(String subscriber, String imei) {

        String host = conf.getItem(subscriber, "host");
        String port = conf.getItem(subscriber, "port");
        String ssl = conf.getItem(subscriber, "ssl");
        String contextPath = conf.getItem(subscriber, "base-context-path");
        String apiKey = conf.getItem(subscriber, "x-api-key");
        String apiEP = conf.getItem(subscriber, "list-imsi");
        String organizationName = conf.getItem(subscriber, "organizationName");
        String siteName = conf.getItem(subscriber, "siteName");




        StringBuilder reqStr = new StringBuilder(prepareEP5GRequestURL(host, port, contextPath, apiEP, ssl, organizationName, siteName, null));

        BaseSubDetails subDetails = null;

        try (CloseableHttpClient httpClient = HttpClients.custom()
//                .setConnectionManager(poolingConnManager)
                .build()) {
            HttpGet httpGet = new HttpGet(reqStr.toString());
            httpGet.addHeader("content-type", "application/json");
            httpGet.addHeader("X-Api-Key", apiKey);
            CloseableHttpResponse response = httpClient.execute(httpGet);

            int statusCode = response.getStatusLine().getStatusCode();

            if (statusCode == HttpStatus.SC_OK) {
                String result = EntityUtils.toString(response.getEntity());

                List<ImsiResponse> imsiResponseList = gson.fromJson(result, new TypeToken<List<ImsiResponse>>() {
                }.getType());
                List<ImsiResponse> filteredList = imsiResponseList.stream().filter(e -> e.getImei().equals(imei)).collect(Collectors.toList());

                ImsiResponse imsiResponse = filteredList.get(0);

                String resIMSI = null, resMSISDN = null, resSIM = null, resIMEI = null,
                        resIPV4A = null, resIPV6A = null, resAPN = null, resIPAddress = null;
                JsonNode jo = new ObjectMapper().readTree(gson.toJson(imsiResponse));
                if (jo != null) {

                    JsonNode jp = jo.get("imsi");
                    if (jp != null)
                        resIMSI = jp.textValue();

                    jp = jo.get("msisdn");
                    if (jp != null)
                        resMSISDN = jp.textValue();

                    jp = jo.get("imei");
                    if (jp != null)
                        resIMEI = jp.textValue();

                    jp = jo.get("sim");
                    if (jp != null)
                        resSIM = jp.textValue();

                    jp = jo.get("ipAddress");
                    if (jp != null)
                        resIPAddress = jp.textValue();

                    jp = jo.get("ipv4");
                    if (jp != null)
                        resIPV4A = jp.textValue();
                    else
                        resIPV4A = resIPAddress;

                    jp = jo.get("ipv6");
                    if (jp != null)
                        resIPV6A = jp.textValue();
                    else
                        resIPV6A = resIPAddress;

                    jp = jo.get("apn");
                    if (jp != null)
                        resAPN = jp.textValue();

                    if (resIPAddress != null)
                        resIPAddress = resIPV4A != null ? resIPV4A : resIPV6A;

                    subDetails = new BaseSubDetails();
                    subDetails.imei = resIMEI;
                    subDetails.imsi = resIMSI;
                    subDetails.msisdn = resMSISDN;
                    subDetails.sim = resSIM;
                    subDetails.ipv4A = resIPV4A;
                    subDetails.ipv6A = resIPV6A;
                    subDetails.apn = resAPN;
                    subDetails.ipAddress = resIPAddress;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return subDetails;
    }

    /**
     * Get Details by IMSI
     *
     * @param monitor
     * @param imsi
     * @return IMSIResponse object
     */
    @Override
    public BaseSubDetails getDevSubDetailsByMonitorId(String monitor, String imsi) {

        String host = conf.getItem(monitor, "host");
        String port = conf.getItem(monitor, "port");
        String ssl = conf.getItem(monitor, "ssl");
        String contextPath = conf.getItem(monitor, "base-context-path");
        String apiKey = conf.getItem(monitor, "x-api-key");
        String apiEP = conf.getItem(monitor, "get-imsi");
        String organizationName = conf.getItem(monitor, "organizationName");
        String siteName = conf.getItem(monitor, "siteName");

        StringBuilder reqStr = new StringBuilder(prepareEP5GRequestURL(host, port, contextPath, apiEP, ssl, organizationName, siteName, imsi));

        BaseSubDetails subDetails = null;

        try (CloseableHttpClient httpClient = HttpClients.custom()
//                .setConnectionManager(poolingConnManager)
                .build()) {
            HttpGet httpGet = new HttpGet(reqStr.toString());
            httpGet.addHeader("content-type", "application/json");
            httpGet.addHeader("X-Api-Key", apiKey);
            CloseableHttpResponse response = httpClient.execute(httpGet);

            int statusCode = response.getStatusLine().getStatusCode();

            if (statusCode == HttpStatus.SC_OK) {

                String result = EntityUtils.toString(response.getEntity());

                String resIMSI = null;
                String resIMEI = null;
                String resIPAddress = null;
                String resMSISDN = null;
                String resSIM = null;
                String resIPV4A = null;
                String resIPV6A = null;
                String resAPN = null;

                JsonNode jo = new ObjectMapper().readTree(result);
                if (jo != null) {

                    JsonNode jp = jo.get("imsi");
                    if (jp != null)
                        resIMSI = jp.textValue();

                    jp = jo.get("msisdn");
                    if (jp != null)
                        resMSISDN = jp.textValue();

                    jp = jo.get("imei");
                    if (jp != null)
                        resIMEI = jp.textValue();

                    jp = jo.get("sim");
                    if (jp != null)
                        resSIM = jp.textValue();

                    jp = jo.get("ipAddress");
                    if (jp != null)
                        resIPAddress = jp.textValue();

                    jp = jo.get("ipv4");
                    if (jp != null)
                        resIPV4A = jp.textValue();
                    else
                        resIPV4A = resIPAddress;

                    jp = jo.get("ipv6");
                    if (jp != null)
                        resIPV6A = jp.textValue();
                    else
                        resIPV6A = resIPAddress;

                    jp = jo.get("apn");
                    if (jp != null)
                        resAPN = jp.textValue();

                    if (resIPAddress != null)
                        resIPAddress = resIPV4A != null ? resIPV4A : resIPV6A;


                    subDetails = new BaseSubDetails();
                    subDetails.imei = resIMEI;
                    subDetails.imsi =resIMSI;
                    subDetails.msisdn = resMSISDN;
                    subDetails.sim = resSIM;
                    subDetails.ipv4A = resIPV4A;
                    subDetails.ipv6A = resIPV6A;
                    subDetails.apn = resAPN;
                    subDetails.ipAddress = resIPAddress;

                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return subDetails;
    }

    String prepareEP5GRequestURL(String host, String port, String contextPath, String apiPath, String ssl, String organizationName, String siteName, String imsi) {
        StringBuilder reqStr = new StringBuilder();

        if (ssl != null && ssl.equals("yes"))
            reqStr.append("https://");
        else
            reqStr.append("http://");

        if (host != null)
            reqStr.append(host);
        else
            reqStr.append("localhost");

        if (port != null)
            reqStr.append(":").append(port);

        reqStr.append(contextPath);
        reqStr.append(apiPath);

        if (organizationName != null)
            reqStr = new StringBuilder(reqStr.toString().replace(":OrganizationName", organizationName));

        if (siteName != null)
            reqStr = new StringBuilder(reqStr.toString().replace(":SiteName", siteName));

        if (!Objects.isNull(imsi))
            return reqStr.toString().replace(":IMSI", imsi);
        else
            return reqStr.toString();

    }
}
