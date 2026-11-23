/*
 @what - Utility helpers
 
*/

import * as apitypes from '../gen-nodejs/sensoraas_api_v2_types.js';
import * as commontypes from '../gen-nodejs/sensoraas_common_v2_types.js';
// import * as ld from '../gen-nodejs/LabDiscovery.js';

export function top(loggers, state, prompt) {
  if (prompt && loggers.interactive) {
    console.log("UTIL ad - add device, cs - create subscription, en - enroll ..");
    console.log("UTIL ap - add proxy, ep - external path ..");
    console.log("UTIL ua - update (ip) address, f - find devices ..");
    console.log("UTIL go - get onvif ..");
    console.log("UTIL l - load, d - dump, q[uit] - quit. :");
  }
  loggers.DBG(`DBG>> top - mode: '${state.mode}' prompt: '${prompt}'.`);
  return state.mode; 
}

export function dump(loggers, state, prompt, dvdata) {
  let tocon = true;
  let mode = state.mode;
  
  loggers.DBG(`DBG>> dump - mode: '${state.mode}' promt: '${prompt}' line: '${state.line}'.`);
  if (prompt) {
    if (loggers.interactive) {
      if (state.args.path == undefined) {
        console.log('UTIL - path>> ');
      } else if (state.args.toconsole == undefined) {
        console.log(`UTIL console [${tocon}]>> `);
      }
    }
  } else {
    if (state.args.path == undefined) {
      state.args.path = state.line;
    } else if (state.args.toconsole == undefined) {
      if (state.line != null && state.line != "") {
        switch (state.line) {
          case 'f':
          case 'false': tocon = false;
                        break;
          case 't':
          case 'true': tocon = true;
                       break;
        }
        state.args.toconsole = tocon;
      }
    }
  }

  loggers.DBG(`DBG>> dump - args.path: '${state.args.path}' args.toconsole: '${state.args.toconsole}'.`);
  if (state.args.path != undefined && state.args.toconsole != undefined) {
    dvdata.dpPromise = dvdata.client.dump(state.args.toconsole, state.args.path, true)
                         .then((res) => { loggers.DBG(`DBG>> dump - then: res: '${res}'.`);
                                          if (! (dvdata.isPromise(res))) dvdata.dump = res;
                                          return res;})
                        .catch(dvdata.ferr);
     mode = 'top';
  }
  return mode;
}

export function adddevices(loggers, state, prompt, dvdata, netsdevs) {
  let mode = state.mode;
  
  loggers.DBG(`DBG>> adddevices - mode: '${state.mode}' prompt: '${prompt}' line: '${state.line}'.`);
  if (prompt) {
    if (state.args.devices == undefined) {
      let i = 0;
      for (let dv of netsdevs.devs) {
        loggers.DBG(`DBG>> adddevices - dv: '${dv}'`);
        if (loggers.interactive) {
          console.log(`UTIL - add dev - dev[${i}] '${dv.manufacturer}' '${dv.serial_number}' '${dv.hardware_id}'.`);
        }
        i++;
      }
      if (loggers.interactive) {
        console.log(`UTIL - add dev - id list: '13,5,7'>> `);
      }
    } else if (state.args.network == undefined) {
      let i = 0;
      for (let nw of netsdevs.nets) {
        if (loggers.interactive) {
          console.log(`UTIL - add dev - net[${i}]: '${nw.network_id}' '${nw.plmn_id}' '${nw.snssai_id}'.`);
        }
        i++;
      }
      if (loggers.interactive) {
        console.log(`UTIL - add dev - net >> `);
      }
    }
  } else {
    if (state.args.devices == undefined) {
      state.args.devices = state.line;
    } else if (state.args.network == undefined) {
      state.args.network = Number(state.line);
    }
  }

  loggers.DBG(`DBG>> adddevices - args.devices: '${state.args.devices}' args.network: '${state.args.network}'.`);
  if (state.args.devices != undefined && state.args.network != undefined) {
    let net = new apitypes.DeviceNetwork(netsdevs.nets[state.args.network]);
    let dvids = state.args.devices.split(",");
    loggers.DBG(`DBG>> adddevices - dvdata.cxt: `, dvdata.cxt);
    dvdata.nwsPromise = dvdata.client.addNetwork(net, dvdata.cxt)
                          .catch(dvdata.ferr);
    for (let id of dvids) {
      let j = Number(id);
      let dv = new commontypes.DeviceInfo(netsdevs.devs[j]);
      loggers.DBG(`DBG>> adddevices - net: `, net);
      loggers.DBG(`DBG>> adddevices - dv: `, dv);
      dvdata.dvsPromise = dvdata.client.addDevice(dv, net, dvdata.cxt)
                        .catch(dvdata.ferr);
    }
    mode = 'top';
  }
  return mode;
}

