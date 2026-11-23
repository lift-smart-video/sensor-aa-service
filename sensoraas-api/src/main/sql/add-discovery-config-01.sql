INSERT INTO agent_configuration
 (mac_address, agent_id, agent_schedule, configuration_check_schedule, ssl_verification, force_process, has_schedule_updated, blacklisted_ips, created_date, modified_date)
  VALUES
 ('52-54-00-0c-30-f5', '52-54-00-0c-30-f5', '0 */1 * ? * *', '0 */1 * ? * *', false, false, true, NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
 
INSERT INTO credentials
 (credid, userid, "password", active, create_date, modified_date)
  VALUES
 ('2cnip75ggc4rkni8fk561', 'admin', 'admin', true, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
 
INSERT INTO device_info__credentials
 (device_id, credentials_id)
  VALUES
 ('cobtkmubeoh1rsk750v0', '2cnip75ggc4rkni8fk561');
