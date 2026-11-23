--
-- @what - create database, role and migration tracker tables
--
-- @author - John Hartley
--

-- create role adbpostgres createdb createrole inherit replication login password 'LIFT012blast';

-- create database sensoraas_api_db owner adbpostgres;
-- \c sensoraas_api_db

create table migrations (
  file text not null,
  applied timestamp
);

create table version (
  version text not null default '0.0.0',
  seq serial
);

insert into migrations (file, applied) values ('2023100201-migrations.sql', current_timestamp);
insert into version (version) values ('0.2.7');

