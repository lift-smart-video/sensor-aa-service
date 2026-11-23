CREATE TABLE streams (
    streamid text NOT NULL PRIMARY KEY,
    url text NOT NULL,
    resolution VARCHAR(255) NOT NULL,
    codec VARCHAR(255) NOT NULL,
    protocol VARCHAR(255) NOT NULL,
    created_date TIMESTAMP NOT NULL,
    modified_date TIMESTAMP NULL
);

CREATE TABLE device_info__streams (
    deviceid text not null,
    streamid text not null,
    CONSTRAINT fk_device FOREIGN KEY (deviceid) REFERENCES device_info(uid),
    CONSTRAINT fk_streams FOREIGN KEY (streamid) REFERENCES streams(streamid)
);

insert into migrations (file, applied) values ('202402312270-device-stream.sql', current_timestamp);