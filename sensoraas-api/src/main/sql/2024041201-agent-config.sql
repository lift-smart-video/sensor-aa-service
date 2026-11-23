CREATE TABLE agent_configuration (
    mac_address text NOT NULL PRIMARY KEY,
    agent_id text UNIQUE NOT NULL,
    agent_schedule text DEFAULT NULL,
    configuration_check_schedule text DEFAULT NULL,
    ssl_verification boolean DEFAULT true,
    force_process boolean DEFAULT false,
    has_schedule_updated boolean DEFAULT true,
    blacklisted_ips text DEFAULT NULL,
    created_date TIMESTAMP NOT NULL,
    modified_date TIMESTAMP DEFAULT NULL
);

insert into migrations (file, applied) values ('2024041201-agent-config.sql', current_timestamp);
