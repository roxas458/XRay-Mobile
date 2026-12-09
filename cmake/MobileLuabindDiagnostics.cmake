# Generate an instrumented copy of the pinned luabind registry without
# editing the upstream submodule or suppressing its duplicate-class assertion.
set(_registry_original "${CMAKE_CURRENT_LIST_DIR}/../Externals/luabind/src/class_registry.cpp")
get_filename_component(_registry_original "${_registry_original}" ABSOLUTE)
file(READ "${_registry_original}" _registry_text)
set(_needle [=[			// class is already registered
			assert((m_classes.find(info) == m_classes.end())]=])
set(_replacement [=[			// class is already registered
			const auto existing = m_classes.find(info);
			if (existing != m_classes.end())
			{
				__android_log_print(ANDROID_LOG_ERROR, "OpenXRay",
					"Lua class registration conflict: type=%s existing=%s incoming=%s",
					info.name(), existing->second->name(), crep->name());
			}
			assert((m_classes.find(info) == m_classes.end())]=])
string(FIND "${_registry_text}" "${_needle}" _found)
if (_found EQUAL -1)
    message(FATAL_ERROR "Pinned luabind registry changed; review mobile diagnostics")
endif()
string(REPLACE "${_needle}" "${_replacement}" _registry_text "${_registry_text}")
set(_registry_generated "${CMAKE_CURRENT_BINARY_DIR}/mobile_class_registry.cpp")
file(WRITE "${_registry_generated}" "#include <android/log.h>\n${_registry_text}")
set_source_files_properties("${_registry_original}" TARGET_DIRECTORY xrLuabind PROPERTIES HEADER_FILE_ONLY TRUE)
target_sources(xrLuabind PRIVATE "${_registry_generated}")
target_link_libraries(xrLuabind PRIVATE log)
