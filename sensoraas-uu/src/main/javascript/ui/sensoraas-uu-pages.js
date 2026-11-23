/*
 @what: lab-discovery-page javascript for html pages for UI for Lift / Deep Recognition PoC
         UI provides:
           Load/Dump Inventory
           Show Networks
           Show Devices
           Show Device Details
           Show Device Onvif Details
           Whitelist / Blacklist Inventory

 @author: John Hartley / Bhanupriya B
*/

/* let ldpages = module.exports = {};

if (typeof lab_discovery_pages === 'undefined') {
  lab_discovery_pages = {};
}
if (typeof module !== 'undefined' && module.exports) {
  module.exports.lab_discovery_pages = lab_discovery_pages;
} */


import apitypes from '../gen-nodejs/sensoraas_api_v2_types.js';
import commontypes from '../gen-nodejs/sensoraas_common_v2_types.js';

let title = 'Imagine Possible - Sensor-as-a-Service';
let startHdr = 'Sensor-as-a-Service Mgt';
let networksHdr = 'Sensor-as-a-Service Mgt - Networks';
let devicesHdr = 'Sensor-as-a-Service Mgt - Devices';
let onvifHdr = 'Sensor-as-a-Service Mgt - ONVIF';

function labelledCheckbox(label, value, id, name, checked) {
  return `<label>${label}<input type="checkbox" value="${value}" id="${id}" name="${name}" ${checked}/></label>`
}

function Checkbox(value, id, name, checked) {
  return `<input type="checkbox" value="${value}" id="${id}" name="${name}" ${checked}/>`;
}

function stdHdr(hdrStr, msg, auto) {
  let prelude = `<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <link rel="stylesheet" type="text/css" href="/css/styles.css" />
  <title>${title}</title>`;

  if (auto) {
    prelude += '<meta http-equiv="Refresh" content="1">';
  }

  prelude += `</head>
<body>
  <table class="pagehdr">
      <tr><td><img src="/images/logo.png"></td><td><h1>${hdrStr}</h1></td></tr>
      <tr><td>Imagine Possible</td><td>${msg}</td></tr>
  </table>`;

  return prelude;
}

function noCxtPage(loggers, err) {
  loggers.ERR('ERR>> noCxtPage: null context');
  let html = stdHdr(startHdr, "", false);
  html += `<br><hr><p>
ERR>> Unable to establish discovery context<br>' + err + '<br></body></html>`;

  return html;
}

function pendingRetrieval(loggers, msg) {
  let html = stdHdr(startHdr, "", true);

  html += `<br><hr><p>
  ${msg}<br></body></html>`;

  return html;
}

function unableToGet(loggers, msg, err) {
  let html = stdHdr(startHdr, "", false);

  html += `<br><hr><p>
ERR>> ${msg}<br>
${err}<br></body></html>`;

  return html;
}

// lab_discovery_pages.startPage = module.exports.startPage = function(loggers) {
export function startPage(loggers) {
  let html = stdHdr(startHdr, "", false);

  html += `
  <table class="action"><tr>
   <form method="post" onsubmit="sendRequest(event, this)">
    <td><input type="text" id="tx_loadfile" placeholder="Input json load file name" name="tx_loadfile" required></td>
    <td><input type="checkbox" id ="cb_isjson_1" name="cb_isjson_1" value="true" checked></td>
    <td><label for="cb_isjson_1"> JSON </label></td>
    <td><input type="submit" value="Load" class="submit"></td>
   </form>
   <td>---</td>
   <form method="post" onsubmit="sendRequest(event, this)">
    <td><input type="text" id="tx_dumpfile" placeholder="Input json dump file name" name="tx_dumpfile" required></td>
    <td><input type="checkbox" id = "cb_isjson_2" name="cb_isjson_2" value="true" checked></td><td><label for="cb_toconsole_1"> JSON </label>
    <input type="checkbox" id = "cd_toconsole_1" name="cb_toconsole_1" checked></td><td><label for="cd_toconsole_1"> To Console </label></td>
    <td><input type="submit" value="Dump" class="submit"></td>
   </form>
   <td>---</td>
   <td><button onclick="location.href='/network'">Show networks</button></td>
  </tr></table>
  <br>
  <hr>

  <!-- script>function sendRequest(e, f) {
    e.preventDefault();
    let xhttp = new XMLHttpRequest();
	xhttp.onreadystatechange = function() {
	  if (this.readyState == 4 && this.status == 200) {
		try {
		  alert(xhttp.responseText);
		} catch (er) {}
	  }};
	  xhttp.open("POST", "/", false);
	  xhttp.setRequestHeader("Content-type", "application/x-www-form-urlencoded");
	  if("jsonCB1" in f){
		xhttp.send("loadfilename=" + f.loadfilename.value + "&isJSON=" + f.jsonCB1.checked);
	  } else {
		xhttp.send("dumpfilename=" + f.dumpfilename.value + "&isdumpJSON=" + f.jsonCB2.checked + "&ToConsole=" + f.toConsoleCB.checked);
	  }
	}
  </script -->
</body>
</html>`;
  return html;
}

