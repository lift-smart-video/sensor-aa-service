--
-- @what - add devicelocation table/s
--           this needs to be reverse engineered from code
--
-- @author - original - nidi
--         - reverse - john
--

create table device_info (
  uid text not null primary key,
  name text,
  manufacturer text,
  model text,
  firmware_version text,
  serial_number text,
  hardware_id text,
  admin_visibility boolean not null default 'true',
  created timestamp not null,
  deleted timestamp default null,
  status text
);

create table location (
  locid text not null primary key,
  type text,
  point text,
  value text
);

create table device_info__location (
  uid text not null references device_info(uid),
  locid text references location(locid)
);

insert into migrations (file, applied) values ('2023100202-devicelocation.sql', current_timestamp);

