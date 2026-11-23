/*
 @what: sensoraas-uu-util javascript Utility for Lift / Deep Recognition PoC
         Utility should provide:
           Load/Dump Inventory
           Add Network, Device
           CreateSubscription
           AddProxy
           Enroll etc

 @author: John Hartley
*/


import * as ini from 'ini';
import * as fs from 'fs';
import * as readline from 'readline';
// import * as events from 'events';
import * as thrift from 'thrift';
import * as commontypes from '../gen-nodejs/sensoraas_common_v2_types.js';
import * as apitypes from '../gen-nodejs/sensoraas_api_v2_types.js';
import * as sensoraas from '../gen-nodejs/SensorAsAService.js';
import * as helpers from './sensoraas-uu-helpers.js';

// use while have self signed certificates
process.env.NODE_TLS_REJECT_UNAUTHORIZED = "0";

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

let instream = process.stdin;
let outstream = process.stdout;
let delay = Infinity;
let interactive = true;
let eventloop = false;
let commandfile = null;
let usrpw = null;

let argc = 4

while (argc < process.argv.length) {
  if (process.argv[argc] == '-u') {
	usrpw = process.argv[argc + 1];
	argc += 2;
  } else if (process.argv[argc] == '-n') {
	interactive = false;
    instream = fs.createReadStream(process.argv[argc + 1]);
    commandfile = process.argv[argc +1];
    // outstream = fs.createWriteStream('/dev/null');
    // delay = 100;
    argc += 2;
  } else if (process.argv[argc] == '-e') {
	eventloop = true;
	argc += 1;
  } else {
	console.log(`INFO>> sensoraas-uu-util : ignoring invalid flag: '${process.argv[argc]}'.`);
	argc += 1;
  }
}

let dvdata = {cxt: null, cxtPromise: null,
              networks: null, nwsPromise: null,
              fndNets: null, fndNetsPromise: null,
              devices: null, dvsPromise: null,
              fndDevs: null, fndDevsPromise: null,
              subsPromise: null, proxPromise: null, 
              dump: null, load: null,
              ferr: null, err: null,
              client: null,
              isPromise: isPromise };
                 
const url = 'jms://' + conf.discovery.host;
                 
dvdata.ferr = function(err) { logERR("ERR>> SensoraaS: ", err); dvdata.err = err; };

let thriftTransport = thrift.TBufferedTransport;
let thriftProtocol = thrift.TBinaryProtocol;
let ssl = false;
let connection = null;

if (conf.discovery.encode == 'json') {
  thriftProtocol = thrift.TJSONProtocol;
  console.log("INFO>> sensoraas-uu-util : running with json protocol");
} else if (conf.discovery.encode == 'simple-json') {
  thriftProtocol.transport = thrift.TSimpleJSONProtocol;
  console.log("INFO>> sensoraas-uu-util : running with simple json protocol");
} else {
  console.log("INFO>> sensoraas-uu-util : running with default (binary) protocol");
}

if (conf.discovery.ssl == true || conf.discovery.transport == 'https') {
  ssl = true;
  console.log("INFO>> sensoraas-uu-util : ssl enabled.")
}

if (conf.discovery.transport == 'http' || conf.discovery.transport == 'https') {

  connection = thrift.createHttpConnection(conf.discovery.host, conf.discovery.port,
    { transport: thrift.TBufferedTransport,
      protocol: thriftProtocol,
      path: '/api/v1/discover',
      headers: {"Connection": "close"},
      https: ssl});
  connection.on('error', dvdata.ferr);
  dvdata.client = thrift.createHttpClient(sensoraas, connection);
  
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
  dvdata.client = thrift.createClient(sensoraas, connection);
}

let rlset = commontypes.default.Roles;
let role = new commontypes.AppOrgRoleContext();