export function finddevices(loggers, state, prompt, dvdata, netsdevs) {
  let mode = state.mode;
  
  loggers.DBG(`DBG>> finddevices - mode: '${state.mode}' prompt: '${prompt}' line: '${state.line}' interactive: '${loggers.interactive}'.`);
  if (! prompt) {
    if (state.args.network == undefined) {
      state.ready = false;
      if (dvdata.fndNets == null && dvdata.fndNetsPromise == null) {
      
        loggers.DBG(`DBG>> finddevices - getDeviceNeworks: '${dvdata.cxt}'.`);

        dvdata.fndNetsPromise = dvdata.client.getDeviceNetworks(dvdata.cxt)
            .then((nws) => { loggers.DBG('DBG>> then: got networks: ', nws);
                             if (! (dvdata.isPromise(nws))) dvdata.fndNets = nws;
                             return nws;})
            .catch(dvdata.ferr);
        if (loggers.interactive) {
          console.log(`UTIL - find devices get - net (c == continue) >> `);
        }
      } else if (dvdata.fndNets != null) {

        let n = Number(state.line);
        loggers.DBG(`DBG>> finddevices - line: '${state.line}' dvdata.fndNets: ${dvdata.fndNets}.`);
        if (n < 0 || n > dvdata.findNets.length) {
          console.log(`UTIL - invalid network selection: ${n} - resting to top.`);
          mode = 'top';
          state.ready = true;
        } else {
          state.args.network = dvdata.fndNets[n];
          state.ready = false;
        }
      } 
    } else if (state.args.devices == undefined) {
    
      loggers.DBG('DBG>> finddevices: getting device start ...');
      
      if (dvdata.fndDevs == null && dvdata.fndDevsPromise == null) {
        state.ready = false;
      
        let loc = new apitypes.DeviceLocation();
        loc.type = apitypes.LocType.NONE;
        let profile = new commontypes.DeviceProfile();
        profile.features = [];
        profile.onvif_profiles = [];
        
        let network = new apitypes.DeviceNetwork();
        network.network_id = state.args.network.network_id;
        network.plmn_id = state.args.network.plmn_id;
        network.snssai_id = state.args.network.snssai_id;
        
        dvdata.fndDevsPromise = dvdata.client.findDevices(profile, loc, network, dvdata.cxt)
                .then((dvs) => { loggers.DBG('DBG>> finddevices - then: got devices: ', dvs);
                                  if (! (dvdata.isPromise(dvs))) dvdata.fndDevs = dvs;
                                 return dvs;})
                .catch(dvdata.ferr);
        if (loggers.interactive) {
          console.log(`UTIL - find devices get - devs (c == continue) >> `);
        }
      } else if (dvdata.fndDevs != null) {
      
        let i = 0;
        let j = 0;
        for (let dv of dvdata.fndDevs) {
          if (loggers.interactive) {
            console.log(`UTIL - device - dev[${i}]: '${dv.uid}' '${dv.name}' '${dv.manufactorer}' '${dv.model}' '${dev.firmware_version}'.`);
            for (j = 0; j < dv.ip_address.length; j++) {
              console.log(`UTIL - device ip - ip[${j}]: '${dv.ip_addresses[j].if_uid}' '${dv.ip_addreses[j].purpose}' '${dv.ip_addresses[j].ipv4}'.`);
            }
          }
          i++;
        }
        if (loggers.interactive) {
          console.log(`UTIL - find dev - done >> `);
        }
        state.ready = true;
      }  
    }
  } else {
    if (state.args.network == undefined) {
      if (dvdata.fndNets != null) {
      
        loggers.DBG(`DBG>> finddevices - getDeviceNeworks: networks: '${dvdata.fndNets}'.`);
        let i = 0;
        for (let nw of dvdata.fndNets) {
          if (loggers.interactive) {
            console.log(`UTIL - networks - net[${i}]: '${nw.network_id}' '${nw.plmn_id}' '${nw.snssai_id}'.`);
          }
          i++;
        }
        if (loggers.interactive) {
          console.log(`UTIL - find devices in - net :`);
        }
        state.ready = true;
      }
    } else if (state.args.devices == undefined && dvdata.fndDevs != null) {
      mode = 'top';
      state.ready = true;
    }
  }

  loggers.DBG(`DBG>> finddevices - args.networks: '${state.args.networks}' args.devices: '${state.args.devices}'.`);

  if (state.args.devices != undefined && state.args.network != undefined) {
    mode = 'top';
  }
  return mode;
}

