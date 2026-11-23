// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

package sensoraas_api.core.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import fence.util.ConfigurationData;
import org.apache.http.Header;
import org.apache.http.HttpHost;
import org.apache.http.HttpStatus;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.client.utils.URIBuilder;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClientBuilder;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.util.EntityUtils;
import sensoraas_api.api.DeviceInfo;
import sensoraas_api.api.PhysAddr;
import sensoraas_api.dtos.BaseSubDetails;

import java.net.URI;

public class Device3GPPSubscriptionDetails implements ExternalCallClient {
    ConfigurationData conf = null;

    public Device3GPPSubscriptionDetails(ConfigurationData cfd, String defaultNetwork) {
        conf = cfd;
    }

    String buildIMEI2IMSIReqString(String host, String port, String request, String ssl) {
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
            reqStr.append(":" + port);

        reqStr.append(request);

        return reqStr.toString();
    }

    @Override
    public BaseSubDetails getDevSubDetailsBySubscriberId(String subscriber, String imei) {
        String requestBy = conf.getItem(subscriber, "imei");

        BaseSubDetails res = getDevSubDetails(subscriber, requestBy, imei);

        if (res != null) {
            /* Patch IMEI as this might be masked */
            res.imei = imei;
            if (res.maskedIMEI != null && res.maskedIMEI.length() > 0) {
                if (res.maskedIMEI.equals(imei))
                    res.maskedIMEI = null;
            }
        }
        return res;
    }

    protected BaseSubDetails getDevSubDetailsByIMSI(String subscriber, String IMSI) {
        // String netKey = NetworkDevices.genKey(subscriber);
        String requestBy = conf.getItem(subscriber, "imsi");
        BaseSubDetails res = getDevSubDetails(subscriber, requestBy, IMSI);

        return res;
    }

    String buildGet3GPPIPReqString(String host, String port, String request, String ssl) {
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
            reqStr.append(":" + port);

        reqStr.append(request);

        return reqStr.toString();
    }

    @Override
    public BaseSubDetails getDevSubDetailsByMonitorId(String monitor, String requestBy) {
        BaseSubDetails subDetails = null;

        String host = conf.getItem(monitor, "host");
        String port = conf.getItem(monitor, "port");
        String ssl = conf.getItem(monitor, "ssl");
        String request = conf.getItem(monitor, "get-request");
        String proxy = conf.getItem(monitor, "proxy");
        String proxyport = conf.getItem(monitor, "proxy-port");

        StringBuilder reqStr = new StringBuilder(buildGet3GPPIPReqString(host, port, request, ssl));

        reqStr.append(requestBy);

        String reqURL = reqStr.toString();
        if (reqURL != null) {

            try {
                //Add the IMSI parameter, might be able to add it directly to the above url based on Mark's API
                URI uri = new URIBuilder(reqURL).build();

                HttpGet httpGet = new HttpGet(uri);

                // ((HttpRequestBase) httpGet).setURI(uri);
                CloseableHttpClient client = null;

                if (proxy != null && (!proxy.isBlank())) {
                    HttpHost httpProxy = new HttpHost(proxy, Integer.valueOf(proxyport), HttpHost.DEFAULT_SCHEME_NAME);
                    client = HttpClientBuilder.create().setProxy(httpProxy).build();
                } else {
                    client = HttpClients.createDefault();
                }

                CloseableHttpResponse response = client.execute(httpGet);

                int statusCode = response.getStatusLine().getStatusCode();

                if (statusCode == HttpStatus.SC_OK) {

                    String result = EntityUtils.toString(response.getEntity());

                    System.out.println(result);

                    //this is what im expecting the response for this specific request to look like:
                    // Result Sample: {"imsi":[{"imsi":240801000000012,"imei":350884580286870,"apn":"internet","ipv4":"10.97.112.132","session_time":370,"session_state":"IDLE(370s)"}],"total_records":1}
                    // Json imsi -> Array json -> Json results

                    String resIMSI = null, resMSISDN = null, resSIM = null, resIMEI = null,
                            resIPV4A = null, resIPV6A = null, resAPN = null;
                    JsonNode jo = new ObjectMapper().readTree(result);
                    // JsonArray ja = jo.getAsJsonArray("imsi");
                    if (jo != null) {

                        // jo = ja.get(0).getAsJsonObject();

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

                        jp = jo.get("ipv4");
                        if (jp != null)
                            resIPV4A = jp.textValue();

                        jp = jo.get("ipv6");
                        if (jp != null)
                            resIPV6A = jp.textValue();

                        jp = jo.get("apn");
                        if (jp != null)
                            resAPN = jp.textValue();

                        subDetails = new BaseSubDetails();

                        subDetails.imsi = resIMSI;
                        subDetails.sim = resSIM;
                        subDetails.msisdn = resMSISDN;
                        subDetails.maskedIMEI = resIMEI;
                        subDetails.ipv4A = resIPV4A;
                        subDetails.ipv6A = resIPV6A;
                        subDetails.apn = resAPN;
                    }
                }
                client.close();
                response.close();
            } catch (Exception e) {
                // TODO Auto-generated catch block
                e.printStackTrace();
            }
        }
        return subDetails;
    }

