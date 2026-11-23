/*
 @what: sensoraas-uu-ui javascript UI for Lift / Deep Recognition PoC
         UI should provide:
           Load/Dump Inventory
           Show Inventory
           Whitelist / Blacklist Inventory

 @author: John Hartley / Bhanupriya B
*/

import * as ini from 'ini';
import * as fs from 'fs';
import * as thrift from 'thrift';
import * as ldcommon from '../gen-nodejs/sensoraas_common_v2_types.js';
import * as ldtypes from '../gen-nodejs/sensoraas_api_v2_types.js';
import * as ld from '../gen-nodejs/SensorAsAService.js';
import express from 'express';
import * as pages from './sensoraas-uu-pages.js';
// import bodyParser from 'body-parser';


// console.log('DBG>> express: ', expres);

const app = express();

app.use(express.urlencoded({extended:true}));

// use while have self signed certificates
process.env.NODE_TLS_REJECT_UNAUTHORIZED = "0";

const all = '0.0.0.0';
const local = '127.0.0.1';
let host = all;
let port = 8080;

const DEBUG = false;
const ERROR = true;

function logDBG() {
  if (DEBUG) {
    console.log.apply(console, arguments);
  } 
}

function logERR() {
  if (ERROR) {
    console.log.apply(console, arguments);
  } 
}

function isPromise(prom) {
  return prom != null && typeof prom.then === 'function';
}

// Read the command line and get .ini file
//   assumes command line: node this.js -c inifile.ini
let iniName = '/usr/local/etc/sensoraas-api.ini';
if (process.argv.length > 3 && process.argv[2] == '-c') {
  iniName = process.argv[3];
}

const conf = ini.parse(fs.readFileSync(iniName, 'utf-8'));
logDBG('DBG>> Config(', iniName, '): ', conf);

if (conf.ui.listen == "localhost") {
  host = local;
}
port = conf.ui.port;

const url = 'jms://' + conf.discovery.host;

let dvdata = {cxt: null, cxtPromise: null,
              networks: null, nwsPromise: null,
              forNet: null,
              devices: null, dvsPromise: null,
              onvif: null, onvPromise: null,
              visPromise: null,
              ferr: null, err: null,
              client: null,
              isPromise: isPromise };
                 
dvdata.ferr = function(err) { logERR("ERR>> LabDiscovery: ", err); dvdata.err = err; };

let thriftTransport = thrift.TBufferedTransport;
let thriftProtocol = thrift.TBinaryProtocol;
let ssl = false;
let connection = null;

if (conf.discovery.encode == 'json') {
  thriftProtocol = thrift.TJSONProtocol;
  console.log("INFO>> sensoraas-uu-ui : running with json protocol");
} else if (conf.discovery.encode == 'simple-json') {
  thriftProtocol.transport = thrift.TSimpleJSONProtocol;
  console.log("INFO>> sensoraas-uu-ui : running with simple json protocol");
} else {
  console.log("INFO>> sensoraas-uu-ui : running with default (binary) protocol");
}

console.log("DBG>> conf.discovery.ssl='",conf.discovery.ssl,"'.");

if (conf.discovery.ssl == true || conf.discovery.transport == 'https') {
  ssl = true;
  console.log("INFO>> sensoraas-uu-ui : ssl enabled");
}

if (conf.discovery.transport == 'http' || conf.discovery.transport == 'https') {

  connection = thrift.createHttpConnection(conf.discovery.host, conf.discovery.port,
    { transport: thrift.TBufferedTransport,
      protocol: thriftProtocol,
      path: '/api/v1/discover',
      headers: {"Connection": "close"},
      https: ssl});
  connection.on('error', dvdata.ferr);
  dvdata.client = thrift.createHttpClient(ld, connection);
  
} else {

  if (ssl == true) {
	connection = thrift.createSSLConnection(conf.discovery.host, conf.discovery.sslport, {
      transport : thriftTransport,
      protocol : thriftProtocol});
  } else {
    connection = thrift.createConnection(conf.discovery.host, conf.discovery.port, {
      transport : thriftTransport,
      protocol : thriftProtocol});
  }
  connection.on('error', dvdata.ferr);
  dvdata.client = thrift.createClient(ld, connection);
}

let rlset = ldcommon.default.Roles;
let role = new ldcommon.AppOrgRoleContext();

role.agent = new ldcommon.Party();
role.agent.name = conf.auth_manager.admin_name;
role.agent.role = rlset['API_ADMIN'];
role.authority = conf.auth_manager.admin_authourity;

console.log(role);