role.agent = new commontypes.Party();
if (usrpw != null) {
  let uparts = usrpw.split(':');
  role.agent.name = uparts[0];
  role.agent.role = rlset[uparts[1]];
  role.authority = uparts[2];
} else {
  role.agent.name = conf.auth_manager.admin_name;
  role.agent.role = rlset['API_ADMIN'];
  role.authority = conf.auth_manager.admin_authourity;
}

let loggers = {DBG: logDBG,
               ERR: logERR,
               interactive: interactive };

dvdata.cxtPromise = dvdata.client.establishContext(role, url)
                        .then((res) => { logDBG('DBG>> got Context', res);
                                         if (! (isPromise(res))) dvdata.cxt = res;
                                         return res;})
                        .catch(dvdata.ferr);

let fset = commontypes.default.FeatureSets;
let onvp = commontypes.default.OnvifProfiles;

logDBG('DBG>> apitypes: ', apitypes);
logDBG('DBG>> fset:', fset);

let networks = [
  {network_id: '5g-lift-org',
   visible: true},
  {network_id: 'melb-deeprecognition-io',
   visible: true},
  {network_id: 'ep5g-list-org',
   visible: true},
   {network_id: 'ep5g-list-org',
      visible: true}];

let devices = [ 
  {uid: '1',
   name: "hc-35",
   manufacturer: 'SoftIron',
   model: 'Hypercast',
   serial_number: "78563412-3412-7856-90AB-CDDEEFAABBCC",
   hardware_id: "hc-35",
   ip_addresses: [{ipv4: '10.97.119.70', purpose: 'Mgt#1',if_id: 'I1'},
                  {purpose: 'Stream#1', if_id: "I2"}],
   phys_identifiers: [{if_id: 'I1', mac_identifier: {MAC: 'e0-ff-f7-00-1f-43' }},
                      {if_id: 'I2', mac_identifier: {MAC: 'e0-ff-f7-00-1f-44'}}],
   profile: {features:[fset['VIDEO'], fset['TRANSCODE']]},
   visible: true},
  {uid: '2',
   name: "dc-hw1",
   manufacturer: 'Dahua',
   model: 'DH-IPC-HFW3241DF-AS-4G',
   firmware_version: '2.840.0000000.10.R, Build Date 2021-09-30',
   serial_number: '7L0568APAG41597',
   hardware_id: "1.0",
   ip_addresses: [{purpose: 'Stream#1', if_id: 'I1'}],
   phys_identifiers: [{if_id: 'I1', mac_identifier: {MAC: "c0-39-5a-3b-ec-66" }}],
   profile: {features:[fset['AUDIO'], fset['VIDEO']],
             onvif_profiles: [onvp.S]},
   visible: true},
  {uid: '3',
   name: "dc-hw2",
   manufacturer: 'dahua',
   model: 'dh-ipc',
   serial_number: "c0-39-5a-3b-ec-7c",
   hardware_id: "dc-hw2",
   ip_addresses: [{purpose: 'Stream#1', if_id: 'I1'}],
   phys_identifiers: [{if_id: 'I1', mac_identifier: {MAC: "c0-39-5a-3b-ec-7c" }}],
   profile: {features:[fset.AUDIO, fset.VIDEO],
             onvif_profiles: [onvp.S]},
   visible: true},
  {uid: '4',
   name: "350884580286873-cradlepoint-2-n48",
   manufacturer: 'CradlePoint',
   model: 'cradlepoint',
   serial_number: "350884580286873",
   hardware_id: "350884580286873-cradlepoint-2-n48",
   ip_addresses: [{purpose: 'WWan#1', if_id: 'I1'},
                  {purpose: 'Lan#1', if_id: 'I2'}],
   phys_identifiers: [{if_id: 'I1', t3gpp_identifier: {IMEI: '350884580286873'}},
                      {if_id: 'I2', mac_identifier: {MAC: '01-00-00-00-00-04'}}],
   profile: {features:[fset.NETWORKING]},
   visible: true},
  {uid: '5',
   name: "350884580287533-cradlepoint-1-n41",
   manufacturer: 'CradlePoint',
   model: 'cradlepoint',
   serial_number: "350884580287533",
   hardware_id: "350884580287533-cradlepoint-1-n41",
   ip_addresses: [{purpose: 'WWan#1', if_id: 'I1'},
                  {purpose: 'Lan#1', if_id: 'I2'}],
   phys_identifiers: [{if_id: 'I1', t3gpp_identifier: {IMEI: '350884580287533'}},
                      {if_id: 'I2', mac_identifier: {MAC: '01-00-00-00-00-05'}}],
   profile: {features:[fset.NETWORKING]},
   visible: true},
  {uid: '6',
   name: "350884580732330-cradlepoint-3-n41",
   manufacturer: 'CradlePoint',
   model: 'cradlepoint',
   serial_number: "WB2209TA012302",
   hardware_id: "350884580732330-cradlepoint-3-n41",
   ip_addresses: [{purpose: 'WWan#1', if_id: 'I1'},
                  {purpose: 'Lan#1', if_id: 'I2'}],
   phys_identifiers: [{if_id: 'I1', t3gpp_identifier: {IMEI: '350884580732330'}},
                      {if_id: 'I2', mac_identifier: {MAC: '00-30-44-66-0e-a3'}}],
   profile: {features:[fset.NETWORKING]},
   visible: true},
  {uid: '7',
   name: "ax3-cap2",
   manufacturer: 'axis',
   model: 'M1125',
   serial_number: 'ac-cc-8e-a6-72-a4',
   hardware_id: "ax3-cap2",
   ip_addresses: [{purpose: 'Stream#1', if_id: 'I1'}],
   phys_identifiers: [{if_id: 'I1', mac_identifier: {MAC: 'ac-cc-8e-a6-72-a4'}}],
   profile: {features:[fset['AUDIO'], fset['VIDEO']],
             onvif_profiles: [onvp.G, onvp.S, onvp.T]}},
  {uid: '8',
   name: "ax1-cap1",
   manufacturer: 'axis',
   model: 'M1125',
   serial_number: 'ac-cc-8e-a6-72-0d',
   hardware_id: "ax1-cap1",
   ip_addresses: [{purpose: 'Stream#1', if_id: 'I1'}],
   phys_identifiers: [{if_id: 'I1', mac_identifier: {MAC: 'ac-cc-8e-a6-72-0d'}}],
   profile: {features:[fset['AUDIO'], fset['VIDEO']],
             onvif_profiles: [onvp.G, onvp.S, onvp.T]}},
  {uid: '9',
   name: "ax4-cap2",
   manufacturer: 'axis',
   model: 'M1125',
   serial_number: 'ac-cc-8e-af-8d-24',
   hardware_id: "ax4-cap2",
   ip_addresses: [{purpose: 'Stream#1', if_id: 'I1'}],
   phys_identifiers: [{if_id: 'I1', mac_identifier: {MAC: 'ac-cc-8e-af-8d-24'}}],
   profile: {features:[fset['AUDIO'], fset['VIDEO']],
             onvif_profiles: [onvp.G, onvp.S, onvp.T]}},
  {uid: '10',
   name: "ax2-cap1",
   manufacturer: 'axis',
   model: 'M1125',
   serial_number: 'ac-cc-8e-af-8d-36',
   hardware_id: "ax2-cap1",
   ip_addresses: [{purpose: 'Stream#1', if_id: 'I1'}],
   phys_identifiers: [{if_id: 'I1', mac_identifier: {MAC: 'ac-cc-8e-af-8d-36'}}],
   profile: {features:[fset['AUDIO'], fset['VIDEO']],
             onvif_profiles: [onvp.G, onvp.S, onvp.T]}},
  {uid: '11',
   name: "fs1-cap2",
   manufacturer: 'fs',
   model: 'IPC204-5M-P',
   serial_number: '06-00-00-00-00-06',
   hardware_id: 'fs1-cap2',
   ip_addresses: [{purpose: 'Stream#1', if_id: 'I1'}],
   phys_identifiers: [{if_id: 'I1', mac_identifier: {MAC: '06-00-00-00-00-06'}}],
   profile: {features:[fset['AUDIO'], fset['VIDEO'], fset['PTZ']],
             onvif_profiles: [onvp.S]}},
  {uid: '12',
   name: "fs2-cap1",
   manufacturer: 'fs',
   model: 'IPC204-5M-P',
   serial_number: '06-00-00-00-00-07',
   hardware_id: 'fs2-cap1',
   ip_addresses: [{purpose: 'Stream#1', if_id: 'I1'}],
   phys_identifiers: [{if_id: 'I1', mac_identifier: {MAC: '06-00-00-00-07'}}],
   profile: {features:[fset['AUDIO'], fset['VIDEO'], fset['PTZ']],
             onvif_profiles: [onvp.S]}},
  {uid: '13',
   name: "dr1",
   manufacturer: 'AXIS',
   model: 'P1455-LE',
   firmware_version: '11.1.72',
   serial_number: 'B8A44F45FD0A',
   hardware_id: "90D",
   ip_addresses: [{ipv4: '192.168.40.23', purpose: 'Stream#1', if_id: 'I1'}],
   phys_identifiers: [{if_id: 'I1', mac_identifier: {MAC: 'b8-a4-4f-53-01-45'}}],
   profile: {features:[fset['AUDIO'], fset['VIDEO']],
             onvif_profiles: [onvp.S]}},
  {uid: '14',
   name: "dr2",
   manufacturer: 'AXIS',
   model: 'P1455-LE',
   firmware_version: '11.1.72',
   serial_number: 'B8A44F463EA8',
   hardware_id: "90D",
   ip_addresses: [{ipv4: '192.168.40.27', purpose: 'Stream#1', if_id: 'I1'}],
   phys_identifiers: [{if_id: 'I1', mac_identifier: {MAC: 'ac-cc-8e-fc-61-b5'}}],
   profile: {features:[fset['AUDIO'], fset['VIDEO']],
             onvif_profiles: [onvp.S]}},
  {uid: '15',
   name: "test#1",
   manufacturer: 'john',
   model: 'onvif-test',
   firmware_version: "0.0.1",
   serial_number: '001',
   hardware_id: "test#1",
   ip_addresses: [{ipv4: '127.0.0.1', purpose: 'Mgt#1', if_id: 'I1'}],
   phys_identifiers: [{if_id: 'I1', mac_identifier: {MAC: '01-00-00-00-00-10'}}],
   profile: {features:[fset['AUDIO'], fset['VIDEO']],
             onvif_profiles: [onvp.S]}},
   {uid: '16',
   name: "EP5G",
   manufacturer: 'Lift',
   model: 'ep5g-test',
   firmware_version: "0.0.1",
   serial_number: '001',
   hardware_id: "EP5GTest",
   ip_addresses: [{ipv4: '127.0.0.1', purpose: 'Mgt#1', if_id: 'I1'}],
   phys_identifiers: [{if_id: 'I1', t3gpp_identifier: {IMEI: '350884580286873'}}],
   profile: {features:[fset['AUDIO'], fset['VIDEO']],
             onvif_profiles: [onvp.S]}},
{uid: '17',
  name: "Richmond-RM1",
  manufacturer: 'Axis',
  ip_addresses: [{purpose: 'Stream#1', if_id: 'I1'}],
  serial_number: "78563412-3412-7856-AXIS-001",
  phys_identifiers: [{if_id: 'I1', mac_identifier: {MAC: 'b8-a4-4f-a6-92-54'}}],
  profile: {features:[fset['AUDIO'], fset['VIDEO']],
            onvif_profiles: [onvp.S]}, credentials: {userid: 'admin', password: 'admin'}},

{
  uid: '18',
  name: "LIFT-Test-Melb",
  manufacturer: 'Lift',
  model: 'QEMU-Q35',
  serial_number: "01",
  hardware_id: "qemu-q35",
  ip_addresses: [
          {ipv4: '192.168.73.140', purpose: 'Stream#1', if_id: 'I1'},
          ],
  phys_identifiers: [
            {if_id: 'I1', mac_identifier: {MAC: '52-54-00-0c-30-f5' }},
            ],
  profile: {features:[fset['VIDEO'], fset['TRANSCODE'], fset['DISCOVERY']]},
  visible: true
},
{
  uid: '19',
  name: "LIFT-Test-Manoj",
  manufacturer: 'Lift',
  model: 'WSL',
  serial_number: "01",
  hardware_id: "wsl",
  ip_addresses: [{purpose: 'Stream#1', if_id: 'LAP1'}],
  phys_identifiers: [{if_id: 'LAP1', mac_identifier: {MAC: '00-15-5d-a6-bc-67' }}],
  profile: {features:[fset['VIDEO'], fset['TRANSCODE']], onvif_profiles: [onvp.S]},
  visible: true
},
{
  uid: '20',
  name: "netint01",
  manufacturer: 'NetInt',
  model: 'Quadra',
  serial_number: "01",
  hardware_id: '7c-c2-55-e0-db-aa',
  ip_addresses: [{ipv4: '192.168.73.169', purpose: 'Stream#1', if_id: 'I1'}],
  phys_identifiers: [{if_id: 'I1', mac_identifier: {MAC: '7c-c2-55-e0-db-aa' }}],
  profile: {features:[fset['VIDEO'], fset['TRANSCODE']]},
  visible: true
},
{
  uid: '22',
  name: "liftpi1",
  manufacturer: 'raspberrypi.com',
  model: 'raspberry pi 4',
  serial_number: 'd8-3a-dd-23-2f-b6',
  hardware_id: 'raspberry pi 4',
  ip_addresses: [
          {purpose: 'Mgt#1', if_id: 'I1'},
          ],
  phys_identifiers: [
            {if_id: 'I1', mac_identifier: {MAC: 'd8-3a-dd-23-2f-b6' }},
            ],
  profile: {features:[fset['DISCOVERY']]},
  visible: true
}                                
   ];