    private BaseSubDetails getDevSubDetails(String subscriber, String requestBy, String item) {
        BaseSubDetails subDetails = null;

        String host = conf.getItem(subscriber, "host");
        String port = conf.getItem(subscriber, "port");
        String ssl = conf.getItem(subscriber, "ssl");
        String request = conf.getItem(subscriber, "request");
        String proxy = conf.getItem(subscriber, "proxy");
        String proxyport = conf.getItem(subscriber, "proxy-port");

        StringBuilder reqStr = new StringBuilder(buildIMEI2IMSIReqString(host, port, request, ssl));

        reqStr.append(requestBy);

        String reqURL = reqStr.toString();
        if (reqURL != null) {

            try {
                //Add the IMEI parameter, might be able to add it directly to the above url based on Mark's API
                URI uri = new URIBuilder(reqURL + item).build();

                HttpGet httpGet = new HttpGet(uri);

                // ((HttpRequestBase) httpGet).setURI(uri);

                CloseableHttpClient client = null;

                if (proxy != null && (!proxy.isBlank())) {
                    HttpHost httpProxy = new HttpHost(proxy, Integer.valueOf(proxyport), HttpHost.DEFAULT_SCHEME_NAME);
                    client = HttpClientBuilder.create().setProxy(httpProxy).build();
                } else {
                    client = HttpClients.createDefault();
                }

                CloseableHttpResponse response = client.execute(httpGet);

                int statusCode = response.getStatusLine().getStatusCode();

                if (statusCode == HttpStatus.SC_OK) {

                    String result = EntityUtils.toString(response.getEntity());

                    System.out.println(result);

                    //this is what im expecting the response for this specific request to look like:
                    // Result Sample: {"imsi":[{"imsi":240801000000012,"imei":350884580286870,"apn":"internet","ipv4":"10.97.112.132","session_time":370,"session_state":"IDLE(370s)"}],"total_records":1}
                    // Json imsi -> Array json -> Json results

                    String resIMSI = null, resMSISDN = null, resSIM = null, resIMEI = null,
                            resIPV4A = null, resIPV6A = null, resAPN = null;

                    JsonNode je = new ObjectMapper().readTree(result);
                    if (je.isArray() && je.size() > 0) {
                        JsonNode jo = je.get(0);

                        // jo = ja.get(0).getAsJsonObject();
                        jo = jo.get("model");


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

                        jp = jo.get("ipv4");
                        if (jp != null)
                            resIPV4A = jp.textValue();

                        jp = jo.get("ipv6");
                        if (jp != null)
                            resIPV6A = jp.textValue();

                        jp = jo.get("apn");
                        if (jp != null)
                            resAPN = jp.textValue();

                        subDetails = new BaseSubDetails();

                        subDetails.imsi = resIMSI;
                        subDetails.sim = resSIM;
                        subDetails.msisdn = resMSISDN;
                        subDetails.maskedIMEI = resIMEI;
                        subDetails.ipv4A = resIPV4A;
                        subDetails.ipv6A = resIPV6A;
                        subDetails.apn = resAPN;
                    }
                }
                client.close();
                response.close();
            } catch (Exception e) {
                // TODO Auto-generated catch block
                e.printStackTrace();
            }
        }
        return subDetails;
    }

    String buildNewRequest(String ssl, String host, String port, String request, String op) {
        StringBuilder str = new StringBuilder();

        if (ssl != null && ssl.equals("yes")) {
            str.append("https://");

        } else {
            str.append("http://");
        }

        str.append(host + ":" + port + request + op);

        return str.toString();
    }


    @Override
    public String notifyNetworkMonitor(String Monitor, DeviceInfo dv, PhysAddr pa) {
        String res = null;
        String host = conf.getItem(Monitor, "host");
        String port = conf.getItem(Monitor, "port");
        String ssl = conf.getItem(Monitor, "ssl");
        String request = conf.getItem(Monitor, "new-request");
        String op = conf.getItem(Monitor, "new-op");
        String proxy = conf.getItem(Monitor, "proxy");
        String proxyport = conf.getItem(Monitor, "proxy-port");


        // String id = new String(dv.uid + "-" + pa.if_id);
        String reqURL = buildNewRequest(ssl, host, port, request, op);

        if (reqURL != null) {

            try {
                // Add Headers
                URI uri = new URIBuilder(reqURL).build();

                HttpPost httpPost = new HttpPost(uri);

                String json = new String("{ \"imsi\": \"" + pa.t3gpp_identifier.IMSI + "\","
                        + " \"description\": \"" + dv.hardware_id + "\"}");
                StringEntity entity = new StringEntity(json);
                httpPost.setEntity(entity);
                httpPost.setHeader("Accept", "application/json");
                httpPost.setHeader("Content-type", "application/json");

                CloseableHttpClient client = null;

                if (proxy != null && (!proxy.isBlank())) {
                    HttpHost httpProxy = new HttpHost(proxy, Integer.valueOf(proxyport), HttpHost.DEFAULT_SCHEME_NAME);
                    client = HttpClientBuilder.create().setProxy(httpProxy).build();
                } else {
                    client = HttpClients.createDefault();
                }

                CloseableHttpResponse response = client.execute(httpPost);

                int statusCode = response.getStatusLine().getStatusCode();

                if (statusCode == HttpStatus.SC_OK || statusCode == HttpStatus.SC_CREATED || statusCode == HttpStatus.SC_ACCEPTED) {

                    Header[] location = response.getHeaders("Location");
                    if (location != null && location.length == 1) {
                        System.out.println(location[0]);
                        String tmp = location[0].getValue();
                        res = tmp.substring(tmp.lastIndexOf('/') + 1);
                    }
                }
                client.close();
                response.close();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return res;
    }
}
