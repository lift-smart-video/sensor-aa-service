#!/bin/sh
#
# @what - run thrift compiler
#
# @note - assumes you are in <LAB-DISCOVER>/sensoraas-api
#

GEN_DIR=target/generated-sources/thrift
GEN_JS=../sensoraas-uu/src/main/javascript/
THRIFT_COMMON_SRC=src/main/thrift/sensoraas-api/sensoraas_common_v2.thrift
THRIFT_SRC=src/main/thrift/sensoraas-api/sensoraas_api_v2.thrift
THRIFT_TENANCY_SRC=src/main/thrift/sensoraas-api/sensoraas_tenancy_v2.thrift
THRIFT_AGENT_SRC=src/main/thrift/sensoraas-api/sensoraas_agent_v2.thrift
# THRIFT_SRC=src/main/thrift/sensoraas-api/sensoraas-api.thrift
mkdir -p ${GEN_DIR}
thrift --gen java -o ${GEN_DIR} ${THRIFT_COMMON_SRC}
thrift --gen java -o ${GEN_DIR} ${THRIFT_AGENT_SRC}
thrift --gen java -o ${GEN_DIR} ${THRIFT_TENANCY_SRC}
thrift --gen java -r -o ${GEN_DIR} ${THRIFT_SRC}
thrift --gen py -o ${GEN_DIR} ${THRIFT_COMMON_SRC}
thrift --gen py -o ${GEN_DIR} ${THRIFT_SRC}
thrift --gen js:node,es6 -r -o ${GEN_JS} ${THRIFT_SRC}
