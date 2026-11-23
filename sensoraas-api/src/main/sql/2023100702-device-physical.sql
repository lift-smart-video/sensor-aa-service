--
-- @what - database schema migraton for device physical address locators
--
-- @author - John Hartley
--

-- alter table physical_address
--   rename column uid to phyid;
  

create table device_info__physical_address (
  uid text not null references device_info(uid),
  phyid text not null references physical_address(phyid)
);
  
insert into migrations (file, applied) values ('2023100702-device-physical.sql', current_timestamp);

