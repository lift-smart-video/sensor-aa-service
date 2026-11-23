// SPDX-FileCopyrightText: 2026 Ericsson AB
//
// SPDX-License-Identifier: MIT

package sensoraas_api.dtos;

/* import lombok.*;

@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor */
public class BaseSubDetails {

    public String imsi;
    public String imei;
    public String sim;
    public String msisdn;
    public String ipv4A;
    public String ipv6A;
    public String apn;
    public String state;
    public String ipAddress;
    public String maskedIMEI;
}
