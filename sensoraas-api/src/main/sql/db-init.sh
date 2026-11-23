#
# @what - create initial role / database, role so can run migrations via SQL scripts
#           need to be run from "postgres" owner account
#
# @author - John Hartley
#

createuser --pwprompt --createdb --createrole --login --inherit --echo  apimpostgres
# create role adbpostgres createdb createrole inherit replication login password 'LIFT123blast';

createdb --owner=apimpostgres --username=apimpostgres --password sensoraas_db
# create database sensoraas_db owner adbpostgres;