export function createsubs(loggers, state, prompt, dvdata, netsdevs) {
  let mode = state.mode;
  
  loggers.DBG(`DBG>> createsubs - mode: '${state.mode}' promt: '${prompt}' line: '${state.line}'.`);
  if (prompt) {
    if (state.args.devices == undefined) {
      let i = 0;
      for (let dv of netsdevs.devs) {
        loggers.DBG(`DBG>> createsubs - dv: '${dv}'`);
        if (loggers.interactive) {
          console.log(`UTIL - create subs - dev[${i}] '${dv.manufacturer}' '${dv.serial_number}' '${dv.hardware_id}'.`);
        }
        i++;
      }
      if (loggers.interactive) {
        console.log(`UTIL - create subs - id list: '13,5,7'>> `);
      }
    } else if (state.args.network == undefined) {
      let i = 0;
      for (let nw of netsdevs.nets) {
        if (loggers.interactive) {
          console.log(`UTIL - create subs - net[${i}]: '${nw.network_id}' '${nw.plmn_id}' '${nw.snssai_id}'.`);
        }
        i++;
      }
      if (loggers.interactive) {
        console.log(`UTIL - create subs - net (-1 == no add) >> `);
      }
    } else if (state.args.account == undefined) {
      let i = 0;
      let accounts = [];
      for (let acc in netsdevs.conf.account) {
        if (loggers.interactive) {
          console.log(`UTIL - create subs - account[${i}]: '${acc}'.`);
        }
        accounts.push(acc);
        i++;
        netsdevs.accs = accounts;
      }
    }
  } else {
    if (state.args.devices == undefined) {
      state.args.devices = state.line;
    } else if (state.args.network == undefined) {
      state.args.network = Number(state.line);
    } else if (state.args.account == undefined) {
      state.args.account = Number(state.line);
    }
  }

  loggers.DBG(`DBG>> createsubs - args.devices: '${state.args.devices}' args.network: '${state.args.network}' args.account: '${state.args.account}'.`);
  if (state.args.devices != undefined && state.args.network != undefined && state.args.account != undefined) {
    let net = new apitypes.DeviceNetwork(netsdevs.nets[state.args.network]);
    let account = new commontypes.Party();
    account.party_id = [];
    account.party_id.push(netsdevs.accs[state.args.account]);
    loggers.DBG(`DBG>> createsubs - account: `, account);
    let dvids = state.args.devices.split(",");
    // loggers.DBG(`DBG>> createsubs - dvdata.cxt: `, dvdata.cxt);

    for (let id of dvids) {
      let j = Number(id);
      let dv = new commontypes.DeviceInfo(netsdevs.devs[j]);
      loggers.DBG(`DBG>> createsubs - net: `, net);
      loggers.DBG(`DBG>> createsubs - dv: `, dv);
      let phyifs = dv.phys_identifiers;
      for (let t3g of phyifs) {
        if (t3g.t3gpp_identifier != undefined && t3g.t3gpp_identifier) {
          loggers.DBG(`DBG>> createsubs - createSub -> Server: '${t3g.t3gpp_identifier.IMEI}' account: '${account}' net: '${net}'`);
          dvdata.subsPromise = dvdata.client.createSubscription(t3g.t3gpp_identifier.IMEI, "", account, net, dvdata.cxt)
                                 .catch(dvdata.ferr);
        }
      }
    }
    mode = 'top';
  }
  return mode;
}