function genNetworksPage(loggers, devs) {
  let html = stdHdr(networksHdr, "", false);


  html += `<br><form action="/device" method="get">`;

  let i = 0;
  let row = null;
  if (devs.networks.length > 0) {
    loggers.DBG('DBG>> genNetworkPages - devs: ', devs);

    html += `<table class="netres"><tbody>`;
    row = '<tr><td rowspan="2"><img src="/images/network-icon-01.png"></td>' +
      '<td>id= </td><td><input value="' + devs.networks[i].network_id + '" id="rb_nw_' + i + '" name="network_id" type="radio" />' +
      " '" + devs.networks[i].network_id + "' </td><td>plmn= </td><td>" + devs.networks[i].plmn_id + '</td></tr>' +
      '<tr><td>snssai= </td><td>' + devs.networks[i].snssai_id +
      '</td><td>visible= </td><td>' /* + devs.networks[i].visible + '</td></tr>' */;
    if (devs.networks[i].visible == true) {
      row += Checkbox('true', `visible_${i}`, `cb_visible_${i}`, 'checked') + '</td></tr>';
    } else {
      row += Checkbox('true', `visible_${i}`, `cb_visible_${i}`, '') + '</td></tr>';
    }
    html += row + `</tbody></table>`;
    i++;

    for (; i < devs.networks.length; i++) {
      row = '<tr><td rowspan="2"><img src="/images/network-icon-01.png"></td><td>id= </td><td><input value="' + devs.networks[i].network_id + '" id="rb_nw_' + i + '" name="network_id" type="radio" />' +
        " '" + devs.networks[i].network_id + "' </td><td>plmn= </td><td>" + devs.networks[i].plmn_id + '</td></tr>' +
        '<tr><td>snssai= </td><td>' + devs.networks[i].snssai_id +
        '</td><td>visible= </td><td>'  /* + devs.networks[i].visible + '</td></tr>' */
      if (devs.networks[i].visible == true) {
        row += Checkbox('true', `visible_${i}`, `cb_visible_${i}`, 'checked') + '</td></tr>';
      } else {
        row += Checkbox('true', `visible_${i}`, `cb_visible_${i}`, '') + '</td></tr>';
      }

      html += `<br><table class="netres"><tbody>` + row + `</tbody></table>`;
    }
  }

  html += `<br><hr><br>`;

  let features = commontypes.FeatureSets;
  loggers.DBG('DBG>> genNetworkPage - apitypes: ', apitypes);
  loggers.DBG('DBG>> genNetworkPage - commontypes: ', commontypes);
  loggers.DBG('DBG>> genNetworksPage - features: ', features);
  let featureList = [];
  for (let key in features) {
    loggers.DBG('DBG>> genNetworksPage - features key: ', key);
    featureList.push(key);
  }

  loggers.DBG('DBG>> genNetworksPage - featureList: ', featureList);

  let rowsize = 7;
  let j = 0;
  html += `<table class="devprof">
  <tr><td colspan="${rowsize}">Select device features</td><tr>`;
  for (i = 0; i < featureList.length;) {
    row = '<tr>';
    for (j = 0; j < rowsize && i + j < featureList.length; j++) {
      row += '<td>' + labelledCheckbox(featureList[i + j], featureList[i + j], `cb_${featureList[i + j]}`, 'feature[]');
    }
    for (; j < rowsize; j++) {
      row += "<td></td>"
    }
    html += row + '</tr>';
    i += j;
  }
  html += '</table><br><hr>';
  let onvp = commontypes.OnvifProfiles;
  loggers.DBG('DBG>> genNetworksPage - onvp: ', onvp);
  let onvpList = [];
  for (let key in onvp) {
    loggers.DBG('DBG>> genNetworksPage - onvp key: ', key);
    onvpList.push(key);
  }

  html += `<br>
  <table class="devprof">
   <tr><td colspan="${rowsize}">Select device onvif profiles</td><tr>`;
  for (i = 0; i < onvpList.length;) {
    row = '<tr>';
    for (j = 0; j < rowsize && i + j < onvpList.length; j++) {
      row += '<td>' + labelledCheckbox(onvpList[i + j], onvpList[i + j], `cb_${onvpList[i + j]}`, 'onvif[]');
    }
    for (; j < rowsize; j++) {
      row += "<td></td>"
    }
    html += row + '</tr>';
    i += j;
  }
  html += `</table><br><hr>`;

  html += `
  <table class="action"><tr>
    <td><input type="checkbox" id ="cb_nets_visible" name="cb_nets_visible_1"></td>
    <td><label for="nets_visible"> Visibility </label></td>
    <td><input type="submit" id="nets_visible" class="submit" value="Update" formaction="/network/visibility" formmethod="post"></td>
   <td>---</td>
    <td><label for="show_devices"> Devices </label></td>
    <td><input type="submit" class="submit" value="Show"></td>
  </tr></table>
  <br>
  </form>
    <!-- <script> function myFunction() {
      alert("The form was submitted"); }
	</script> -->
</body>
</html>`;
  return html;
}

