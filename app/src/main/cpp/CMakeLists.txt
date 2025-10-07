cmake_minimum_required(VERSION 3.22.1)
project(edge_native)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

add_library(edgeproc SHARED
    native-lib.cpp
)

# OpenCV hook (expect OpenCV to be available via SDK or local package). For now treat as optional; user will wire path.
# You can later update OPENCV_DIR to your local SDK path.
set(OPENCV_DIR "${CMAKE_SOURCE_DIR}/../../../jni/third_party/opencv")
if(EXISTS ${OPENCV_DIR})
    set(OpenCV_DIR ${OPENCV_DIR})
    find_package(OpenCV REQUIRED core imgproc)
    target_include_directories(edgeproc PRIVATE ${OpenCV_INCLUDE_DIRS})
    target_link_libraries(edgeproc ${OpenCV_LIBS})
endif()

find_library(log-lib log)

# Link libraries
 target_link_libraries(edgeproc
    ${log-lib}
)
