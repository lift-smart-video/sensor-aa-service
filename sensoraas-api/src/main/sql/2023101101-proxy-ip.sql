--
-- @what - database schema migraton for device(1) / profile(n) 
--
-- @author - John Hartley
--

create table proxy_interface (
  proxid text not null primary key,
  uid text not null references device_info(uid),
  if_id text not null,
  if_vid text,
  for_id text not null,
  for_vid text
);

create table device_info__proxy_interface (
  proxid text not null references proxy_interface(proxid),
  uid text not null references device_info(uid)
);

create table ip_address (
  ipid text not null primary key,
  ipv4 text,
  ipv6 text,
  purpose text not null,
  if_id text not null,
  if_vid text
);

create table device_info__ip_address__physical_address (
  uid text not null references device_info(uid),
  ipid text not null references ip_address(ipid),
  phyid text not null references physical_address(phyid)
);

insert into migrations (file, applied) values ('2023101101-proxy-ip.sql', current_timestamp);