export function networksPage(loggers, devs) {
  let html = null;

  if (devs.cxt == null) {
    loggers.ERR('ERR>> networksPage: null context');
    html = noCxtPage(loggers);
  } else {

    loggers.DBG('DBG>> networksPage: getting networks start ...');

    if (devs.networks == null && devs.nwsPromise == null) {
      devs.nwsPromise = devs.client.getDeviceNetworks(devs.cxt)
        .then((nws) => {
          loggers.DBG('DBG>> then: got networks: ', nws);
          if (!(devs.isPromise(nws))) devs.networks = nws;
          return nws;
        })
        .catch(devs.ferr);
    }

    loggers.DBG('DBG>> networksPage - getting networks done: devs.nwsPromise: ', devs.nwsPromise,
      ' isPromise: ', devs.isPromise(devs.nwsPromise));
    if (devs.networks == null && devs.isPromise(devs.nwsPromise)) {
      html = pendingRetrieval(loggers, 'Pending networks retrieval, refreshing ...');
    } else if (devs.networks == null && !(devs.isPromise(devs.nwsPromise))) {
      loggers.DBG('DBG>> networksPage - devs.nwsPromise: ', devs.nwsPromise);
      html = unableToGet(loggers, 'Unable to get networks', devs.err);
    } else if (devs.networks != null && devs.isPromise(devs.nwsPromise)) {
      loggers.DBG('DBG>> networksPage: got networks: ', devs.networks);
      html = genNetworksPage(loggers, devs);
      // devs.networks = null; devs.nwsPromise = null;
    }
  }

  return html;
};