export function addproxy(loggers, state, prompt, dvdata, netsdevs) {
  let mode = state.mode; 
 
  loggers.DBG(`DBG>> addproxy - mode: '${state.mode}' promt: '${prompt}' line: '${state.line}'.`);
  if (prompt) {
    if (state.args.devices == undefined) {
      let i = 0;
      for (let dv of netsdevs.devs) {
        loggers.DBG(`DBG>> addproxy - dv: '${dv}'`);
        if (loggers.interactive) {
          console.log(`UTIL - add proxy - dev[${i}] '${dv.manufacturer}' '${dv.serial_number}' '${dv.hardware_id}'.`);
        }
        i++;
      }
      if (loggers.interactive) {
        console.log(`UTIL - add proxy - src,dest: '5,7'>> `);
      }
    } else if (state.args.interfaces == undefined) {
      let devids = state.args.devices.split(",");
      loggers.DBG('DBG>> addproxy - args.devices: ', state.args.devices,' devids: ', devids);
      loggers.DBG('DBG>> addproxy - netsdevs: ', netsdevs);
      let srcdv = netsdevs.devs[devids[0]];
      let destdv = netsdevs.devs[devids[1]];
      if (loggers.interactive) {
        console.log(`UTIL - add proxy - src[${devids[0]}] '${srcdv.manufacturer}' '${srcdv.serial_number}' '${srcdv.hardware_id}'.`);
      }
      let i = 0;
      for (let dvif of srcdv.phys_identifiers) {
        if (loggers.interactive) {
          console.log(`UTIL - add proxy - src interface[${i}]: `, dvif);
        }
        i++;
      }
      if (loggers.interactive) {
        console.log(`UTIL - add proxy - dest[${devids[1]}] '${destdv.manufacturer}' '${destdv.serial_number}' '${destdv.hardware_id}'.`);
      }
      i = 0;
      for (let dvif of destdv.phys_identifiers) {
        if (loggers.interactive) {
          console.log(`UTIL - add proxy - dest interface[${i}]: `, dvif);
        }
        i++;
      }
      if (loggers.interactive) {
        console.log(`UTIL - add proxy - interfaces - src,dest: '2,1' >> `);
      }
    }
  } else {
    if (state.args.devices == undefined) {
      state.args.devices = state.line;
    } else if (state.args.interfaces == undefined) {
      state.args.interfaces = state.line;
    }
  }

  loggers.DBG(`DBG>> addproxy - args.devices: '${state.args.devices}' args.interfaces: '${state.args.interfaces}'.`);
  if (state.args.devices != undefined && state.args.interfaces != undefined) {
    let ifids = state.args.interfaces.split(",");
    let dvids = state.args.devices.split(",");

    let srcif = new commontypes.PhysAddr(netsdevs.devs[dvids[0]].phys_identifiers[ifids[0]]);
    let destif = new commontypes.PhysAddr(netsdevs.devs[dvids[1]].phys_identifiers[ifids[1]]);
    loggers.DBG(`DBG>> addproxy - src: `, srcif);
    loggers.DBG(`DBG>> addproxy - dest: `, destif);
    dvdata.proxPromise = dvdata.client.addProxy(srcif, destif, dvdata.cxt)
                              .catch(dvdata.ferr);
    mode = 'top';
  }
  return mode;
}