logDBG('DBG>> process.stdin: ', process.stdin); 
logDBG('DBG>> process.stdin.isTTY: ', process.stdin.isTTY);

const rl = readline.createInterface({input: instream, output: outstream, crlfDelay: delay, prompt: '>> '});

let netsdevs = {nets: networks, devs: devices, conf: conf};
let linestate = { mode: 'top', args: {}, line: null , ready: true };

function handleLine(loggers, state, dvdata, netsdevs) {

  loggers.DBG(`DBG>> handleLine - mode: '${state.mode}' line: '${state.line}'.`);
  if (state.mode == 'top') {
    switch (state.line) {
      case 'q':
      case 'quit': process.exit(1);
                   break;
      case 'ad': state.mode = 'devs'
                 state.args = {};
                 state.ready = true;
                 break;
      case 'cs': state.mode = 'subs'
                 state.args = {};
                 state.ready = true;
                 break;
      case 'ap': state.mode = 'proxy';
                 state.args = {};
                 state.ready = true;
                 break;
      case 'ua': state.mode = 'address';
                 state.args = {};
                 state.ready = true;
                 break;
      case 'ep': state.mode = 'extpath';
                 state.args = {};
                 state.ready = true;
                 break;
      case 'f': state.mode = 'find'
                state.args = {};
                state.ready = false;
                break;
      case 'go': state.mode = 'onvif';
                 state.args = {};
                 state.ready = false;
                 break;
      case 'l':
                break;
      case 'd': state.mode = 'dump';
                state.args = {};
                state.ready = true;
                break;
      default:
    }
  } else if (state.mode == 'dump') {
    state.mode = helpers.dump(loggers, state, false, dvdata);
  } else if (state.mode == 'devs') {
    state.mode = helpers.adddevices(loggers, state, false, dvdata, netsdevs);
  } else if (state.mode == 'subs') {
    state.mode = helpers.createsubs(loggers, state, false, dvdata, netsdevs);
  } else if (state.mode == 'proxy') {
    state.mode = helpers.addproxy(loggers, state, false, dvdata, netsdevs);
  } else if (state.mode == 'extpath') {
    state.mode = helpers.getextpath(loggers, state, false, dvdata, netsdevs);
  } else if (state.mode == 'address') {
    state.mode = helpers.updateaddress(loggers, state, false, dvdata, netsdevs);
  } else if (state.mode == 'find') {
    state.mode = helpers.finddevices(loggers, state, false, dvdata, netsdevs);
  } else if (state.mode == 'od') {
    state.mode = helpers.onvifdetails(loggers, state, false, dvdata, netsdevs);
  }
    
  loggers.DBG(`DBG>> processLine - prompt - mode: '${state.mode}' line: '${state.line}'.`);
  if (state.mode == 'top') {  
    state.mode = helpers.top(loggers, state, true);
  } else if (state.mode == 'dump') {
    state.mode = helpers.dump(loggers, state, true, dvdata);
  } else if (state.mode == 'devs') {
    state.mode = helpers.adddevices(loggers, state, true, dvdata, netsdevs);
  } else if (state.mode == 'subs') {
    state.mode = helpers.createsubs(loggers, state, true, dvdata, netsdevs);
  } else if (state.mode == 'proxy') {
    state.mode = helpers.addproxy(loggers, state, true, dvdata, netsdevs);
  } else if (state.mode == 'extpath') {
    state.mode = helpers.getextpath(loggers, state, true, dvdata, netsdevs);
  } else if (state.mode == 'address') {
    state.mode = helpers.updateaddress(loggers, state, true, dvdata, netsdevs);
  } else if (state.mode == 'find') {
    state.mode = helpers.finddevices(loggers, state, true, dvdata, netsdevs);
  } else if (state.mode = 'onvif') {
    state.mode = helpers.onvifdetails(loggers, state, true, dvdata, netsdevs);
  }
    
  loggers.DBG(`DBG>> processLine - for } - mode: '${state.mode}' line: '${state.line}'.`);
}

