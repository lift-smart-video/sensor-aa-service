--
-- @what - database schema migraton for device (onvif) skeleton oject
--
-- @author - John Hartley
--

create table privileges (
  privid text not null primary key,
  name text not null,
  created timestamp not null,
  deleted timestamp default null,
  status text
);

create table party_contact (
  contactid text not null primary key,
  details text not null,
  validated boolean not null default 'false',
  admin_visibility boolean not null default 'true',
  created timestamp not null,
  updated timestamp not null,
  deleted timestamp default null,
  status text
);

create table party_role (
  partyid text not null primary key,
  role text not null,
  name text not null,
  admin_visibility boolean not null default 'true',
  created timestamp not null,
  deleted timestamp default null,
  status text,
  unique (name)
);

create table party_role__privileges (
  partyid text not null references party_role(partyid),
  privid text not null references privileges(privid)
);

create table party_role__party_role (
  partyid text not null references party_role(partyid),
  counter_partyid text not null references party_role(partyid)
);

create table party_role__party_contact (
  partyid text not null references party_role(partyid),
  contactid text not null references party_contact(contactid),
  type text not null,
  created timestamp not null,
  deleted timestamp default null,
  status text
);

create table party_role__device_info__device_network__party_role__location (
  partyid text not null references party_role(partyid),
  uid text references device_info(uid),
  netid text references device_network(netid),
  tenantid text references party_role(partyid),
  locid text references location(locid)
);

insert into migrations (file, applied) values ('2023100701-party-privileges.sql', current_timestamp);