export function getNetowrkList(loggers, devs) {

  let html = null;

  if (devs.cxt == null) {
    loggers.ERR('ERR>> networksPage: null context');
    html = noCxtPage(loggers);
  } else {

    loggers.DBG('DBG>> networksPage: getting networks start ...');

    if (devs.networks == null && devs.nwsPromise == null) {
      devs.nwsPromise = devs.client.getDeviceNetworks(devs.cxt)
        .then((nws) => {
          loggers.DBG('DBG>> then: got networks: ', nws);
          if (!(devs.isPromise(nws))) devs.networks = nws;
          return nws;
        })
        .catch(devs.ferr);
    }

    loggers.DBG('DBG>> networksPage - getting networks done: devs.nwsPromise: ', devs.nwsPromise,
      ' isPromise: ', devs.isPromise(devs.nwsPromise));
    if (devs.networks == null && devs.isPromise(devs.nwsPromise)) {
      html = pendingRetrieval(loggers, 'Pending networks retrieval, refreshing ...');
    } else if (devs.networks == null && !(devs.isPromise(devs.nwsPromise))) {
      loggers.DBG('DBG>> networksPage - devs.nwsPromise: ', devs.nwsPromise);
      html = unableToGet(loggers, 'Unable to get networks', devs.err);
    } else if (devs.networks != null && devs.isPromise(devs.nwsPromise)) {
      loggers.DBG('DBG>> networksPage: got networks: ', devs.networks);
      html = genNetworksPage(loggers, devs);
      // devs.networks = null; devs.nwsPromise = null;
    }
  }
  return devs.networks;
}

function genDevicesPage(loggers, netwk, devs) {
  let html = stdHdr(devicesHdr, `network= '${netwk.network_id}'`, false);

  html += `<br><form action="/device/visibility" method="post">`;

  loggers.DBG('DBG>> genDevicesPage - devs: ', devs);

  let row = null;
  let i = 0;

  if (devs.devices.length > 0) {

    for (let i = 0; i < devs.devices.length; i++) {
      let onvifdev = false;

      row = '<table class="devres"><tr><td rowspan="2">';

      loggers.DBG('DBG>> genDevicesPage - features: ', devs.devices[i].profile.features, ' find[',
        commontypes.FeatureSets['NETWORKING'], ']: ',
        devs.devices[i].profile.features.find(x => x == commontypes.FeatureSets['NETWORKING']), '.');
      if (devs.devices[i].profile.features.find(x => x == commontypes.FeatureSets['NETWORKING']) != undefined) {
        row += '<img src="/images/ne-icon-01.png"></td>';
      } else if (devs.devices[i].profile.features.find(x => x == commontypes.FeatureSets['TRANSCODE']) != undefined) {
        row += '<img src="/images/vp-icon-01.png"></td>';
      } else if (devs.devices[i].profile.features.find(x => x == commontypes.FeatureSets['DISCOVERY']) != undefined) {
        row += '<img src="/images/vp-icon-01.png"></td>';
      } else {
        row += '<img src="/images/camera-icon-01.png"></td>';
        onvifdev = true;
      }
      row += '<td>name= </td><td><input value="' + devs.devices[i].name + '" id="rb_dev_' + i + '" name="device_id" type="radio" />'
        + " '" + devs.devices[i].name + "' </td><td>uid= </td><td>" + devs.devices[i].uid + '</td>'
        + '<td>manufacturer= </td><td>' + devs.devices[i].manufacturer + '</td>'
        + '<td><button type="button" onclick="displayDevInfo(' + i + ')">Details</button></td></tr>'
        + '<tr><td>model= </td><td>' + devs.devices[i].model + '</td>'
        + '<td>serial= </td><td>' + devs.devices[i].serial_number + '</td>'
        + '<td>firmware= </td><td>' + devs.devices[i].firmware_version + '</td>';
      if (onvifdev) {
        // row += '<td><button type="button" onclick="onvifDetails('got')">ONVIF</button></td></tr>';
        row += `<td><button type="button" onclick="onvifDetails('${devs.devices[i].uid}','${netwk.network_id}')">ONVIF</button></td></tr>`;
      } else {
        row += '<td></td></tr>';
      }
      row += '<tr><td>visibility= </td><td>';
      if (devs.devices[i].visible == true) {
        row += Checkbox('true', `cb_visible_${i}`, `cb_visible_${i}`, 'checked') + '</td>';
      } else {
        row += Checkbox('true', `cb_visible_${i}`, `cb_visible_${i}`, '') + '</td>';
      }
      row += '<td colspan="6"></td>';

      row += '<tr><td class="devjson" colspan="7"><pre id="devJson' +
        i + '" style="display:none">' + JSON.stringify(devs.devices[i], null, 4) + '</pre></td><td></td></tr>';
      html += row + '</table><br>';
    }
  }
  html += `
  <table class="action"><tr>
    <td><input type="checkbox" id ="cb_devs_visible" name="cb_devs_visible_1"></td>
    <td><label for="devs_visible"> Visibility </label></td>
    <td><input type="submit" id="devs_visible" class="submit" value="Update"></td>
  </tr></table>
  </form>
  <br>
  <script>
   function displayDevInfo(j) {
     let x = document.getElementById("devJson"+j);
     if (x.style.display === "none") {
       x.style.display = "block";
     } else {
       x.style.display = "none";
     }
   }
   function onvifDetails(uid, nw) {
     console.log("DBG>> onvifDetails - uid: '", uid, "' - nw: '", nw, "'.");
     document.location.assign("/device/onvif/?uid=" + uid + "&network=" + nw ); 
   }
  </script>
</body>
</html>`;
  return html;
}

