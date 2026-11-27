#!/bin/sh
#
# @what - run thrift compiler
#
# @note - assumes you are in <SENSOR-AA-SERVICE>/sensoraas-api
#

#!/bin/bash

# Check if correct number of arguments are provided
if [ "$#" -ne 3 ]; then
    echo "Usage: $0 <base_directory> <src_directory> <target_directory>"
    exit 1
fi

BASE_DIR="$1"
SRC_DIR="$2"
GEN_DIR="$3"
# GEN_JS_DIR="$3"

# SRC_DIR="$2"
# DEST_DIR="$3"

# Save the current directory to return to it later
STARTING_DIR=$(pwd)

# Ensure base directory exists and change into it
if [ -d "$BASE_DIR" ]; then
    cd "$BASE_DIR" || exit 1
    echo "Changed directory to base: $(pwd)"
else
    echo "Error: Base directory '$BASE_DIR' does not exist."
    exit 1
fi

# Ensure target directory exists relative to the base directory
if [ ! -d "$GEN_DIR" ]; then
    mkdir -p ${GEN_DIR}
fi

# GEN_DIR=target/generated-sources/thrift
# GEN_JS_DIR=../sensoraas-uu/src/main/javascript/

THRIFT_COMMON_SRC=${SRC_DIR}/sensoraas-api/sensoraas_common_v2.thrift
THRIFT_SRC=${SRC_DIR}/sensoraas-api/sensoraas_api_v2.thrift
THRIFT_TENANCY_SRC=${SRC_DIR}/sensoraas-api/sensoraas_tenancy_v2.thrift
THRIFT_AGENT_SRC=${SRC_DIR}/sensoraas-api/sensoraas_agent_v2.thrift

# THRIFT_SRC=src/main/thrift/sensoraas-api/sensoraas-api.thrift


thrift --gen java:generated_annotations=suppress -o ${GEN_DIR} ${THRIFT_COMMON_SRC}
thrift --gen java:generated_annotations=suppress -o ${GEN_DIR} ${THRIFT_SRC}
thrift --gen java:generated_annotations=suppress -o ${GEN_DIR} ${THRIFT_AGENT_SRC}
thrift --gen java:generated_annotations=suppress -o ${GEN_DIR} ${THRIFT_TENANCY_SRC}
# thrift --gen py -o ${GEN_DIR} ${THRIFT_COMMON_SRC}
# thrift --gen py -o ${GEN_DIR} ${THRIFT_SRC}
# thrift --gen js:node,es6 -r -o ${GEN_JS_DIR} ${THRIFT_SRC}

# Return to the starting directory
cd "$STARTING_DIR" || exit
echo "Returned to starting directory: $(pwd)"
