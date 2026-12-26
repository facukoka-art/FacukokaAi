cmake_minimum_required(VERSION 3.22.1)
project(puente CXX)
add_library(puente SHARED puente.cpp)
target_link_libraries(puente ${CMAKE_CURRENT_SOURCE_DIR}/libcactus.a log)