async function processLine(loggers, rl, state, dvdata, netsdevs) {
  let line = null;
  let i = 0;
  

  state.mode = helpers.top(loggers, state, true);
     
  for await (line of rl) {
    state.line = line;
    handleLine(loggers, state, dvdata, netsdevs);
      
  }
  loggers.DBG(`DBG>> processLine - last line: '${line}'.`);

}

async function processCommands(loggers, file, state, dvdata, netsdevs) {

  let commands = fs.readFileSync(file, "utf8").split('\n');
  
  console.log('Processsing - cmds: ', commands, '.');
  for (let line of commands) {
    state.line = line;
    handleLine(loggers, state, dvdata, netsdevs);
    await new Promise(resolve => setTimeout(resolve, 500));
  }
}

function runUtil(eventloop, loggers, rl, file, state, dvdata, netsdevs) {

  if (eventloop) {
  
    state.mode = helpers.top(loggers, state, true);
    rl.prompt();
 
    rl.on('line', (line) => {
      state.line = line;
      let i = 0;
      do {
        handleLine(loggers, state, dvdata, netsdevs);
        i++;
      } while (state.ready == false && i < 20);
      rl.prompt();
    }).on('close', () => {
      console.log('Util (eventloop) - done.');
    });
    
  } else if (loggers.interactive) {
    processLine(loggers, rl, linestate, dvdata, netsdevs)
      .then(() => { console.log('Exiting ...');})
      .catch(err => {console.log('ERR>> ', err);});
   } else {
     processCommands(loggers, file, state, dvdata, netsdevs);
   }
}


runUtil(eventloop, loggers, rl, commandfile, linestate, dvdata, netsdevs);

