--
-- @what - database schema migraton for device (onvif) skeleton oject
--
-- @author - John Hartley
--

create table device_info__device_network (
  uid text not null references device_info(uid),
  netid text not null references device_network(netid)
);

insert into migrations (file, applied) values ('2023100401-device-in-network.sql', current_timestamp);

