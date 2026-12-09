if (XRAY_USE_LUAJIT)
    add_subdirectory(LuaJIT-proj)
else()
    find_package(Lua51 REQUIRED)
endif()

add_subdirectory(luabind)
if (ANDROID)
    include("${CMAKE_CURRENT_LIST_DIR}/../cmake/MobileLuabindDiagnostics.cmake")
endif()
add_subdirectory(xrLuaFix)
add_subdirectory(OPCODE)
add_subdirectory(ode)

# Silence all warnings for external libraries
add_compile_options(${XRAY_DISABLE_WARNINGS})

add_subdirectory(GameSpy)
if (ANDROID)
    # Bionic has no pthread_cancel. GameSpy has a built-in non-threaded
    # configuration (including synchronous DNS). Use its own implementation
    # rather than fake cancellation, which could leave workers using freed data.
    # PUBLIC keeps GameSpy's headers consistent in consuming targets.
    target_compile_definitions(GameSpy-oxr PUBLIC GSI_NO_THREADS)
endif()
add_subdirectory(imgui-proj)

if (NOT TARGET xrLuabind)
    message(FATAL_ERROR
        "You probably have downloaded OpenXRay sources as ZIP archive, you can't do that. Use git to clone the repository.\n"
        "Read the build instructions: https://github.com/OpenXRay/xray-16/wiki"
    )
endif()
