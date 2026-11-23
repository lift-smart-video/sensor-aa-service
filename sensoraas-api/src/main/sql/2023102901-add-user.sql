--
-- @what - add admin user, password changed forced on first access
--
-- @author - John Hartley
--

create table authourities (
  authid text not null primary key,
  type text not null,
  clear text,
  hash text,
  via text,
  created timestamp not null,
  updated timestamp not null,
  deleted timestamp default null,
  status text 
);

create table party_contact__authourities (
  contactid text not null references party_contact(contactid),
  authid text not null references authourities(authid)
);

insert into party_role (partyid, role, name, created, status) values ('000000000000', 'API_ADMIN', 'admin', current_timestamp, 'active');
insert into party_contact (contactid, details, validated, created, updated, status) values ('000000000000', 'email://lift-admin@lift.org', true, current_timestamp, current_timestamp, 'active');
insert into party_role__party_contact (partyid, contactid, type, created, status) values ('000000000000', '000000000000', 'PRIMARY', current_timestamp, 'active');
insert into privileges (privid, name, created, status) values ('000000000000', 'ALL', current_timestamp, 'active');
insert into party_role__privileges (partyid, privid) values ('000000000000', '000000000000');
insert into authourities (authid, type, created, updated, status) values ('000000000000', 'LOCAL', current_timestamp, current_timestamp, 'active');
insert into party_contact__authourities (contactid, authid) values ('000000000000', '000000000000');
insert into device_network (netid, network_id, created, status) values ('000000000000', '__default__', current_timestamp, 'active');
insert into party_role__device_info__device_network__party_role__location (partyid, netid) values ('000000000000', '000000000000');

insert into migrations (file, applied) values ('2023102901-add-user.sql', current_timestamp);

