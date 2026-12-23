cmake_minimum_required(VERSION 3.21)
project(reti LANGUAGES CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_AUTOMOC ON)
set(CMAKE_AUTORCC ON)
if(NOT CMAKE_BUILD_TYPE)
  set(CMAKE_BUILD_TYPE Release)
endif()

find_package(Qt6 REQUIRED COMPONENTS Core Gui Network Qml Quick QuickControls2 DBus Test)

# Everything but main.cpp, shared by the app and the tests, so each source
# compiles once and a new file in src/ needs no line here.
file(GLOB reti_sources CONFIGURE_DEPENDS src/*.cpp src/*.h)
list(REMOVE_ITEM reti_sources ${CMAKE_SOURCE_DIR}/src/main.cpp)
add_library(reti_core STATIC ${reti_sources})
target_include_directories(reti_core PUBLIC src)
target_link_libraries(reti_core PUBLIC
  Qt6::Core Qt6::Gui Qt6::Network Qt6::Qml Qt6::Quick Qt6::QuickControls2 Qt6::DBus ${CMAKE_DL_LIBS})
target_compile_options(reti_core PUBLIC -Wall -Wextra)

add_executable(reti src/main.cpp src/resources.qrc)
target_link_libraries(reti PRIVATE reti_core)

# The tests load the real Main.qml, so they carry the resources too.
enable_testing()
add_executable(reti_tests tests/reti_tests.cpp src/resources.qrc)
target_link_libraries(reti_tests PRIVATE reti_core Qt6::Test)
add_test(NAME reti_tests COMMAND reti_tests)
set_tests_properties(reti_tests PROPERTIES ENVIRONMENT QT_QPA_PLATFORM=offscreen)

# `cmake --install build --prefix ~/.local` puts the app in the launcher
# before it is packaged; a package installs the same files under /usr.
include(GNUInstallDirs)
install(TARGETS reti RUNTIME DESTINATION ${CMAKE_INSTALL_BINDIR})
install(FILES share/reti.desktop DESTINATION ${CMAKE_INSTALL_DATADIR}/applications)
install(FILES share/reti.svg DESTINATION ${CMAKE_INSTALL_DATADIR}/icons/hicolor/scalable/apps)
install(FILES LICENSE DESTINATION ${CMAKE_INSTALL_DATADIR}/licenses/reti)

set(MAIA_ONNX_MODEL "${CMAKE_SOURCE_DIR}/../app/src/main/assets/maia3-5m.fp16.onnx")
if(EXISTS "${MAIA_ONNX_MODEL}")
  install(FILES "${MAIA_ONNX_MODEL}" DESTINATION ${CMAKE_INSTALL_DATADIR}/reti)
endif()