export function extpath(loggers, state, prompt, dvdata, netsdevs) {
  let mode = state.mode; 
 
  loggers.DBG(`DBG>> extpath - mode: '${state.mode}' promt: '${prompt}' line: '${state.line}'.`);
  if (prompt) {
    if (state.args.device == undefined) {
      let i = 0;
      for (let dv of netsdevs.devs) {
        loggers.DBG(`DBG>> extpath - dv: '${dv}'`);
        if (loggers.interactive) {
          console.log(`UTIL - extpath - dev[${i}] '${dv.manufacturer}' '${dv.serial_number}' '${dv.hardware_id}'.`);
        }
        i++;
      }
      if (loggers.interactive) {
        console.log(`UTIL - extpath - dev: '5'>> `);
      }
    } else if (state.args.ip == undefined) {
      let devid = state.args.device;
      loggers.DBG('DBG>> extpath - args.device: ', state.args.device,' devid: ', devid);
      loggers.DBG('DBG>> extpath - netsdevs: ', netsdevs);
      let dv = netsdevs.devs[devid];
      if (loggers.interactive) {
        console.log(`UTIL - extpath - dv[${devid}] '${dv.manufacturer}' '${dv.serial_number}' '${dv.hardware_id}'.`);
      }
      let i = 0;
      for (let dvip of dv.ip_addresses) {
        if (loggers.interactive) {
          console.log(`UTIL - extpath - dv ip[${i}]: `, dvif);
        }
        i++;
      }
      if (loggers.interactive) {
        console.log(`UTIL - extpath - ip - ip: '2' >> `);
      }
    }
  } else {
    if (state.args.device == undefined) {
      state.args.device = state.line;
    } else if (state.args.ip == undefined) {
      state.args.interfaces = state.line;
    }
  }

  loggers.DBG(`DBG>> extpath - args.device: '${state.args.device}' args.ip: '${state.args.ip}'.`);
  if (state.args.device != undefined && state.args.ip != undefined) {
    let ifids = state.args.interfaces.split(",");
    let dvids = state.args.devices.split(",");

    let srcif = new commontypes.PhysAddr(netsdevs.devs[dvids[0]].phys_identifiers[ifids[0]]);
    let destif = new commontypes.PhysAddr(netsdevs.devs[dvids[1]].phys_identifiers[ifids[1]]);
    loggers.DBG(`DBG>> extpath - src: `, srcif);
    loggers.DBG(`DBG>> extpath - dest: `, destif);
    dvdata.proxPromise = dvdata.client.addProxy(srcif, destif, dvdata.cxt)
                              .catch(dvdata.ferr);
    mode = 'top';
  }
  return mode;
}

export function updateaddress(loggers, state, prompt, dvdata, netsdevs) {
  let mode = state.mode; 
 
  loggers.DBG(`DBG>> updateaddress - mode: '${state.mode}' promt: '${prompt}' line: '${state.line}'.`);
  if (prompt) {
    if (state.args.device == undefined) {
      let i = 0;
      for (let dv of netsdevs.devs) {
        loggers.DBG(`DBG>> updateaddress - dv: '${dv}'`);
        if (loggers.interactive) {
          console.log(`UTIL - update address - dev[${i}] '${dv.manufacturer}' '${dv.serial_number}' '${dv.hardware_id}'.`);
        }
        i++;
      }
      if (loggers.interactive) {
        console.log(`UTIL - update address - dev: '5'>> `);
      }
    } else if (state.args.interface == undefined) {
      let devid = state.args.device;
      loggers.DBG('DBG>> updateaddress - args.device: ', state.args.device,' devid: ', devid);
      loggers.DBG('DBG>> updateaddress - netsdevs: ', netsdevs);
      let srcdv = netsdevs.devs[devid];
      if (loggers.interactive) {
        console.log(`UTIL - update address - src[${devid}] '${srcdv.manufacturer}' '${srcdv.serial_number}' '${srcdv.hardware_id}'.`);
      }
      let i = 0;
      for (let dvif of srcdv.phys_identifiers) {
        if (loggers.interactive) {
          console.log(`UTIL - update address - interface[${i}]: `, dvif);
        }
        i++;
      }
      if (loggers.interactive) {
        console.log(`UTIL - update address - interface: '1' >> `);
      }
    } else if (state.args.address == undefined) {
	  if (loggers.interactive) {
        console.log(`UTIL - update address - ipv4: '192.168.200.15'>> `);
      }
	}
  } else {
    if (state.args.device == undefined) {
      state.args.device = state.line;
    } else if (state.args.interface == undefined) {
      state.args.interface = state.line;
    } else if (state.args.address == undefined) {
	  state.args.address = state.line;
	}
  }

  loggers.DBG(`DBG>> updateaddress - args.devices: '${state.args.device}' args.interface: '${state.args.interface}' args.ipv4: '${state.args.address}'.`);
  if (state.args.device != undefined && state.args.interface != undefined && state.args.address != undefined) {
    let ifid = state.args.interface;
    let dvid = state.args.device;
    let ipv4 = state.args.address;

    let srcif = new commontypes.PhysAddr(netsdevs.devs[dvid].phys_identifiers[ifid]);
    let ipaddr = new commontypes.IPAddress();
    ipaddr.ipv4 = ipv4;
    
    loggers.DBG(`DBG>> updateaddress - srcif: '${srcif}' , ip: '${ipaddr}'.`);
    dvdata.proxPromise = dvdata.client.updateDeviceIPAddress(srcif, ipaddr, dvdata.cxt)
                              .catch(dvdata.ferr);
    mode = 'top';
  }
  return mode;
}