let loggers = {DBG: logDBG,
               ERR: logERR };

dvdata.cxtPromise = dvdata.client.establishContext(role, url)
                        .then((res) => { logDBG('DBG>> got Context', res);
                                         if (! (isPromise(res))) dvdata.cxt = res;
                                         return res;})
                        .catch(dvdata.ferr);

app.use(express.static('resources'));

app.get("/", function(req, res) {
  logDBG('DBG>> app.get - pages: ', pages);
  dvdata.forNet = null;
  let html = pages.startPage(loggers);
  res.send(html);
  //res.sendFile(__dirname + "/index.html");
});

app.get("/network", function(req, res) {	 
  //let nw = req.body.type_radio;
  dvdata.forNet = null;
  dvdata.devices = null; dvdata.dvsPromise = null;
  let html = pages.networksPage(loggers, dvdata);
  res.send(html);
});

app.get("/networkList", function(req, res) {	 
  //let nw = req.body.type_radio;
  dvdata.forNet = null;
  dvdata.devices = null; dvdata.dvsPromise = null;
  res.setHeader('Content-Type', 'application/json');
  res.send(JSON.stringify(pages.getNetowrkList(loggers, dvdata)));
  return res;
});

app.get("/device", function(req, res) {
  logDBG("DBG>> get /devices - req.query" , req.query)	 
  let nw = req.query.network_id;
  let netwk = new ldtypes.DeviceNetwork();
  dvdata.forNet = nw;

  if (dvdata.networks != undefined && dvdata.networks != null) {
    let i = dvdata.networks.findIndex(x => x.network_id === nw);
    
    logDBG("DBG>> get /devices find networks[", nw, "]: ", i);
    if (i != -1) {
	  netwk.network_id = nw
	  netwk.plmn_id = dvdata.networks[i].plmn_id;
	  netwk.snssai_id = dvdata.networks[i].snssai_id;
	  logDBG("In post call netwk ", netwk);
    }
  }
  let features = req.query.feature;
  logDBG("DBG>> get /devices - features: " , features);
  let onvps = req.query.onvif;
  
  let html = pages.devicesPage(loggers, dvdata, netwk, features, onvps);
  res.send(html);
});

app.get("/deviceUnderNetwork", function(req, res) {
  logDBG("DBG>> get /devices - req.query" , req.query)	 
  let nw = req.query.network_id;
  let netwk = new ldtypes.DeviceNetwork();
  dvdata.forNet = nw;

  if (dvdata.networks != undefined && dvdata.networks != null) {
    let i = dvdata.networks.findIndex(x => x.network_id === nw);
    
    logDBG("DBG>> get /devices find networks[", nw, "]: ", i);
    if (i != -1) {
	  netwk.network_id = nw
	  netwk.plmn_id = dvdata.networks[i].plmn_id;
	  netwk.snssai_id = dvdata.networks[i].snssai_id;
	  logDBG("In post call netwk ", netwk);
    }
  }
  let features = req.query.feature;
  logDBG("DBG>> get /devices - features: " , features);
  let onvps = req.query.onvif;
  
  res.setHeader('Content-Type', 'application/json');
  res.send(JSON.stringify(pages.getDevicesUnderNetworkList(loggers, dvdata, netwk, features, onvps)));
  return res;
});

app.post("/network/visibility", function(req, res) {
  logDBG("DBG>> post /netvisibility - req.query" , req.query)	 
  let payload = req.body;
  let emptyList = [];
  let i = 0;
  let dn = null;
  
  logDBG("DBG>> post /network/visibility - payload:");
  logDBG(payload);
  logDBG("DBG>> end.");
  
  if (dvdata.networks != undefined && dvdata.networks != null) {
    if (payload.cb_nets_visible_1 != undefined) {

      for (; i < dvdata.networks.length; i++) {
        if (dvdata.networks[i].visible == false) {
          dn = new ldtypes.DeviceNetwork();
          dn.network_id = dvdata.networks[i].network_id
          dn.plmn_id = dvdata.networks[i].plmn_id;
          dn.snssai_id = dvdata.networks[i].snssai_id;
          dn.visible = true;
          dvdata.visPromise = dvdata.client.updateVisibility("", dn, emptyList, dvdata.cxt)
                               .catch(dvdata.ferr);
        }
      }
    } else {
      /* Look for individual network visibility update */
      logDBG("DBG>> post /network/visibility - indvidual case.");
      
      if (payload.network_id != undefined) {
      
        let nw = payload.network_id;
        i = dvdata.networks.findIndex(x => x.network_id === nw);
    
        logDBG("DBG>> post /network/visibility find networks[", nw, "]: ", i);
        
        if (i != -1) {
          dn = new ldtypes.DeviceNetwork();
	      dn.network_id = nw
	      dn.plmn_id = dvdata.networks[i].plmn_id;
	      dn.snssai_id = dvdata.networks[i].snssai_id;
	      if (payload["cb_visible_" + i] != undefined) {
	        dn.visible = true;
	      } else {
	        dn.visible = false;
	      }
	      logDBG("In post call dn (device network): ", dn);
	      
          dvdata.visPromise = dvdata.client.updateVisibility("", dn, emptyList, dvdata.cxt)
                               .catch(dvdata.ferr);	      
	    }
	  }
    }
  }
  
  let html = 'payload: ' + JSON.stringify(payload);
  logDBG("DBG>> post /network/visibility - " + html);
  
  dvdata.networks = null; dvdata.nwsPromise = null;
  res.redirect(`/network`);
});

