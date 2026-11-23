CREATE TABLE credentials (
    credId text not null PRIMARY KEY,
    userId VARCHAR(50) NOT NULL,
    password VARCHAR(255) NOT NULL,
    active BOOLEAN NOT NULL,
    create_date TIMESTAMP NOT NULL,
    modified_date TIMESTAMP NOT NULL
);

CREATE TABLE device_info__credentials (
    device_id text not null,
    credentials_id text not null,
    CONSTRAINT fk_credentials FOREIGN KEY (credentials_id) REFERENCES credentials(credId),
    CONSTRAINT uk_device_credentials UNIQUE (device_id)
);

CREATE TABLE security_group (
    sgId text not null PRIMARY KEY,
    group_name VARCHAR(255) NOT NULL,
    active BOOLEAN NOT NULL,
    create_date TIMESTAMP NOT NULL,
    modified_date TIMESTAMP NOT NULL
);

CREATE TABLE security_group__device_info (
    security_group_id text not null PRIMARY KEY,
    device_id text not null,
    CONSTRAINT fk_security_group FOREIGN KEY (security_group_id) REFERENCES security_group(sgId),
    CONSTRAINT uk_device_security_group UNIQUE (device_id)
);

CREATE TABLE security_group__credentials (
    security_group_id text NOT NULL PRIMARY KEY,
    credentials_id text NOT NULL,
    CONSTRAINT uk_security_group_credentials UNIQUE (security_group_id),
    CONSTRAINT fk_security_group FOREIGN KEY (credentials_id) REFERENCES credentials(credId)
);


CREATE TABLE credentials__device_info__security_group (
	credid text NOT NULL,
	uid text NULL,
	sgid text NULL
);

ALTER TABLE credentials__device_info__security_group ADD CONSTRAINT credentials__device_info__security_group_device_info_fk FOREIGN KEY (uid) REFERENCES public.device_info(uid);
ALTER TABLE credentials__device_info__security_group ADD CONSTRAINT credentials__device_info__security_group_credentials_fk FOREIGN KEY (credid) REFERENCES public.credentials(credid);
ALTER TABLE credentials__device_info__security_group ADD CONSTRAINT credentials__device_info__security_group_security_group_fk FOREIGN KEY (sgid) REFERENCES public.security_group(sgid);

insert into migrations (file, applied) values ('202402200908-credentials.sql', current_timestamp);