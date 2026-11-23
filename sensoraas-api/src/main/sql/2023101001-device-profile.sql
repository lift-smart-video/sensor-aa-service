--
-- @what - database schema migraton for device(1) / profile(n) 
--
-- @author - John Hartley
--

create table device_info__device_profile (
  uid text not null references device_info(uid),
  profid text not null references device_profile(profid)
);

insert into migrations (file, applied) values ('2023101001-device-profile.sql', current_timestamp);

