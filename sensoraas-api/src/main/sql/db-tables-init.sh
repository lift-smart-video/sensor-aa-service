#
# @what - run migrations scripts to build db tables
#           need to be run from "apimpostgres" owner account
#
# @author - John Hartley
#
psql --echo-all -U apimpostgres -d sensoraas_db -f 2023100201-migrations.sql
psql --echo-all -U apimpostgres -d sensoraas_db -f 2023100202-devicelocation.sql
psql --echo-all -U apimpostgres -d sensoraas_db -f 2023100203-device-network.sql
psql --echo-all -U apimpostgres -d sensoraas_db -f 2023100401-device-in-network.sql
psql --echo-all -U apimpostgres -d sensoraas_db -f 2023100701-party-privileges.sql
psql --echo-all -U apimpostgres -d sensoraas_db -f 2023100702-device-physical.sql
psql --echo-all -U apimpostgres -d sensoraas_db -f 2023101001-device-profile.sql
psql --echo-all -U apimpostgres -d sensoraas_db -f 2023101101-proxy-ip.sql
psql --echo-all -U apimpostgres -d sensoraas_db -f 2023102901-add-user.sql
psql --echo-all -U apimpostgres -d sensoraas_db -f 2024022001-credentials.sql
psql --echo-all -U apimpostgres -d sensoraas_db -f 2024023001-device-stream.sql
psql --echo-all -U apimpostgres -d sensoraas_db -f 2024041201-agent-config.sql
