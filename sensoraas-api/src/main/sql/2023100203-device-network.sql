--
-- @what - database schema migraton for device (onvif) skeleton oject
--
-- @author - John Hartley
--

create table physical_address (
  phyid text not null primary key,
  if_id text not null,
  if_vid text,
  type text not null,
  MAC text,
  IMEI text,
  IMSI text,
  token text
);

create table device_profile (
  profid text not null primary key,
  onvif char,
  feature text,
  role text
);

create table device_network (
  netid text not null primary key,
  network_id text not null,
  plmn_id text default null,
  snssai_id text default null,
  admin_visibility boolean not null default 'true',
  created timestamp,
  deleted timestamp default null,
  status text
);

insert into migrations (file, applied) values ('2023100203-device-network.sql', current_timestamp);