app.post("/device/visibility", function(req, res) {
  logDBG("DBG>> get /device/visibility - req.query" , req.query)	 
  let payload = req.body;
  let emptyList = [];
  let i = 0;
  let dn = null;
  
  logDBG("DBG>> post /device/visibility - payload:");
  logDBG(payload);
  logDBG("DBG>> end.");
  
  if (dvdata.devices != undefined && dvdata.devices != null) {
    if (payload.cb_devs_visible_1 != undefined) {

      for (; i < dvdata.devices.length; i++) {
        if (dvdata.devices[i].visible == false) {
          dn = new ldtypes.DeviceNetwork();
          dn.visible = true;
          dvdata.visPromise = dvdata.client.updateVisibility(dvdata.devices[i].uid, dn, emptyList, dvdata.cxt)
                               .catch(dvdata.ferr);
        }
      }
    } else {
      /* Look for individual device visibility update */
      logDBG("DBG>> post /device/visibility - indvidual case.");
      
      if (payload.device_id != undefined) {
      
        let dv = payload.device_id;
        i = dvdata.devices.findIndex(x => x.name === dv);
    
        logDBG("DBG>> post /device/visibility find device[", dv, "]: ", i);
        
        if (i != -1) {
          dn = new ldtypes.DeviceNetwork();
	      if (payload["cb_visible_" + i] != undefined) {
	        dn.visible = true;
	      } else {
	        dn.visible = false;
	      }
	      logDBG("In post call dn (device network): ", dn);
	      
          dvdata.visPromise = dvdata.client.updateVisibility(dvdata.devices[i].uid, dn, emptyList, dvdata.cxt)
                               .catch(dvdata.ferr);	      
	    }
	  }
    }
  }
  
  let html = 'payload: ' + JSON.stringify(payload);
  logDBG("DBG>> post /device/visibility - " + html);
  
  dvdata.devices = null; dvdata.dvsPromise = null;
  // res.redirect(`/device?network_id=${dvdata.forNet}`);
  res.redirect(`/`);
});

app.get("/device/onvif", function(req, res) {
  logDBG("DBG>> get /device/onvif - req.query" , req.query);
  let uid = req.query.uid
  let nw = req.query.network;
  
  let netwk = new ldtypes.DeviceNetwork();

  if (dvdata.networks != undefined && dvdata.networks != null) {
    let i = dvdata.networks.findIndex(x => x.network_id === nw);
    if (i != -1) {
	  netwk.network_id = nw
	  netwk.plmn_id = dvdata.networks[i].plmn_id;
	  netwk.snssai_id = dvdata.networks[i].snssai_id;
	  logDBG("In post call netwk ", netwk);
    }
  }
  
  let html = pages.onvifPage(loggers, dvdata, uid, netwk);
  res.send(html);
});

app.listen(port, host, () => {
  console.log(`INFO>> UI server is running at: http://${host}:${port}/`);
})

app.get("/filterDevice", function(req, res) {
  let network_id = req.query.network_id;
  let features = req.query.feature;
  let location = req.query.location;
  res.setHeader('Content-Type', 'application/json');
  res.send(JSON.stringify(pages.filterDevice(loggers, dvdata, network_id, features, location)));
  return res;

});

app.get("/establishExternalPath", function (req, res) {
  let uid = req.query.uid;
  let purpose = req.query.purpose;
  let type = req.query.type;
  let access = req.query.access;
  let want = req.query.want;

  pages.establishExternalPath(loggers, dvdata, uid, purpose, type, access, want);
  res.setHeader('Content-Type', 'application/json');
  res.send(JSON.stringify({key : 'hello'}));
  return res;
  
});