export function devicesPage(loggers, devs, netwk, features, onvps) {
  let html = null;

  if (devs.cxt == null) {
    loggers.ERR('ERR>> devicesPage: null context');
    html = noCxtPage(loggers);
  } else {

    loggers.DBG('DBG>> devicesPage: getting device start ...');

    if (devs.devices == null && devs.dvsPromise == null) {
      let loc = new apitypes.DeviceLocation();
      loc.type = apitypes.LocType.NONE;
      let profile = new commontypes.DeviceProfile();
      profile.features = [];
      if (features != null && features.length > 0) {
        for (let feature of features)
          profile.features.push(apitypes.FeatureSets[feature]);
      }
      if (onvps != null && onvps.length > 0) {
        profile.onvif_profiles = [];
        for (let onv of onvps)
          profile.onvif_profiles.push(apitypes.OnvifProfiles[onv]);
      }
      let network = new apitypes.DeviceNetwork();
      network.network_id = netwk.network_id;
      network.plmn_id = netwk.plmn_id;
      network.snssai_id = netwk.snssai_id;

      loggers.DBG('DBG>> devicesPage - profile: ', profile);

      devs.dvsPromise = devs.client.findDevices(profile, loc, network, devs.cxt)
        .then((dvs) => {
          loggers.DBG('DBG>> devicesPage - then: got devices: ', dvs);
          if (!(devs.isPromise(dvs))) devs.devices = dvs;
          return dvs;
        })
        .catch(devs.ferr);
    }

    loggers.DBG('DBG>> devicesPage - getting devices done: devs.dvsPromise: ', devs.dvsPromise,
      ' isPromise: ', devs.isPromise(devs.dvsPromise));
    if (devs.devices == null && devs.isPromise(devs.dvsPromise)) {
      html = pendingRetrieval(loggers, 'Pending devices retrieval, refreshing ...');
    } else if (devs.devices == null && !(devs.isPromise(devs.dvsPromise))) {
      loggers.DBG('DBG>> devicesPage - devs.dvsPromise: ', devs.dvsPromise);
      html = unableToGet(loggers, 'Unable to get devices', devs.err);
    } else if (devs.devices != null && devs.isPromise(devs.dvsPromise)) {
      loggers.DBG('DBG>> devicePage: devs.devices: ', devs.devices);
      html = genDevicesPage(loggers, netwk, devs);
      // devs.devices = null; devs.dvsPromise = null;
    }
  }


  return html;
}

export function getDevicesUnderNetworkList(loggers, devs, netwk, features, onvps) {
  let html = null;

  if (devs.cxt == null) {
    loggers.ERR('ERR>> devicesPage: null context');
    html = noCxtPage(loggers);
  } else {

    loggers.DBG('DBG>> devicesPage: getting device start ...');

    if (devs.devices == null && devs.dvsPromise == null) {
      let loc = new apitypes.DeviceLocation();
      loc.type = apitypes.LocType.NONE;
      let profile = new commontypes.DeviceProfile();
      profile.features = [];
      if (features != null && features.length > 0) {
        for (let feature of features)
          profile.features.push(apitypes.FeatureSets[feature]);
      }
      if (onvps != null && onvps.length > 0) {
        profile.onvif_profiles = [];
        for (let onv of onvps)
          profile.onvif_profiles.push(apitypes.OnvifProfiles[onv]);
      }
      let network = new apitypes.DeviceNetwork();
      network.network_id = netwk.network_id;
      network.plmn_id = netwk.plmn_id;
      network.snssai_id = netwk.snssai_id;

      loggers.DBG('DBG>> devicesPage - profile: ', profile);

      devs.dvsPromise = devs.client.findDevices(profile, loc, network, devs.cxt)
        .then((dvs) => {
          loggers.DBG('DBG>> devicesPage - then: got devices: ', dvs);
          if (!(devs.isPromise(dvs))) devs.devices = dvs;
          return dvs;
        })
        .catch(devs.ferr);
    }

    loggers.DBG('DBG>> devicesPage - getting devices done: devs.dvsPromise: ', devs.dvsPromise,
      ' isPromise: ', devs.isPromise(devs.dvsPromise));
    if (devs.devices == null && devs.isPromise(devs.dvsPromise)) {
      html = pendingRetrieval(loggers, 'Pending devices retrieval, refreshing ...');
    } else if (devs.devices == null && !(devs.isPromise(devs.dvsPromise))) {
      loggers.DBG('DBG>> devicesPage - devs.dvsPromise: ', devs.dvsPromise);
      html = unableToGet(loggers, 'Unable to get devices', devs.err);
    } else if (devs.devices != null && devs.isPromise(devs.dvsPromise)) {
      loggers.DBG('DBG>> devicePage: devs.devices: ', devs.devices);
      html = genDevicesPage(loggers, netwk, devs);
      // devs.devices = null; devs.dvsPromise = null;
    }
  }

  return devs.devices;
}


function genOnvifPage(loggers, devs, uid, netwk) {
  let html = stdHdr(devicesHdr, `device= ${uid} network= ${netwk.network_id}`, false);

  loggers.DBG('DBG>> genOnvifPage - devs: ', devs);

  let row = null;
  let i = 0;

  if (devs.onvif != null) {

    html += '<br>';

    row = '<table class="onvres"><tr>';

    row += '<td>json= </td></tr>';
    row += '<tr><td class="onvjson"><pre id="onvJson' +
      i + '">' + devs.onvif + '</pre></td></tr>';
    html += row + '</table><br>';
  }
  html += '</body></html>';

  return html;
}

/* list<string> getDeviceSelfDescription(1: required string uid, 2: string getconfig,
     3: PassThroughArgs passargs,  4: Context cxt) */
export function onvifPage(loggers, devs, uid, netwk) {
  let html = null;

  if (devs.cxt == null) {
    loggers.ERR('ERR>> onvifPage: null context');
    html = noCxtPage(loggers);
  } else {

    loggers.DBG('DBG>> onvifPage: getting device start ...');


    if (devs.onvif == null && devs.onvPromise == null) {

      let get = 'GetDeviceInformation';
      let passthru = new apitypes.PassThroughArgs;

      loggers.DBG('DBG>> onvifPage - get: ', get);

      devs.onvPromise = devs.client.getDeviceSelfDescription(uid, get, passthru, devs.cxt)
        .then((onvs) => {
          loggers.DBG('DBG>> onvifPage - then: got onvs: ', onvs);
          if (!(devs.isPromise(onvs))) devs.onvif = onvs;
          return onvs;
        })
        .catch(devs.ferr);
    }

    loggers.DBG('DBG>> onvifPage - getting devices done: devs.onvPromise: ', devs.onvPromise,
      ' isPromise: ', devs.isPromise(devs.onvPromise));
    if (devs.onvif == null && devs.isPromise(devs.onvPromise)) {
      html = pendingRetrieval(loggers, 'Pending onvif details retrieval, refreshing ...');
    } else if (devs.onvif == null && !(devs.isPromise(devs.onvPromise))) {
      loggers.DBG('DBG>> onvifPage - devs.onvPromise: ', devs.onvPromise);
      html = unableToGet(loggers, 'Unable to get onvif details', devs.err);
    } else if (devs.onvif != null && devs.isPromise(devs.onvPromise)) {
      loggers.DBG('DBG>> onvifPage: devs.onvif: ', devs.onvif);
      html = genOnvifPage(loggers, devs, uid, netwk);
      devs.onvif = null; devs.onvPromise = null;
    }
  }

  return html;
}

export function loadFile(loggers, loadfile, devs, isJSonFile) {
  let html = null;

  if (loadfile == null) {
    loggers.ERR('ERR>> startPage: null loadfile name');
    html = "Load file name is null"
  } else {

    loggers.DBG('DBG>> startPage: calling load method ...');
    devs.client.load(loadfile, isJSonFile)
    html = "File: " + loadfile + " is succesfully loaded"
    loggers.DBG('DBG>> startPage:load method ended ')
  }
  return html;
};

export function dumpFile(loggers, dumpfile, devs, isJsonDump, toConsole) {
  let html = null;

  if (dumpfile == null) {
    loggers.ERR('ERR>> startPage: null dumpfile name');
    html = "Dump file name is null"
  } else {

    loggers.DBG('DBG>> startPage: calling dump method ...');
    devs.client.dump(toConsole, dumpfile, isJsonDump)
    html = "File: " + dumpfile + " is succesfully dumped"
    loggers.DBG('DBG>> startPage:dump method ended ')
  }
  return html;
};

export function filterDevice(loggers, devs, network_id, features, location) {
  if (devs.cxt == null) {
    loggers.ERR('ERR>> devicesPage: null context');
    return 'error: Null context';
  } else {
    let loc = new apitypes.DeviceLocation();
    loc.type = apitypes.LocType[location];
    let profile = new commontypes.DeviceProfile();
    profile.features = [];
    profile.features.push(apitypes.FeatureSets[features]);
    let network = new apitypes.DeviceNetwork();
    network.network_id = network_id;
    network.plmn_id = null;
    network.snssai_id = null;
    devs.dvsPromise = devs.client.findDevices(profile, loc, network, devs.cxt)
                    .then((dvs) => { loggers.DBG('DBG>> devicesPage - then: got devices: ', dvs);
                          if (! (devs.isPromise(dvs))) devs.devices = dvs;
                          return dvs;})
                    .catch(devs.ferr);

    return devs.devices;
  }

}

export function establishExternalPath(loggers, devs, uid, purpose, type, access, want) {
  if (devs.cxt == null) {
    loggers.ERR('ERR>> devicesPage: null context');
    return 'error: Null context';
  } else {
    let pathType = commontypes.PathType[type];
    let accessType = commontypes.AccessType[access]
    let sourceCharacteristics = new commontypes.SourceCharacteristics();

    devs.dvsPromise = devs.client.establishExternalPath(uid, purpose, pathType, accessType, sourceCharacteristics, devs.cxt)
                    .then((dvs) => { loggers.DBG('DBG>> devicesPage - then: got devices: ', dvs);
                          if (! (devs.isPromise(dvs))) devs.devices = dvs;
                          return dvs;})
                    .catch(devs.ferr);

    return devs.devices;

  }
}
